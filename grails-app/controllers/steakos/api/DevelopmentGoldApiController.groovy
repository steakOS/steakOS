// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.development.DevelopmentGoldService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class DevelopmentGoldApiController {

    DevelopmentGoldService developmentGoldService
    steakos.configuration.TenantNpubService tenantNpubService

    def gates() { render(developmentGoldService.gates(npub()) as JSON) }
    def addGate() { render(developmentGoldService.addGate(npub(), body()) as JSON) }
    def records() { render(developmentGoldService.records(npub()) as JSON) }
    def addRecord() { render(developmentGoldService.addRecord(npub(), body()) as JSON) }
    def markets() { render(developmentGoldService.markets(npub()) as JSON) }
    def addMarket() { render(developmentGoldService.addMarket(npub(), body()) as JSON) }
    def warranties() { render(developmentGoldService.warranties(npub()) as JSON) }
    def addWarranty() { render(developmentGoldService.addWarranty(npub(), body()) as JSON) }
    def recalls() { render(developmentGoldService.recalls(npub()) as JSON) }
    def addRecall() { render(developmentGoldService.addRecall(npub(), body()) as JSON) }
    def authorities() { render(developmentGoldService.authorities(npub()) as JSON) }
    def addAuthority() { render(developmentGoldService.addAuthority(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
