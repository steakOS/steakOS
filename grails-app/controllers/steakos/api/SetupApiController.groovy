// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.SpringSecurityService
import grails.plugin.springsecurity.annotation.Secured
import steakos.User
import steakos.configuration.DemoSeedService
import steakos.configuration.OrangeSteakHouseSeedService
import steakos.configuration.HeardCookArchitectsSeedService
import steakos.configuration.TwentyOneToysSeedService
import steakos.configuration.CompanyContextService
import steakos.configuration.SetupService

/**
 * Config wizard API (ADR-026 / OI-W01–W02).
 * First-run wizard is anonymous: the tour opens /setup before any account exists.
 * After setupComplete, the same endpoints require a logged-in operator.
 */
@Secured(['permitAll'])
class SetupApiController {

    static allowedMethods = [
            status       : 'GET',
            goldCoverage : 'GET',
            draftGet     : 'GET',
            draftPut     : 'PUT',
            apply        : 'POST',
            complete     : 'POST',
            reset        : 'POST',
            check        : 'GET',
            profile      : 'GET',
            demoSeed     : 'POST',
            demoReset    : 'POST',
            heardCookSeed: 'POST',
            heardCookReset: 'POST',
            twentyOneToysSeed: 'POST',
            twentyOneToysReset: 'POST',
            provisionAccounts: 'POST',
            accountStatus: 'GET',
            setupTotpBegin: 'POST',
            setupTotpConfirm: 'POST',
            templateTier : 'POST',
            packOptions  : 'POST',
            whatsapp     : 'POST',
            privacyHrAck : 'POST'
    ]

    def beforeInterceptor = {
        boolean complete
        try {
            complete = setupService?.statusMap(null)?.setupComplete == true
        } catch (Exception ignored) {
            render(status: 503, contentType: 'application/json',
                    text: '{"error":"Setup status unavailable","code":"SETUP_STATUS_UNAVAILABLE"}')
            return false
        }

        String action = actionName?.toString()
        if (action in MAINTENANCE_ACTIONS) {
            return allowMaintenance(action)
        }

        if (!complete) {
            String method = request.method?.toUpperCase()
            boolean openRead = method in ['GET', 'HEAD'] && action in OPEN_READS
            if (openRead) {
                return true
            }
            if (setupTokenService?.allows(request.getHeader('X-Setup-Token'))) {
                return true
            }
            if (springSecurityService?.isLoggedIn() || !setupTokenService?.enforced()) {
                return true
            }
            render(status: 401, contentType: 'application/json',
                    text: '{"error":"Setup token required","code":"SETUP_TOKEN_REQUIRED"}')
            return false
        }

        if (springSecurityService?.isLoggedIn()) {
            return true
        }
        render(status: 401, contentType: 'application/json', text: '{"error":"Unauthorized","code":"UNAUTHORIZED"}')
        return false
    }

    private static final Set<String> OPEN_READS = [
            'status', 'check', 'profile', 'accountStatus', 'draftGet', 'goldCoverage'
    ] as Set

    private static final Set<String> MAINTENANCE_ACTIONS = [
            'reset', 'demoSeed', 'demoReset', 'heardCookSeed', 'heardCookReset',
            'twentyOneToysSeed', 'twentyOneToysReset'
    ] as Set

    SetupService setupService
    steakos.agents.AicBridgeService aicBridgeService
    steakos.security.SetupTokenService setupTokenService
    steakos.security.AuthAccountService authAccountService
    DemoSeedService demoSeedService
    OrangeSteakHouseSeedService orangeSteakHouseSeedService
    HeardCookArchitectsSeedService heardCookArchitectsSeedService
    TwentyOneToysSeedService twentyOneToysSeedService
    CompanyContextService companyContextService
    SpringSecurityService springSecurityService

    /** GET /api/setup/status */
    def status() {
        Map body = setupService.statusMap(resolveNpub(null))
        boolean tokenRequired = setupTokenService?.enforced() && body?.setupComplete != true
        if (tokenRequired) {
            setupTokenService.ensureMaterial()
        }
        body.setupTokenRequired = tokenRequired
        render(body as JSON)
    }

    /** GET /api/setup/gold-coverage — what this alpha preview includes. */
    def goldCoverage() {
        render(new steakos.configuration.GoldCoverageService().report() as JSON)
    }

    /** GET /api/setup/draft */
    def draftGet() {
        render(setupService.getDraft(resolveNpub(null)) as JSON)
    }

