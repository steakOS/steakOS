// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.service.AfterSalesGoldService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class AfterSalesGoldApiController {

    AfterSalesGoldService afterSalesGoldService
    steakos.configuration.TenantNpubService tenantNpubService

    def jobs() { render(afterSalesGoldService.jobs(npub()) as JSON) }
    def addJob() { render(afterSalesGoldService.addJob(npub(), body()) as JSON) }
    def recalls() { render(afterSalesGoldService.recalls(npub()) as JSON) }
    def addRecall() { render(afterSalesGoldService.addRecall(npub(), body()) as JSON) }
    def queues() { render(afterSalesGoldService.queues(npub()) as JSON) }
    def addQueue() { render(afterSalesGoldService.addQueue(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
