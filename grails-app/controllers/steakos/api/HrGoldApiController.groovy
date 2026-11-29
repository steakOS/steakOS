// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.human.HrGoldService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class HrGoldApiController {

    HrGoldService hrGoldService
    steakos.configuration.TenantNpubService tenantNpubService

    def courses() { render(hrGoldService.courses(npub()) as JSON) }
    def addCourse() { render(hrGoldService.addCourse(npub(), body()) as JSON) }
    def records() { render(hrGoldService.records(npub()) as JSON) }
    def addRecord() { render(hrGoldService.addRecord(npub(), body()) as JSON) }
    def benefits() { render(hrGoldService.benefits(npub()) as JSON) }
    def addBenefit() { render(hrGoldService.addBenefit(npub(), body()) as JSON) }
    def measures() { render(hrGoldService.measures(npub()) as JSON) }
    def addMeasure() { render(hrGoldService.addMeasure(npub(), body()) as JSON) }

    private String npub() { tenantNpubService.resolve(session, params) }
    private Map body() { (request.JSON instanceof Map) ? (request.JSON as Map) : [:] }
}
