// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
//
package steakos.security

import groovy.transform.CompileStatic
import groovy.util.logging.Slf4j
import jakarta.servlet.FilterChain
import jakarta.servlet.ServletException
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.filter.OncePerRequestFilter
import steakos.User
import steakos.configuration.CompanyConfigService

/**
 * PDR-025 PR3 — enforce role matrix write verbs on mutating /api/** requests.
 */
@Slf4j
@CompileStatic
class MatrixAccessFilter extends OncePerRequestFilter {

    RoleProfileService roleProfileService
    AuthAccountService authAccountService
    CompanyConfigService companyConfigService
    steakos.configuration.SetupService setupService

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.context?.authentication
        if (isAnonymous(auth)) {
            filterChain.doFilter(request, response)
            return
        }

        // The first-run wizard is allowed before this filter can name the account.
        // SetupApiController still checks the login and the setup token.
        // After setup is finished, the same URLs go through the matrix.
        if (openWizardWrite(request)) {
            filterChain.doFilter(request, response)
            return
        }

        String path = request.requestURI ?: ''
        String method = request.method ?: 'GET'
        Map req = ApiPermissionMapper.requireFor(method, path)
        String kind = req.kind as String

        if (kind == ApiPermissionMapper.KIND_ALLOW) {
            filterChain.doFilter(request, response)
            return
        }
        if (kind == ApiPermissionMapper.KIND_DENY) {
            forbid(response, 'Permission denied for this API', 'MATRIX_UNMAPPED')
            return
        }

        User user = resolveUser(auth)
        if (!user) {
            log.warn('matrix user unknown for {}', auth?.name)
            forbid(response, 'Not authorized', 'MATRIX_USER_UNKNOWN')
            return
        }

        // Company settings live on the tenant npub. A setup Admin can have a blank
        // user.npub; refusing that user blocks Settings → desks with "Not authorized".
        // A legacy plaintext npub must not fail the whole check.
        String npub = null
        try {
            npub = user.npub?.trim()
        } catch (Exception ignored) {
            npub = null
        }
        if (!npub && user.username) {
            npub = "user:${user.username}".toString()
        }
        if (!npub) {
            forbid(response, 'Not authorized', 'MATRIX_USER_UNKNOWN')
            return
        }

        List enabledFamilies = null
        List enabledDesks = null
        String templateTier = null
        try {
            enabledDesks = companyConfigService?.enabledDesks(npub) as List
            enabledFamilies = enabledDesks
                    ? steakos.configuration.TemplateTiers.familiesFromDesks(enabledDesks)
                    : companyConfigService?.enabledFamilies(npub) as List
            templateTier = companyConfigService?.getString(npub, 'template.tier', null)
        } catch (Exception e) {
            log.error('matrix company config failed: {}', e.class.simpleName + (e.message ? ': ' + e.message : ''))
            unavailable(response, method)
            return
        }

        String apiPath = path
        String ctx = request.contextPath ?: ''
        if (ctx && apiPath.startsWith(ctx)) apiPath = apiPath.substring(ctx.length())
        String desk = steakos.configuration.TemplateTiers.deskForApiPath(apiPath)
        if (desk && enabledDesks != null && !enabledDesks.contains(desk)) {
            if ('GET'.equalsIgnoreCase(method) && steakos.configuration.TemplateTiers.apiCollectionGet(apiPath)) {
                response.status = 200
                response.contentType = 'application/json;charset=UTF-8'
                response.writer.write('{"items":[],"total":0}')
                return
            }
            response.status = 404
            response.contentType = 'application/json;charset=UTF-8'
            response.writer.write('{"error":"Desk is off","code":"DESK_DISABLED"}')
            return
        }

        Map eff
        try {
            eff = roleProfileService.effectivePermissions(user, enabledFamilies, templateTier)
        } catch (Exception e) {
            log.error('matrix resolve failed: {}', e.class.simpleName + (e.message ? ': ' + e.message : ''))
            unavailable(response, method)
            return
        }

