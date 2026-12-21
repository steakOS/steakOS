// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package steakos.api

import grails.converters.JSON
import grails.plugin.springsecurity.SpringSecurityService
import grails.plugin.springsecurity.annotation.Secured
import groovy.util.logging.Slf4j
import steakos.User
import steakos.api.ListPaging
import steakos.agents.*

/**
 * Agentic Resources API (AR-S0–AR-S3): /api/agents/*
 */
@Slf4j
@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class AgentsApiController {

    AgAgentService agAgentService
    AgHiveService agHiveService
    AgApprovalService agApprovalService
    AgMemoryService agMemoryService
    AgLinkService agLinkService
    SpecialistCatalogueService specialistCatalogueService
    steakos.agents.DeskSwitchService deskSwitchService
    DraftRecordService draftRecordService
    AicBridgeService aicBridgeService
    SpringSecurityService springSecurityService
    steakos.configuration.TenantNpubService tenantNpubService

    /** Open greeting: connections, then ready or /retry. */
    def aicGreet() {
        wrap { String npub -> aicBridgeService.greet(npub) }
    }

    /** AIC status for the robot pill. */
    def aicStatus() {
        wrap { String npub -> aicBridgeService.status(npub) }
    }

    /** Connect a live Hermes box. Creates or resumes the Coordinator. */
    def aicConnect() {
        wrapBody { String npub, Map body ->
            aicBridgeService.connect(npub, body.baseUrl as String)
        }
    }

    def aicDisconnect() {
        wrapBody { String npub, Map body ->
            aicBridgeService.disconnect(npub)
        }
    }

    def aicChat() {
        wrapBody { String npub, Map body ->
            aicBridgeService.chat(npub, body.text as String, body.aboutAgentKey as String)
        }
    }

    def aicClear() {
        wrapBody { String npub, Map body ->
            aicBridgeService.clearChat(npub)
        }
    }

    /** Human Admin turns Hermes Agent AI on or off. On + rotate mints a prompt. */
    def aicAgentAi() {
        if (request.getAttribute('steakos.agentUsername')) {
            render(status: 403, text: ([error: 'Agents cannot change Hermes Agent AI', code: 'AGENT_AI_DENIED'] as JSON))
            return
        }
        wrapBody { String npub, Map body ->
            boolean on = body.enabled == true || body.enabled?.toString() == 'true'
            boolean rotate = body.rotate == true || body.rotate?.toString() == 'true'
            aicBridgeService.setAgentAi(npub, on, rotate, publicApiBase(), currentActor())
        }
    }

    def aicAckToken() {
        wrap { String npub -> aicBridgeService.ackToken(npub) }
    }

    /** Company automation switches. Missing row is off. */
    def switches() {
        wrap { String npub -> [items: deskSwitchService.list(npub)] }
    }

    def switchSet() {
        wrapBody { String npub, Map body ->
            deskSwitchService.setEnabled(
                    npub,
                    body.desk as String,
                    body.family as String,
                    body.code as String,
                    body.enabled == true || body.enabled == 'true'
            )
        }
    }

    /** Draft a quote when the sales switch is on. */
    def draftQuote() {
        wrap { String npub -> draftRecordService.draftQuote(npub) }
    }

    /** Draft a service case when the after-sales switch is on. */
    def draftCase() {
        wrap { String npub -> draftRecordService.draftCase(npub) }
    }

    /** Draft a reorder purchase when the buyers switch is on. */
    def draftReorder() {
        wrap { String npub -> draftRecordService.draftReorder(npub) }
    }

    /** GS-04 catalogue. No rows, no seed. */
    def specialists() {
        try {
            render(specialistCatalogueService.catalogue() as JSON)
        } catch (IllegalStateException e) {
            render(status: 500, text: ([code: 'AGENTS_ERROR', error: e.message] as JSON))
        }
    }

    /** Promote one specialist template into a draft agent. Idempotent. Does not start it. */
    def promoteSpecialist() {
        try {
            Map body = (request.JSON instanceof Map) ? (request.JSON as Map) : [:]
            String npub = resolveNpub(body)
            Agent agent = agAgentService.promoteSpecialist(npub, params.code as String)
            if (!agent) {
                render(status: 404, text: ([code: 'NOT_FOUND', error: "specialist not found: ${params.code}"] as JSON))
                return
            }
            render(agAgentService.toMap(agent) as JSON)
        } catch (IllegalArgumentException | IllegalStateException e) {
            render(status: 400, text: ([code: 'BAD_REQUEST', error: e.message] as JSON))
        } catch (Exception e) {
            log.error('Agents API error', e)
            render(status: 500, text: ([code: 'AGENTS_ERROR', error: e.message] as JSON))
        }
    }

    // ----- Agents -----
    def agentList() {
        wrap { String npub ->
            Map page = ListPaging.pageParams(params, ListPaging.DEFAULT_MAX, ListPaging.HARD_MAX)
            Map listOpts = [sort: params.sort, order: params.order]
            Map result = agAgentService.listPage(npub, params.status as String, page.max as int, page.offset as int, listOpts)
            ListPaging.envelope(
                    (result.items as List).collect { agAgentService.toMap(it) },
                    result.total as int,
                    page.max as int,
                    page.offset as int,
                    [npubOwner: npub, sort: result.sort ?: 'name', order: result.order ?: 'asc']
            )
        }
    }

    def agentCreate() {
        wrapBody { String npub, Map body ->
            [status: 201, body: agAgentService.toMap(agAgentService.create(npub, body))]
        }
    }

    def agentShow() {
        wrap { String npub -> agAgentService.toMap(agAgentService.get(params.long('id'), npub)) }
    }

    def agentUpdate() {
        wrapBody { String npub, Map body ->
            agAgentService.toMap(agAgentService.update(params.long('id'), npub, body))
        }
    }

    def agentActivate() {
        wrapBody { String npub, Map body ->
            agAgentService.toMap(agAgentService.activate(params.long('id'), npub))
        }
    }

    def agentPause() {
        wrapBody { String npub, Map body ->
            agAgentService.toMap(agAgentService.pause(params.long('id'), npub))
        }
    }

    def agentRetire() {
        wrapBody { String npub, Map body ->
            agAgentService.toMap(agAgentService.retire(params.long('id'), npub))
        }
    }

    def agentSeedCore() {
        wrapBody { String npub, Map body ->
            [items: agAgentService.seedCoreAgents(npub).collect { agAgentService.toMap(it) }]
        }
    }

    // ----- Hives -----
    def hiveList() {
        wrap { String npub ->
            Map page = ListPaging.pageParams(params, ListPaging.DEFAULT_MAX, ListPaging.HARD_MAX)
            Map listOpts = [sort: params.sort, order: params.order]
            Map result = agHiveService.listPage(npub, params.status as String, page.max as int, page.offset as int, listOpts)
            ListPaging.envelope(
                    (result.items as List).collect { agHiveService.toMap(it) },
                    result.total as int,
                    page.max as int,
                    page.offset as int,
                    [npubOwner: npub, sort: result.sort ?: 'id', order: result.order ?: 'desc']
            )
        }
    }

    def hiveCreate() {
        wrapBody { String npub, Map body ->
            [status: 201, body: agHiveService.toMap(agHiveService.create(npub, body))]
        }
    }

    def hiveShow() {
        wrap { String npub -> agHiveService.toMap(agHiveService.get(params.long('id'), npub)) }
    }

    def hiveSetMaster() {
        wrapBody { String npub, Map body ->
            Long agentId = body.agentId as Long
            if (!agentId) throw new IllegalArgumentException('agentId is required')
            agHiveService.toMap(agHiveService.setHiveMaster(params.long('id'), npub, agentId))
        }
    }

    def hiveAssign() {
        wrapBody { String npub, Map body ->
            Long agentId = body.agentId as Long
            if (!agentId) throw new IllegalArgumentException('agentId is required')
            agAgentService.toMap(agHiveService.assignAgent(params.long('id'), npub, agentId))
        }
    }

    def hiveMembers() {
        wrap { String npub ->
            [npubOwner: npub, items: agHiveService.listMembers(npub, params.long('id')).collect { agAgentService.toMap(it) }]
        }
    }

    def hiveActivate() {
        wrapBody { String npub, Map body ->
            agHiveService.toMap(agHiveService.activate(params.long('id'), npub))
        }
    }

    def hiveClose() {
        wrapBody { String npub, Map body ->
            agHiveService.toMap(agHiveService.close(params.long('id'), npub))
        }
    }

    // ----- HITL Approvals -----
    def approvalList() {
        wrap { String npub ->
            Map page = ListPaging.pageParams(params, ListPaging.DEFAULT_MAX, ListPaging.HARD_MAX)
            Map listOpts = [sort: params.sort, order: params.order]
            Map result = agApprovalService.listPage(npub, params.decision as String, page.max as int, page.offset as int, listOpts)
            ListPaging.envelope(
                    (result.items as List).collect { agApprovalService.toMap(it) },
                    result.total as int,
                    page.max as int,
                    page.offset as int,
                    [npubOwner: npub, sort: result.sort ?: 'id', order: result.order ?: 'desc']
            )
        }
    }

    def approvalOpen() {
        wrap { String npub ->
            [npubOwner: npub, items: agApprovalService.listOpen(npub).collect { agApprovalService.toMap(it) }]
        }
    }

    def approvalCreate() {
        wrapBody { String npub, Map body ->
            [status: 201, body: agApprovalService.toMap(agApprovalService.submit(npub, body))]
        }
    }

    def approvalShow() {
        wrap { String npub -> agApprovalService.toMap(agApprovalService.get(params.long('id'), npub)) }
    }

    def approvalApprove() {
        wrapBody { String npub, Map body ->
            agApprovalService.toMap(agApprovalService.approve(params.long('id'), npub, body))
        }
    }

    def approvalReject() {
        wrapBody { String npub, Map body ->
            agApprovalService.toMap(agApprovalService.reject(params.long('id'), npub, body))
        }
    }

    def approvalCancel() {
        wrapBody { String npub, Map body ->
            agApprovalService.toMap(agApprovalService.cancel(params.long('id'), npub))
        }
    }

    // ----- Memory -----
    def memoryList() {
        wrap { String npub ->
            boolean archived = params.includeArchived == 'true'
            Map page = ListPaging.pageParams(params, ListPaging.DEFAULT_MAX, ListPaging.HARD_MAX)
            Map listOpts = [sort: params.sort, order: params.order]
            Map result = agMemoryService.listPage(npub, params.kind as String, archived, page.max as int, page.offset as int, listOpts)
            ListPaging.envelope(
                    (result.items as List).collect { agMemoryService.toMap(it) },
                    result.total as int,
                    page.max as int,
                    page.offset as int,
                    [npubOwner: npub, sort: result.sort ?: 'id', order: result.order ?: 'desc']
            )
        }
    }

    def memoryCreate() {
        wrapBody { String npub, Map body ->
            [status: 201, body: agMemoryService.toMap(agMemoryService.record(npub, body))]
        }
    }

    def memoryShow() {
        wrap { String npub -> agMemoryService.toMap(agMemoryService.get(params.long('id'), npub)) }
    }

    def memoryArchive() {
        wrapBody { String npub, Map body ->
            agMemoryService.toMap(agMemoryService.archive(params.long('id'), npub))
        }
    }

    def memoryByAgent() {
        wrap { String npub ->
            [npubOwner: npub, items: agMemoryService.listByAgent(npub, params.long('id')).collect { agMemoryService.toMap(it) }]
        }
    }

    // ----- Links -----
    def linkList() {
        wrap { String npub ->
            Map page = ListPaging.pageParams(params, ListPaging.DEFAULT_MAX, ListPaging.HARD_MAX)
            Map listOpts = [sort: params.sort, order: params.order]
            Map result = agLinkService.listPage(npub, page.max as int, page.offset as int, listOpts)
            ListPaging.envelope(
                    (result.items as List).collect { agLinkService.toMap(it) },
                    result.total as int,
                    page.max as int,
                    page.offset as int,
                    [npubOwner: npub, sort: result.sort ?: 'id', order: result.order ?: 'desc']
            )
        }
    }

    def linkCreate() {
        wrapBody { String npub, Map body ->
            [status: 201, body: agLinkService.toMap(agLinkService.link(npub, body))]
        }
    }

    def linkUnlink() {
        wrapBody { String npub, Map body ->
            agLinkService.toMap(agLinkService.unlink(params.long('id'), npub))
        }
    }

    private void wrap(Closure c) {
        try {
            render(c.call(resolveNpub(params)) as JSON)
        } catch (IllegalArgumentException | IllegalStateException e) {
            render(status: 400, text: ([code: 'BAD_REQUEST', error: e.message] as JSON))
        } catch (Exception e) {
            log.error('Agents API error', e)
            render(status: 500, text: ([code: 'AGENTS_ERROR', error: e.message] as JSON))
        }
    }

    private void wrapBody(Closure c) {
        try {
            Map body = (request.JSON as Map) ?: [:]
            String npub = resolveNpub(body)
            def result = c.call(npub, body)
            if (result instanceof Map && result.status && result.body != null) {
                render(status: result.status as int, text: (result.body as JSON))
            } else {
                render(result as JSON)
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            render(status: 400, text: ([code: 'BAD_REQUEST', error: e.message] as JSON))
        } catch (Exception e) {
            log.error('Agents API error', e)
            render(status: 500, text: ([code: 'AGENTS_ERROR', error: e.message] as JSON))
        }
    }

    private String resolveNpub(Object source) {
        tenantNpubService.resolve(session, source)
    }

    private String currentActor() {
        def user = springSecurityService?.currentUser
        user?.username ?: 'admin'
    }

    private String publicApiBase() {
        String host = request?.serverName ?: '127.0.0.1'
        int port = 6060
        try {
            def configured = grailsApplication?.config?.getProperty('server.port', Integer, 6060)
            if (configured) port = configured as int
        } catch (ignored) {
        }
        "http://${host}:${port}"
    }
}