    /** PUT /api/setup/draft */
    def draftPut() {
        try {
            Map body = (request.JSON as Map) ?: [:]
            Integer step = body.step != null ? body.step as Integer : null
            Map draft = (body.draft as Map) ?: body
            draft.remove('step')
            setupService.saveDraft(resolveNpub(body), step, draft)
            render(setupService.getDraft(resolveNpub(body)) as JSON)
        } catch (IllegalStateException e) {
            render(status: 409, text: ([error: e.message, code: 'SETUP_COMPLETE'] as JSON))
        } catch (IllegalArgumentException e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /** POST /api/setup/apply */
    def apply() {
        try {
            Map body = (request.JSON as Map) ?: [:]
            Map draft = (body.draft as Map) ?: body
            Map result = setupService.apply(resolveNpub(body), draft, currentUsername())
            boolean wantHermes = draft.hermesAgentAi == true || draft.hermesAgentAi?.toString() == 'true'
            result.hermes = aicBridgeService.setAgentAi(
                    resolveNpub(body), wantHermes, wantHermes, publicApiBase(), currentUsername())
            render([ok: true, result: result, status: setupService.statusMap(resolveNpub(body))] as JSON)
        } catch (IllegalStateException e) {
            // Only "already complete" — do not match "completing" / "incomplete" substrings.
            boolean already = (e.message ?: '').toLowerCase().contains('already complete')
            String code = already ? 'SETUP_COMPLETE' : 'SETUP_ERROR'
            render(status: already ? 409 : 400, text: ([error: e.message, code: code] as JSON))
        } catch (IllegalArgumentException e) {
            render(status: 400, text: ([error: e.message] as JSON))
        } catch (Exception e) {
            render(status: 500, text: ([error: e.message, code: 'SETUP_APPLY_FAILED'] as JSON))
        }
    }

    /** POST /api/setup/complete */
    def complete() {
        try {
            Map body = (request.JSON as Map) ?: [:]
            String npub = resolveNpub(body)
            String actor = currentUsername()
            // Commit setupComplete alone first — hooks/demo must not share that transaction.
            setupService.complete(npub, actor)
            try {
                setupService.runAfterCompleteHooks(npub, actor)
            } catch (Exception e) {
                // non-fatal: setup is already complete
            }
            Map demo = null
            boolean wantDemo = body.seedDemo == null || body.seedDemo == true || body.seedDemo == 'true'
            Map heard = null
            Map toys = null
            if (wantDemo) {
                try {
                    companyContextService?.ensureBootstrapped()
                    User.findAllByEnabled(true).each { User u ->
                        companyContextService?.companiesFor(u)?.each { le ->
                            boolean isDef = le?.code == steakos.configuration.LegalEntity.CODE_PRIMARY
                            companyContextService.ensureMembership(u, le, isDef)
                        }
                    }
                    demo = orangeSteakHouseSeedService?.ensureAndSeed()
                    heard = heardCookArchitectsSeedService?.ensureAndSeed()
                    toys = twentyOneToysSeedService?.ensureAndSeed()
                } catch (Exception e) {
                    demo = [error: e.message]
                }
            }
            // Completing setup adopts the configured (LIVE primary) company for this user.
            try {
                User u = springSecurityService.currentUser as User
                steakos.configuration.LegalEntity primary =
                        steakos.configuration.LegalEntity.findByCode(steakos.configuration.LegalEntity.CODE_PRIMARY)
                if (u && primary) {
                    companyContextService?.adoptCompany(u, session, primary)
                }
            } catch (ignored) {
            }
            Map status = setupService.statusMap(npub)
            if (status?.setupComplete) {
                setupTokenService?.discard()
            }
            if (!status?.setupComplete) {
                render(status: 500, text: ([
                        error: 'Setup complete did not persist setupComplete=true',
                        code : 'SETUP_COMPLETE_NOT_PERSISTED',
                        status: status,
                ] as JSON))
                return
            }
            render([ok: true, status: status, demoSeed: demo, heardCookSeed: heard, twentyOneToysSeed: toys] as JSON)
        } catch (IllegalStateException e) {
            render(status: 400, text: ([error: e.message, code: 'SETUP_INCOMPLETE'] as JSON))
        }
    }

    /** POST /api/setup/demo-seed — Orange Steak House pack (PDR-026); falls back to Iron seed if needed */
    def demoSeed() {
        try {
            if (orangeSteakHouseSeedService != null) {
                companyContextService?.ensureBootstrapped()
                render(orangeSteakHouseSeedService.ensureAndSeed() as JSON)
                return
            }
            Map body = (request.JSON as Map) ?: [:]
            render(demoSeedService.seedDemo(resolveNpub(body)) as JSON)
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /** POST /api/setup/demo-reset — Admin wipe+reseed Orange Steak House only */
    @Secured(['ROLE_ADMIN'])
    def demoReset() {
        if (isAgentPrincipal()) {
            render(status: 403, text: ([error: 'Agents cannot reset demo', code: 'AGENT_DEMO_RESET_DENIED'] as JSON))
            return
        }
        try {
            Map result = orangeSteakHouseSeedService.resetDemo()
            render([ok: true] + result as JSON)
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message, code: 'DEMO_RESET_FAILED'] as JSON))
        }
    }

    /** POST /api/setup/heard-cook-seed — ensure Heard & Cook Architects pack */
    def heardCookSeed() {
        try {
            companyContextService?.ensureBootstrapped()
            render(heardCookArchitectsSeedService.ensureAndSeed() as JSON)
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /** POST /api/setup/heard-cook-reset — Admin wipe+reseed Heard & Cook only */
    @Secured(['ROLE_ADMIN'])
    def heardCookReset() {
        if (isAgentPrincipal()) {
            render(status: 403, text: ([error: 'Agents cannot reset demo', code: 'AGENT_DEMO_RESET_DENIED'] as JSON))
            return
        }
        try {
            Map result = heardCookArchitectsSeedService.resetDemo()
            render([ok: true] + result as JSON)
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message, code: 'HEARD_COOK_RESET_FAILED'] as JSON))
        }
    }

