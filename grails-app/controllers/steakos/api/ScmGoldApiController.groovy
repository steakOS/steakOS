// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.supplychain.ScmGoldService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class ScmGoldApiController {

    ScmGoldService scmGoldService
    steakos.configuration.TenantNpubService tenantNpubService

    def runs() { render(scmGoldService.runs(npub()) as JSON) }
    def addRun() { render(scmGoldService.addRun(npub(), body()) as JSON) }
    def dispatches() { render(scmGoldService.dispatches(npub()) as JSON) }
    def addDispatch() { render(scmGoldService.addDispatch(npub(), body()) as JSON) }
    def credits() { render(scmGoldService.credits(npub()) as JSON) }
    def addCredit() { render(scmGoldService.addCredit(npub(), body()) as JSON) }
    def installed() { render(scmGoldService.installed(npub()) as JSON) }
    def addInstalled() { render(scmGoldService.addInstalled(npub(), body()) as JSON) }
    def iboms() { render(scmGoldService.iboms(npub()) as JSON) }
    def addIbom() { render(scmGoldService.addIbom(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
