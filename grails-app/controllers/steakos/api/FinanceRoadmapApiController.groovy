// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.finance.FinanceRoadmapService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class FinanceRoadmapApiController {

    FinanceRoadmapService financeRoadmapService
    steakos.configuration.TenantNpubService tenantNpubService

    def assets() { render(financeRoadmapService.assets(npub()) as JSON) }
    def addAsset() { render(financeRoadmapService.addAsset(npub(), body()) as JSON) }
    def runs() { render(financeRoadmapService.runs(npub()) as JSON) }
    def addRun() { render(financeRoadmapService.addRun(npub(), body()) as JSON) }
    def filings() { render(financeRoadmapService.filings(npub()) as JSON) }
    def addFiling() { render(financeRoadmapService.addFiling(npub(), body()) as JSON) }
    def hedges() { render(financeRoadmapService.hedges(npub()) as JSON) }
    def addHedge() { render(financeRoadmapService.addHedge(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