    /** POST /api/setup/twenty-one-toys-seed — ensure 21 Toys Co. pack (PDR-026) */
    def twentyOneToysSeed() {
        try {
            companyContextService?.ensureBootstrapped()
            render(twentyOneToysSeedService.ensureAndSeed() as JSON)
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /** POST /api/setup/twenty-one-toys-reset — Admin wipe+reseed 21 Toys Co. only */
    @Secured(['ROLE_ADMIN'])
    def twentyOneToysReset() {
        if (isAgentPrincipal()) {
            render(status: 403, text: ([error: 'Agents cannot reset demo', code: 'AGENT_DEMO_RESET_DENIED'] as JSON))
            return
        }
        try {
            Map result = twentyOneToysSeedService.resetDemo()
            render([ok: true] + result as JSON)
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message, code: 'TWENTY_ONE_TOYS_RESET_FAILED'] as JSON))
        }
    }

    /** POST /api/setup/reset — admin full reset (ADR-037: denied for agents) */
    def reset() {
        if (isAgentPrincipal()) {
            render(status: 403, text: ([error: 'Agents cannot reset setup', code: 'AGENT_SETUP_RESET_DENIED'] as JSON))
            return
        }
        try {
            Map body = (request.JSON as Map) ?: [:]
            boolean wipeAll = body.wipeAll == true || body.wipeAll == 'true' ||
                    body.wipeMode == 'all'
            boolean wipe = wipeAll || body.wipeSeed == true || body.wipeSeed == 'true' ||
                    body.wipeMode == 'seed'
            Map result = setupService.reset(resolveNpub(body), wipe, wipeAll, currentUsername())
            Map status = setupService.statusMap(resolveNpub(body))
            render([
                    ok      : true,
                    wiped   : wipe,
                    wipeAll : wipeAll,
                    backup  : result?.backup,
                    wipe    : result?.wipe ? [
                            truncatedCount: (result.wipe.truncated as List)?.size() ?: 0,
                            kept          : result.wipe.kept,
                            skippedCount  : (result.wipe.skipped as List)?.size() ?: 0,
                    ] : null,
                    status  : status,
            ] as JSON)
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message, code: 'SETUP_RESET_FAILED'] as JSON))
        }
    }

    /**
     * POST /api/setup/template-tier — switch metal pack + families without wizard reset.
     * Body: { "templateTier": "BRONZE" } optional enabledFamilies, pluginDepth, messaging.
     * Only metals open for metal selection are accepted (Silver stays locked until DoD).
     */
    def templateTier() {
        if (isAgentPrincipal()) {
            render(status: 403, text: ([error: 'Agents cannot change template tier', code: 'AGENT_TEMPLATE_DENIED'] as JSON))
            return
        }
        try {
            Map body = (request.JSON as Map) ?: [:]
            String tier = (body.templateTier ?: body.tier) as String
            if (!tier?.trim()) {
                render(status: 400, text: ([error: 'templateTier required'] as JSON))
                return
            }
            List override = body.enabledFamilies instanceof List ? (body.enabledFamilies as List) : null
            Map options = [:]
            if (body.pluginDepth instanceof Map) options.pluginDepth = body.pluginDepth
            if (body.messaging instanceof Map) options.messaging = body.messaging
            if (body.enabledDesks instanceof List) options.enabledDesks = body.enabledDesks
            Map status = setupService.setTemplateTier(resolveNpub(body), tier, override, options ?: null)
            render([ok: true, status: status] as JSON)
        } catch (IllegalArgumentException e) {
            String msg = e.message ?: ''
            String code = msg.contains('cannot enable families') ? 'COPPER_FAMILY_FORBIDDEN'
                    : msg.contains('privacy') || msg.contains('acknowledgement') ? 'HR_PRIVACY_ACK_REQUIRED'
                    : 'METAL_NOT_OPEN_FOR_SELECTION'
            render(status: 400, text: ([error: e.message, code: code] as JSON))
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /**
     * POST /api/setup/pack-options — messaging toggles (+ optional pluginDepth) for current tier.
     * Body: { "messaging": { "emailEnabled": false, "telegramEnabled": false }, "pluginDepth"?: {...} }
     * Does not change template tier; Silver+ depth remains Advanced (pack-mandatory).
     */
    def packOptions() {
        if (isAgentPrincipal()) {
            render(status: 403, text: ([error: 'Agents cannot change pack options', code: 'AGENT_PACK_DENIED'] as JSON))
            return
        }
        try {
            Map body = (request.JSON as Map) ?: [:]
            Map options = [:]
            if (body.messaging instanceof Map) {
                options.messaging = body.messaging
            } else if (body.containsKey('emailEnabled') || body.containsKey('telegramEnabled')) {
                options.messaging = [
                        emailEnabled   : body.emailEnabled,
                        telegramEnabled: body.telegramEnabled
                ]
            }
            if (body.pluginDepth instanceof Map) options.pluginDepth = body.pluginDepth
            if (!options) {
                render(status: 400, text: ([error: 'messaging or pluginDepth required'] as JSON))
                return
            }
            Map status = setupService.setPackOptions(resolveNpub(body), options)
            render([ok: true, status: status] as JSON)
        } catch (IllegalArgumentException e) {
            render(status: 400, text: ([error: e.message] as JSON))
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /**
     * POST /api/setup/whatsapp — Gold opt-in credentials.
     * Body: whatsappEnabled, phoneNumberId, optional apiBase, optional accessToken (write-only).
     * Response never includes the access token.
     */
    def whatsapp() {
        if (isAgentPrincipal()) {
            render(status: 403, text: ([error: 'Agents cannot change WhatsApp settings', code: 'AGENT_WHATSAPP_DENIED'] as JSON))
            return
        }
        try {
            Map body = (request.JSON as Map) ?: [:]
            Map saved = setupService.saveWhatsAppSettings(resolveNpub(body), body)
            Map status = setupService.statusMap(resolveNpub(body))
            render([ok: true, whatsapp: saved, status: status] as JSON)
        } catch (IllegalArgumentException e) {
            render(status: 400, text: ([error: e.message] as JSON))
        } catch (Exception ignored) {
            render(status: 400, text: ([error: 'WhatsApp settings could not be saved'] as JSON))
        }
    }

    /**
     * POST /api/setup/accounts — create Admin and/or CEO on a fresh install (no session yet).
     * Body: adminUsername, adminPassword, ceoUsername, ceoPassword, ceoDisplayName.
     * Either password may be omitted so the wizard can save Admin before CEO exists.
     */
    def provisionAccounts() {
        if (setupClosed()) return
        try {
            Map body = (request.JSON as Map) ?: [:]
            String adminUsername = ((body.adminUsername as String) ?: 'admin').trim().toLowerCase()
            String adminPassword = body.adminPassword as String
            String ceoUsername = ((body.ceoUsername as String) ?: '').trim().toLowerCase()
            String ceoPassword = body.ceoPassword as String
            String ceoDisplayName = (body.ceoDisplayName as String) ?: 'CEO'
            boolean doAdmin = adminPassword?.trim()
            boolean doCeo = ceoPassword?.trim()
            if (!doAdmin && !doCeo) {
                render(status: 400, text: ([error: 'Admin or CEO password is required'] as JSON))
                return
            }
            if (doAdmin && !adminUsername) {
                render(status: 400, text: ([error: 'Admin username is required'] as JSON))
                return
            }
            if (doCeo && !ceoUsername) {
                render(status: 400, text: ([error: 'CEO username is required'] as JSON))
                return
            }
            if (doCeo && ceoUsername == adminUsername) {
                render(status: 400, text: ([error: 'CEO username must be different from the Admin username'] as JSON))
                return
            }
            User admin = null
            User ceo = null
            if (doAdmin) {
                admin = authAccountService.createOrUpdateUser(
                        adminUsername, adminPassword, ['ROLE_USER', 'ROLE_ADMIN'], 'Admin')
                try {
                    springSecurityService?.reauthenticate(adminUsername)
                } catch (ignored) {
                }
            }
            if (doCeo) {
                ceo = authAccountService.createOrUpdateUser(
                        ceoUsername, ceoPassword, ['ROLE_USER', 'ROLE_CEO', 'ROLE_ADMIN'], ceoDisplayName)
            }
            render([
                    ok   : true,
                    admin: admin ? [username: admin.username, totpEnabled: !!admin.totpEnabled] : null,
                    ceo  : ceo ? [username: ceo.username, totpEnabled: !!ceo.totpEnabled] : null,
            ] as JSON)
        } catch (IllegalArgumentException e) {
            render(status: 400, text: ([error: e.message] as JSON))
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /** GET /api/setup/accounts — totp flags for the wizard finish check */
    def accountStatus() {
        String adminName = params.admin as String
        User admin = adminName ? authAccountService?.findByUsername(adminName.trim().toLowerCase()) : null
        if (!admin) admin = authAccountService?.findByUsername('admin')
        if (!admin) {
            admin = User.list().find { User u ->
                Collection a = u.authorities*.authority ?: []
                a.contains('ROLE_ADMIN') && !a.contains('ROLE_CEO')
            }
        }
        String ceoName = params.ceo as String
        User ceo = ceoName ? authAccountService.findByUsername(ceoName) : null
        if (!ceo) {
            ceo = User.list().find { User u ->
                u.username != 'admin' && u.authorities*.authority?.contains('ROLE_CEO')
            }
        }
        render([
                admin: admin ? [username: admin.username, totpEnabled: !!admin.totpEnabled] : null,
                ceo  : ceo ? [username: ceo.username, totpEnabled: !!ceo.totpEnabled] : null,
        ] as JSON)
    }

    /** POST /api/setup/totp/begin — enrol authenticator for Admin or CEO during setup */
    def setupTotpBegin() {
        if (setupClosed()) return
        try {
            Map body = (request.JSON as Map) ?: [:]
            User target = setupOperator(body.username as String)
            // The wizard always issues a fresh QR. An authenticator left on from
            // an earlier run must not hide setup. Confirm replaces the recovery codes.
            render(authAccountService.beginTotpEnrol(target) as JSON)
        } catch (IllegalArgumentException e) {
            render(status: 400, text: ([error: e.message] as JSON))
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /** POST /api/setup/totp/confirm — confirm authenticator code during setup */
    def setupTotpConfirm() {
        if (setupClosed()) return
        try {
            Map body = (request.JSON as Map) ?: [:]
            User target = setupOperator(body.username as String)
            String username = target.username
            Collection auths = target.authorities*.authority ?: []
            target.discard()
            Map result = authAccountService.confirmTotpEnrol(target, body.code as String)
            boolean setupAdmin = auths.contains('ROLE_ADMIN') && !auths.contains('ROLE_CEO')
            if (setupAdmin || username == 'admin') {
                try {
                    springSecurityService?.reauthenticate(username)
                } catch (ignored) {
                }
                session?.setAttribute(steakos.security.TotpGateFilter.SESSION_TOTP_OK, Boolean.TRUE)
            }
            render(result as JSON)
        } catch (IllegalArgumentException e) {
            render(status: 400, text: ([error: e.message, code: 'INVALID_CODE'] as JSON))
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    /** Account enrolment is only for the open wizard. After setup, these calls stop. */
    private boolean setupClosed() {
        boolean complete
        try {
            complete = setupService?.statusMap(null)?.setupComplete == true
        } catch (Exception ignored) {
            render(status: 503, contentType: 'application/json',
                    text: '{"error":"Setup status unavailable","code":"SETUP_STATUS_UNAVAILABLE"}')
            return true
        }
        if (!complete) return false
        render(status: 401, contentType: 'application/json', text: '{"error":"Unauthorized","code":"UNAUTHORIZED"}')
        return true
    }

    /** Destructive setup actions: admin, and in production a recent authenticator step-up plus the wipe flag. */
    private boolean allowMaintenance(String action) {
        if (isAgentPrincipal()) {
            render(status: 403, contentType: 'application/json',
                    text: '{"error":"Agents cannot perform this action","code":"AGENT_DENIED"}')
            return false
        }
        if (!springSecurityService?.isLoggedIn()) {
            render(status: 401, contentType: 'application/json', text: '{"error":"Unauthorized","code":"UNAUTHORIZED"}')
            return false
        }
        Collection auths = springSecurityService.authentication?.authorities*.authority ?: []
        if (!auths.contains('ROLE_ADMIN')) {
            render(status: 403, contentType: 'application/json', text: '{"error":"Forbidden","code":"FORBIDDEN"}')
            return false
        }
        boolean wipe = action in ['reset', 'demoReset', 'heardCookReset', 'twentyOneToysReset']
        if (wipe && steakos.security.ProductionSecrets.productionFlag()) {
            String flag = System.getenv('STEAKOS_MAINTENANCE_WIPE')
            boolean enabled = flag == 'true' || flag == '1'
            if (!enabled) {
                render(status: 403, contentType: 'application/json',
                        text: '{"error":"Forbidden","code":"WIPE_DISABLED"}')
                return false
            }
            Long at = session?.getAttribute(steakos.security.TotpGateFilter.SESSION_TOTP_AT) as Long
            long age = at == null ? Long.MAX_VALUE : (System.currentTimeMillis() - at.longValue())
            if (age > 5L * 60L * 1000L) {
                render(status: 403, contentType: 'application/json',
                        text: '{"error":"Forbidden","code":"STEP_UP_REQUIRED"}')
                return false
            }
        }
        return true
    }

    private User setupOperator(String username) {
        String u = username?.trim()?.toLowerCase()
        if (!u) {
            throw new IllegalArgumentException('username required')
        }
        User user = authAccountService.findByUsername(u)
        if (!user) {
            throw new IllegalArgumentException('Create the account (save passwords) before setting up the authenticator')
        }
        Collection auths = user.authorities*.authority ?: []
        boolean ceo = auths.contains('ROLE_CEO')
        boolean admin = (auths.contains('ROLE_ADMIN') && !ceo) || u == 'admin'
        if (!admin && !ceo) {
            throw new IllegalArgumentException('Only the Admin and CEO accounts can be enrolled during setup')
        }
        user
    }

    /** POST /api/setup/privacy/hr-ack — Bronze BR-R6 privacy acknowledgement for HR */
    def privacyHrAck() {
        if (isAgentPrincipal()) {
            render(status: 403, text: ([error: 'Agents cannot acknowledge privacy', code: 'AGENT_PRIVACY_DENIED'] as JSON))
            return
        }
        try {
            Map body = (request.JSON as Map) ?: [:]
            Map status = setupService.acknowledgeHrPrivacy(resolveNpub(body), currentUsername())
            render([ok: true, status: status] as JSON)
        } catch (Exception e) {
            render(status: 400, text: ([error: e.message] as JSON))
        }
    }

    private boolean isAgentPrincipal() {
        def auth = springSecurityService?.authentication
        if (!auth?.authenticated) return false
        Collection authorities = auth.authorities*.authority
        boolean hasAi = authorities?.contains('ROLE_AI')
        boolean hasAdmin = authorities?.contains('ROLE_ADMIN') || authorities?.contains('ROLE_C')
        return hasAi && !hasAdmin
    }

    /** GET /api/setup/check */
    def check() {
        render(setupService.consistencyReport(resolveNpub(null)) as JSON)
    }

    /** GET /api/setup/profile — Company profile (read-only tenant config) */
    def profile() {
        render(setupService.profile(resolveNpub(null), currentUsername()) as JSON)
    }

    private String resolveNpub(Map body) {
        if (body?.npubOwner) return body.npubOwner as String
        User u = springSecurityService?.currentUser as User
        if (u?.npub) return u.npub
        return 'user:admin'
    }

    private String publicApiBase() {
        String host = request?.serverName ?: '127.0.0.1'
        int port = 6060
        try {
            def configured = grailsApplication?.config?.getProperty('server.port', Integer, 6060)
            if (configured) port = configured as int
        } catch (ignored) {
        }
        "http://${host}:${port}"
    }

    private String currentUsername() {
        User u = springSecurityService?.currentUser as User
        u?.username ?: 'admin'
    }
}
