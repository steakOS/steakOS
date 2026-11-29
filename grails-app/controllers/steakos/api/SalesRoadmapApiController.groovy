// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.sales.SalesRoadmapService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class SalesRoadmapApiController {

    SalesRoadmapService salesRoadmapService
    steakos.configuration.TenantNpubService tenantNpubService

    def channels() { render(salesRoadmapService.channels(npub()) as JSON) }
    def addChannel() { render(salesRoadmapService.addChannel(npub(), body()) as JSON) }
    def storefronts() { render(salesRoadmapService.storefronts(npub()) as JSON) }
    def addStorefront() { render(salesRoadmapService.addStorefront(npub(), body()) as JSON) }
    def partners() { render(salesRoadmapService.partners(npub()) as JSON) }
    def addPartner() { render(salesRoadmapService.addPartner(npub(), body()) as JSON) }
    def cpq() { render(salesRoadmapService.cpq(npub()) as JSON) }
    def addCpq() { render(salesRoadmapService.addCpq(npub(), body()) as JSON) }

    private String npub() {
        tenantNpubService.resolve(session, params)
    }

    private Map body() {
        (request.JSON instanceof Map) ? (request.JSON as Map) : [:]
    }
}
