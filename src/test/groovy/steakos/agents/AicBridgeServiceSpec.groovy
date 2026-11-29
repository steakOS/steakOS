// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.agents

import spock.lang.Specification

class AicBridgeServiceSpec extends Specification {

    def "coordinator key is aic only"() {
        expect:
        AicBridgeService.coordinatorKey('aic')
        AicBridgeService.coordinatorKey(' AIC ')
        !AicBridgeService.coordinatorKey('quote-clerk')
        !AicBridgeService.coordinatorKey(null)
    }

    def "open tasks exclude done and cancelled"() {
        expect:
        AicBridgeService.openTask('OPEN')
        AicBridgeService.openTask('AI:new')
        !AicBridgeService.openTask('DONE')
        !AicBridgeService.openTask('cancelled')
        !AicBridgeService.openTask(null)
    }

    def "split keeps the AIC out and marks busy from open assignments"() {
        given:
        List<Map> agents = [
                [id: 1L, agentKey: 'aic', name: 'Coordinator', agentStatus: 'ACTIVE'],
                [id: 2L, agentKey: 'sales-quote-clerk', name: 'Quote clerk', agentStatus: 'ACTIVE'],
                [id: 3L, agentKey: 'sales-account-manager', name: 'Account manager', agentStatus: 'ACTIVE'],
                [id: 4L, agentKey: 'draft-one', name: 'Draft', agentStatus: 'DRAFT'],
        ]

        when:
        Map split = AicBridgeService.splitRoster(agents, [2L] as Set)

        then:
        split.busy*.agentKey == ['sales-quote-clerk']
        split.idle*.agentKey == ['sales-account-manager']
    }

    def "a write is a task and a question is not"() {
        expect:
        AicBridgeService.mutating('Delete the old quote')
        AicBridgeService.mutating('Please add a customer named Ana')
        !AicBridgeService.mutating('How many open invoices are there?')
        !AicBridgeService.mutating('What is the status of the Rivera quote?')
    }

    def "the next idle agent is the one whose work matches the request"() {
        given:
        List<Map> idle = [
                [id: 2L, agentKey: 'sales-quote-clerk', name: 'Quote clerk', taskContext: 'Drafts quote lines'],
                [id: 3L, agentKey: 'finance-bookkeeper', name: 'Bookkeeper', taskContext: 'Looks after the ledger'],
        ]

        expect:
        AicBridgeService.choose(idle, 'Send a quote to Rivera').agentKey == 'sales-quote-clerk'
        AicBridgeService.choose(idle, 'How many open invoices?', true) == null
        AicBridgeService.choose([], 'How many open invoices?') == null
        AicBridgeService.taskCountKind('how many tasks not in status done exist right now?') == 'open'
        AicBridgeService.taskCountKind('how many tasks are done?') == 'done'
        AicBridgeService.taskCountKind('Send a quote to Rivera') == null
        AicBridgeService.tableCountQuestion('how many tables exist in the steakOS database?')
        AicBridgeService.choose([
                [id: 8L, agentKey: 'coder', name: 'Coder', taskContext: 'Grok Build / steakOS lab coding agent'],
        ], 'how many tables exist in the steakOS database?', true) == null
        AicBridgeService.choose([
                [id: 9L, agentKey: 'compliance-audit', name: 'Compliance & Audit', taskContext: 'Rule checking and audit signals'],
        ], 'how many tasks not in status done exist right now?', true) == null
    }

    def "triage follows the language of the message"() {
        expect:
        AicBridgeService.mutating('Bitte die Rechnung löschen')
        AicBridgeService.needsConfirm('Bitte die Rechnung löschen')
        AicBridgeService.mutating('Agregar un cliente')
        !AicBridgeService.needsConfirm('Agregar un cliente')
        AicBridgeService.mutating('請求書を削除して')
        AicBridgeService.needsConfirm('請求書を削除して')
        !AicBridgeService.mutating('¿Cuántas facturas hay?')
        AicBridgeService.affirms('ja')
        AicBridgeService.affirms('sí')
        AicBridgeService.declines('nein')
        AicBridgeService.declines('không')
        !AicBridgeService.affirms('yes please delete the invoice now')
    }

    def "opening greeting is ready or offers retry"() {
        expect:
        AicBridgeService.greeting(true, true, true) == 'Hello. Connections are open. I am ready to start working.'
        AicBridgeService.greeting(true, true, false) == 'Hello. Hermes gateway is not connected. Type /retry to try again.'
        AicBridgeService.greeting(false, false, false).contains('/retry')
        AicBridgeService.retryCommand(' /Retry ')
        !AicBridgeService.retryCommand('retry')
    }
}
