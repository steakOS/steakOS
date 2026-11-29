// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.supplychain.ScmPlanService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class ScmPlanApiController {

    ScmPlanService scmPlanService
    steakos.configuration.TenantNpubService tenantNpubService

    def demands() { render(scmPlanService.demands(npub()) as JSON) }
    def addDemand() { render(scmPlanService.addDemand(npub(), body()) as JSON) }
    def schedules() { render(scmPlanService.schedules(npub()) as JSON) }
    def addSchedule() { render(scmPlanService.addSchedule(npub(), body()) as JSON) }
    def distributions() { render(scmPlanService.distributions(npub()) as JSON) }
    def addDistribution() { render(scmPlanService.addDistribution(npub(), body()) as JSON) }
    def warehouses() { render(scmPlanService.warehouses(npub()) as JSON) }
    def addWarehouse() { render(scmPlanService.addWarehouse(npub(), body()) as JSON) }
    def lastMiles() { render(scmPlanService.lastMiles(npub()) as JSON) }
    def addLastMile() { render(scmPlanService.addLastMile(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
