// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.digital.DigitalGoldService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class DigitalGoldApiController {

    DigitalGoldService digitalGoldService
    steakos.configuration.TenantNpubService tenantNpubService

    def principles() { render(digitalGoldService.principles(npub()) as JSON) }
    def addPrinciple() { render(digitalGoldService.addPrinciple(npub(), body()) as JSON) }
    def decisions() { render(digitalGoldService.decisions(npub()) as JSON) }
    def addDecision() { render(digitalGoldService.addDecision(npub(), body()) as JSON) }
    def boards() { render(digitalGoldService.boards(npub()) as JSON) }
    def addBoard() { render(digitalGoldService.addBoard(npub(), body()) as JSON) }
    def boardDecisions() { render(digitalGoldService.boardDecisions(npub()) as JSON) }
    def addBoardDecision() { render(digitalGoldService.addBoardDecision(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
