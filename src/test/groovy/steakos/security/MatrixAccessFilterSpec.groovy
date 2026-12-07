// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.security

import jakarta.servlet.FilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import spock.lang.Specification
import steakos.User

class MatrixAccessFilterSpec extends Specification {

    def cleanup() {
        SecurityContextHolder.clearContext()
    }

    def "a signed-in user the filter cannot resolve is rejected"() {
        given:
        SecurityContextHolder.context.authentication = new UsernamePasswordAuthenticationToken(
                'admin', null, [new SimpleGrantedAuthority('ROLE_ADMIN')])
        def filter = new MatrixAccessFilter()
        filter.authAccountService = Stub(AuthAccountService) {
            findByUsername(_) >> null
        }
        def request = new MockHttpServletRequest('POST', '/api/setup/reset')
        def response = new MockHttpServletResponse()
        def chain = Mock(FilterChain)

        when:
        filter.doFilter(request, response, chain)

        then:
        response.status == 403
        response.contentAsString.contains('MATRIX_USER_UNKNOWN')
        0 * chain.doFilter(_, _)
    }

    def "an open wizard can save a draft even when the account cannot be resolved"() {
        given:
        SecurityContextHolder.context.authentication = new UsernamePasswordAuthenticationToken(
                'admin', null, [new SimpleGrantedAuthority('ROLE_ADMIN')])
        def filter = new MatrixAccessFilter()
        filter.authAccountService = Stub(AuthAccountService) {
            findByUsername(_) >> null
        }
        filter.setupService = Stub(steakos.configuration.SetupService) {
            statusMap(_) >> [setupComplete: false]
        }
        def request = new MockHttpServletRequest('PUT', '/api/setup/draft')
        def response = new MockHttpServletResponse()
        def chain = Mock(FilterChain)

        when:
        filter.doFilter(request, response, chain)

        then:
        1 * chain.doFilter(_, _)
    }

    def "a fresh install still opens the wizard when setup status cannot be read"() {
        given:
        SecurityContextHolder.context.authentication = new UsernamePasswordAuthenticationToken(
                'admin', null, [new SimpleGrantedAuthority('ROLE_ADMIN')])
        def filter = new MatrixAccessFilter()
        filter.authAccountService = Stub(AuthAccountService) {
            findByUsername(_) >> null
        }
        filter.setupService = Stub(steakos.configuration.SetupService) {
            statusMap(_) >> { throw new IllegalStateException('setup status unreadable') }
        }
        def request = new MockHttpServletRequest('GET', '/api/setup/status;jsessionid=abc')
        def response = new MockHttpServletResponse()
        def chain = Mock(FilterChain)

        when:
        filter.doFilter(request, response, chain)

        then:
        1 * chain.doFilter(_, _)
    }

    def "an anonymous authority is not a missing account"() {
        given:
        SecurityContextHolder.context.authentication = new UsernamePasswordAuthenticationToken(
                'not-a-user', null, [new SimpleGrantedAuthority('ROLE_ANONYMOUS')])
        def filter = new MatrixAccessFilter()
        filter.authAccountService = Stub(AuthAccountService) {
            findByUsername(_) >> null
        }
        def request = new MockHttpServletRequest('GET', '/api/setup/status')
        def response = new MockHttpServletResponse()
        def chain = Mock(FilterChain)

        when:
        filter.doFilter(request, response, chain)

        then:
        1 * chain.doFilter(_, _)
    }

    def "a finished setup still rejects an account the filter cannot resolve"() {
        given:
        SecurityContextHolder.context.authentication = new UsernamePasswordAuthenticationToken(
                'admin', null, [new SimpleGrantedAuthority('ROLE_ADMIN')])
        def filter = new MatrixAccessFilter()
        filter.authAccountService = Stub(AuthAccountService) {
            findByUsername(_) >> null
        }
        filter.setupService = Stub(steakos.configuration.SetupService) {
            statusMap(_) >> [setupComplete: true]
        }
        def request = new MockHttpServletRequest('PUT', '/api/setup/draft')
        def response = new MockHttpServletResponse()
        def chain = Mock(FilterChain)

        when:
        filter.doFilter(request, response, chain)

        then:
        response.status == 403
        response.contentAsString.contains('MATRIX_USER_UNKNOWN')
        0 * chain.doFilter(_, _)
    }

    def "an admin with no company npub can still change setup"() {
        given:
        SecurityContextHolder.context.authentication = new UsernamePasswordAuthenticationToken(
                'admin', null, [new SimpleGrantedAuthority('ROLE_ADMIN')])
        def filter = new MatrixAccessFilter()
        filter.authAccountService = Stub(AuthAccountService) {
            findByUsername('admin') >> new User(username: 'admin', npub: null)
        }
        filter.companyConfigService = Stub(steakos.configuration.CompanyConfigService) {
            enabledDesks('user:admin') >> ['core', 'sales', 'finance', 'delivery']
            enabledFamilies(_) >> ['core', 'sales']
            getString(_, _, _) >> 'BRONZE'
        }
        filter.roleProfileService = Stub(RoleProfileService) {
            effectivePermissions(_, _, _) >> [system: [setup: true, configuration: true], desks: [:]]
        }
        def request = new MockHttpServletRequest('POST', '/api/setup/template-tier')
        def response = new MockHttpServletResponse()
        def chain = Mock(FilterChain)

        when:
        filter.doFilter(request, response, chain)

        then:
        1 * chain.doFilter(_, _)
    }

    def "a permission lookup failure does not let a mutation through"() {
        given:
        SecurityContextHolder.context.authentication = new UsernamePasswordAuthenticationToken(
                'admin', null, [new SimpleGrantedAuthority('ROLE_ADMIN')])
        def filter = new MatrixAccessFilter()
        filter.authAccountService = Stub(AuthAccountService) {
            findByUsername(_) >> new User(username: 'admin', npub: 'npub1example')
        }
        filter.companyConfigService = Stub(steakos.configuration.CompanyConfigService) {
            enabledFamilies(_) >> ['sales']
            getString(_, _, _) >> null
        }
        filter.roleProfileService = Stub(RoleProfileService) {
            effectivePermissions(_, _, _) >> { throw new IllegalStateException('boom-secret') }
        }
        def request = new MockHttpServletRequest('POST', '/api/setup/reset')
        def response = new MockHttpServletResponse()
        def chain = Mock(FilterChain)

        when:
        filter.doFilter(request, response, chain)

        then:
        response.status == 503
        response.contentAsString.contains('AUTHZ_UNAVAILABLE')
        !response.contentAsString.contains('boom-secret')
        0 * chain.doFilter(_, _)
    }
}