        boolean ok = false
        if (kind == ApiPermissionMapper.KIND_DESK) {
            String fam = req.family as String
            String verb = req.verb as String
            Map desks = eff.desks as Map ?: [:]
            Map cell = desks[fam] as Map ?: [:]
            if (verb == ApiPermissionMapper.VERB_CREATE) {
                ok = !!cell.create
            } else if (verb == ApiPermissionMapper.VERB_CHANGE) {
                ok = !!cell.change
            } else if (verb == ApiPermissionMapper.VERB_DELETE) {
                ok = !!cell.delete
                // Presets keep desk delete=false; Task: Admin/CEO, assignee, or owner may delete
                if (!ok && SelfAssignedTaskDelete.allows(method, path, request.contextPath, user)) {
                    ok = true
                }
            } else {
                ok = !!cell.work || !!cell.change || !!cell.create
            }
            if (!ok) {
                forbid(response, "Role cannot ${verb} on desk ${fam}", 'MATRIX_DESK_FORBIDDEN')
                return
            }
        } else if (kind == ApiPermissionMapper.KIND_SYSTEM) {
            String key = req.systemKey as String
            Map sys = eff.system as Map ?: [:]
            ok = !!sys[key]
            // settle also in specials
            if (!ok && key == 'settle') {
                Map specials = eff.specials as Map ?: [:]
                ok = !!specials.settle
            }
            // Setup APIs (pack / reset) also allowed with Configuration danger-zone permission
            if (!ok && key == 'setup') {
                ok = !!sys.configuration
            }
            if (!ok) {
                forbid(response, "Role cannot perform system action: ${key}", 'MATRIX_SYSTEM_FORBIDDEN')
                return
            }
        }

        filterChain.doFilter(request, response)
    }

    private static boolean isAnonymous(Authentication auth) {
        if (auth == null || !auth.authenticated || auth.principal == null) return true
        def principal = auth.principal
        if (principal instanceof CharSequence && principal.toString().equalsIgnoreCase('anonymousUser')) {
            return true
        }
        return auth.authorities?.any { it?.authority == 'ROLE_ANONYMOUS' }
    }

    private boolean openWizardWrite(HttpServletRequest request) {
        String path = apiPath(request)
        if (!path.startsWith('/api/setup')) return false
        if (setupService == null) return false
        // A fresh install can fail to read setup status (no account yet, chart seed, encryption).
        // A failed read of a GET used to fall through to "Not authorized" and block the wizard.
        // The controller still checks the setup token and the login. Mutations stay gated.
        // Only a positive finished setup stays gated.
        try {
            Map status = setupService.statusMap(null) as Map
            if (status == null) return false
            return status.setupComplete != true
        } catch (Exception e) {
            String method = (request.method ?: 'GET').toUpperCase()
            boolean read = method == 'GET' || method == 'HEAD'
            if (read) {
                log.warn('setup status unreadable, allowing wizard read: {}', e.class.simpleName)
            }
            return read
        }
    }

    private static String apiPath(HttpServletRequest request) {
        String path = request.requestURI ?: ''
        String ctx = request.contextPath ?: ''
        if (ctx && path.startsWith(ctx)) path = path.substring(ctx.length())
        int semi = path.indexOf(';')
        if (semi >= 0) path = path.substring(0, semi)
        if (!path.startsWith('/')) path = '/' + path
        return path
    }

    private User resolveUser(Authentication auth) {
        try {
            String name = auth.name
            return authAccountService?.findByUsername(name)
        } catch (ignored) {
            return null
        }
    }

    private static void forbid(HttpServletResponse response, String message, String code) throws IOException {
        response.status = 403
        response.contentType = 'application/json;charset=UTF-8'
        String safe = (message ?: 'Forbidden').replace('"', "'")
        response.writer.write("{\"error\":\"${safe}\",\"code\":\"${code}\"}")
    }

    private static void unavailable(HttpServletResponse response, String method) throws IOException {
        String m = (method ?: 'GET').toUpperCase()
        if (m == 'GET' || m == 'HEAD') {
            forbid(response, 'Not authorized', 'MATRIX_UNAVAILABLE')
            return
        }
        response.status = 503
        response.contentType = 'application/json;charset=UTF-8'
        response.writer.write('{"error":"Authorization is unavailable","code":"AUTHZ_UNAVAILABLE"}')
    }
}
