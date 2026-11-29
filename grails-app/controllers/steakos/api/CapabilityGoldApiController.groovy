// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.capability.CapabilityGoldService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class CapabilityGoldApiController {

    CapabilityGoldService capabilityGoldService
    steakos.configuration.TenantNpubService tenantNpubService

    def measures() { render(capabilityGoldService.measures(npub()) as JSON) }
    def addMeasure() { render(capabilityGoldService.addMeasure(npub(), body()) as JSON) }
    def improvements() { render(capabilityGoldService.improvements(npub()) as JSON) }
    def addImprovement() { render(capabilityGoldService.addImprovement(npub(), body()) as JSON) }
    def kpis() { render(capabilityGoldService.kpis(npub()) as JSON) }
    def addKpi() { render(capabilityGoldService.addKpi(npub(), body()) as JSON) }
    def readings() { render(capabilityGoldService.readings(npub()) as JSON) }
    def addReading() { render(capabilityGoldService.addReading(npub(), body()) as JSON) }
    def projects() { render(capabilityGoldService.projects(npub()) as JSON) }
    def addProject() { render(capabilityGoldService.addProject(npub(), body()) as JSON) }
    def knowledge() { render(capabilityGoldService.knowledge(npub()) as JSON) }
    def addKnowledge() { render(capabilityGoldService.addKnowledge(npub(), body()) as JSON) }
    def terms() { render(capabilityGoldService.terms(npub()) as JSON) }
    def addTerm() { render(capabilityGoldService.addTerm(npub(), body()) as JSON) }
    def programs() { render(capabilityGoldService.programs(npub()) as JSON) }
    def addProgram() { render(capabilityGoldService.addProgram(npub(), body()) as JSON) }
    def systems() { render(capabilityGoldService.systems(npub()) as JSON) }
    def addSystem() { render(capabilityGoldService.addSystem(npub(), body()) as JSON) }
    def controls() { render(capabilityGoldService.controls(npub()) as JSON) }
    def addControl() { render(capabilityGoldService.addControl(npub(), body()) as JSON) }
    def ehsStandards() { render(capabilityGoldService.ehsStandards(npub()) as JSON) }
    def addEhsStandard() { render(capabilityGoldService.addEhsStandard(npub(), body()) as JSON) }
    def ehsPrograms() { render(capabilityGoldService.ehsPrograms(npub()) as JSON) }
    def addEhsProgram() { render(capabilityGoldService.addEhsProgram(npub(), body()) as JSON) }
    def ehsCapabilities() { render(capabilityGoldService.ehsCapabilities(npub()) as JSON) }
    def addEhsCapability() { render(capabilityGoldService.addEhsCapability(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
