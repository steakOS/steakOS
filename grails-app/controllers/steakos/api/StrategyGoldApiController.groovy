// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.strategy.StrategyGoldService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class StrategyGoldApiController {

    StrategyGoldService strategyGoldService
    steakos.configuration.TenantNpubService tenantNpubService

    def factors() { render(strategyGoldService.factors(npub()) as JSON) }
    def addFactor() { render(strategyGoldService.addFactor(npub(), body()) as JSON) }
    def assessments() { render(strategyGoldService.assessments(npub()) as JSON) }
    def addAssessment() { render(strategyGoldService.addAssessment(npub(), body()) as JSON) }
    def restructures() { render(strategyGoldService.restructures(npub()) as JSON) }
    def addRestructure() { render(strategyGoldService.addRestructure(npub(), body()) as JSON) }
    def initiatives() { render(strategyGoldService.initiatives(npub()) as JSON) }
    def addInitiative() { render(strategyGoldService.addInitiative(npub(), body()) as JSON) }
    def units() { render(strategyGoldService.units(npub()) as JSON) }
    def addUnit() { render(strategyGoldService.addUnit(npub(), body()) as JSON) }
    def experiences() { render(strategyGoldService.experiences(npub()) as JSON) }
    def addExperience() { render(strategyGoldService.addExperience(npub(), body()) as JSON) }
    def messages() { render(strategyGoldService.messages(npub()) as JSON) }
    def addMessage() { render(strategyGoldService.addMessage(npub(), body()) as JSON) }
    def models() { render(strategyGoldService.models(npub()) as JSON) }
    def addModel() { render(strategyGoldService.addModel(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
