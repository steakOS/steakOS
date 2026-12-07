// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import steakos.helper.SimpleTypeService

@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class CatalogApiController {

    SimpleTypeService simpleTypeService
    steakos.configuration.TenantNpubService tenantNpubService

    def typeCodes() {
        String npub = tenantNpubService.resolve(session, params)
        render([families: simpleTypeService.catalog(npub)] as JSON)
    }

    def typeCodesForFamily() {
        String npub = tenantNpubService.resolve(session, params)
        simpleTypeService.ensure(npub)
        boolean enabledOnly = params.enabledOnly?.toString() != 'false'
        render([items: simpleTypeService.list(npub, params.family as String, enabledOnly)] as JSON)
    }

    def addTypeCode() {
        String npub = tenantNpubService.resolve(session, params)
        Map body = (request.JSON as Map) ?: [:]
        render(status: 201, text: (simpleTypeService.add(npub, body.family as String, body.code as String, body.name as String) as JSON))
    }

    def updateTypeCode() {
        String npub = tenantNpubService.resolve(session, params)
        Map body = (request.JSON as Map) ?: [:]
        boolean enabled = body.enabled == true || body.enabled?.toString()?.equalsIgnoreCase('true')
        render(simpleTypeService.setEnabled(npub, params.long('id'), enabled) as JSON)
    }

    def deleteTypeCode() {
        String npub = tenantNpubService.resolve(session, params)
        simpleTypeService.delete(npub, params.long('id'))
        render([ok: true] as JSON)
    }
}
