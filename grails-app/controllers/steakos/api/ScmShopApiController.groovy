// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.supplychain.ScmShopService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class ScmShopApiController {

    ScmShopService scmShopService
    steakos.configuration.TenantNpubService tenantNpubService

    def routes() { render(scmShopService.routes(npub()) as JSON) }
    def addRoute() { render(scmShopService.addRoute(npub(), body()) as JSON) }
    def steps() { render(scmShopService.steps(npub()) as JSON) }
    def addStep() { render(scmShopService.addStep(npub(), body()) as JSON) }
    def reports() { render(scmShopService.reports(npub()) as JSON) }
    /** MES API. Same record as the shop-floor form. */
    def addReport() { render(scmShopService.addReport(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
