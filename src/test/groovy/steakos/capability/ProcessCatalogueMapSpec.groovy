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

package steakos.capability

import spock.lang.Specification

class ProcessCatalogueMapSpec extends Specification {

    private static Map link(Map out, String from, String to) {
        (out.links as List<Map>).find { it.from == from && it.to == to }
    }

    def "depends stays depends, a loose pair is related, overlap is only depends, and the headline matches"() {
        given:
        Map catalog = [
                processes: [
                        [processCode: 'PRE', name: 'Pre', processKind: 'SYSTEM', dependsOnProcessCodes: [], steps: [[stub: false]]],
                        [processCode: 'DEP', name: 'Dep', processKind: 'SYSTEM', dependsOnProcessCodes: ['PRE'], steps: [[stub: true], [stub: false]]],
                        [processCode: 'STUB', name: 'Stub', processKind: 'SYSTEM', dependsOnProcessCodes: ['MISSING'], steps: [[stub: true], [stub: 'true']]],
                        [processCode: 'OPEN', name: 'Open', processKind: 'SYSTEM', dependsOnProcessCodes: [], steps: [[name: 'no stub flag']]],
                ]
        ]
        Map mapDef = [
                groups : [[name: 'Family', codes: ['PRE', 'DEP', 'STUB', 'OPEN', 'MISSING']]],
                related: [
                        [from: 'PRE', to: 'DEP'],
                        [from: 'OPEN', to: 'STUB'],
                        [from: 'GHOST', to: 'PRE'],
                ]
        ]

        when:
        Map out = ProcessCatalogueMap.build(catalog, mapDef)
        int scored = (out.groups as List<Map>).sum { Map g ->
            (g.processes as List<Map>).count { it.coverage in ['implemented', 'planned'] }
        } as int
        int implemented = (out.groups as List<Map>).sum { Map g ->
            (g.processes as List<Map>).count { it.coverage == 'implemented' }
        } as int

        then:
        link(out, 'PRE', 'DEP').kind == 'depends'
        (out.links as List).count { it.from == 'PRE' && it.to == 'DEP' } == 1
        link(out, 'OPEN', 'STUB').kind == 'related'
        !(out.links as List).any { it.from == 'GHOST' || it.to == 'MISSING' || it.from == 'MISSING' }
        (out.groups[0].processes as List<Map>).find { it.code == 'STUB' }.coverage == 'planned'
        (out.groups[0].processes as List<Map>).find { it.code == 'DEP' }.coverage == 'implemented'
        (out.groups[0].processes as List<Map>).find { it.code == 'OPEN' }.coverage == 'implemented'
        (out.groups[0].processes as List<Map>).every { it.owner == 'Family' }
        out.implemented == implemented
        out.total == scored
        out.implemented == 3
        out.total == 4
        out.claim99 == false
        out.note == '3 of 4 catalogue processes are implemented. The rest are planned. This is not a 99% claim.'
    }

    def "company processes are yours and ungrouped catalogue processes land in Other"() {
        given:
        Map catalog = [
                processes: [
                        [processCode: 'SYS', name: 'Sys', processKind: 'SYSTEM', steps: [[stub: false]]],
                        [processCode: 'MINE', name: 'Mine', processKind: 'HUMAN', dependsOnProcessCodes: ['SYS'], steps: [[stub: false]]],
                        [processCode: 'LEFT', name: 'Left', processKind: 'SYSTEM', steps: []],
                ]
        ]
        Map mapDef = [
                groups : [[name: 'Family', codes: ['SYS', 'MINE', 'NOPE']]],
                related: [[from: 'SYS', to: 'MINE'], [from: 'NOPE', to: 'SYS']]
        ]

        when:
        Map out = ProcessCatalogueMap.build(catalog, mapDef)

        then:
        out.groups*.name == ['Family', 'Other']
        (out.groups[0].processes as List<Map>)*.code == ['SYS', 'MINE']
        (out.groups[0].processes as List<Map>).find { it.code == 'MINE' }.coverage == 'yours'
        (out.groups[1].processes as List<Map>).find { it.code == 'LEFT' }.coverage == 'planned'
        (out.groups[1].processes as List<Map>).find { it.code == 'LEFT' }.owner == 'Other'
        link(out, 'SYS', 'MINE').kind == 'depends'
        (out.links as List).count { it.from == 'SYS' && it.to == 'MINE' } == 1
        out.implemented == 1
        out.total == 2
        out.claim99 == false
    }

    def "classpath catalogue is one map and claim99 stays false"() {
        when:
        Map out = new CapProcessService().processMap('npub-map')
        List<String> codes = (out.groups as List<Map>).collectMany { (it.processes as List<Map>)*.code as List<String> }
        Set<String> dependsPairs = (out.links as List<Map>)
                .findAll { it.kind == 'depends' }
                .collect { "${it.from}->${it.to}" } as Set

        then:
        out.claim99 == false
        out.implemented == 23
        out.total == 23
        out.note == '23 of 23 catalogue processes are implemented. The rest are planned. This is not a 99% claim.'
        out.groups*.name == [
                'Sales', 'Supply', 'Delivery', 'After-sales', 'Finance', 'People', 'Capability',
                'Development', 'Strategy', 'Governance', 'Stakeholders', 'IT', 'Assets', 'Agents'
        ]
        codes.size() == 23
        codes.unique().size() == 23
        codes.containsAll([
                'SALES_OPPORTUNITY', 'SALES_QUOTE_TO_ORDER', 'SALES_PRICE_LIST',
                'SCM_PO_FULFILL', 'SCM_MAKE_TO_STOCK', 'DEL_SERVICE_ORDER',
                'AS_INQUIRY', 'AS_RMA', 'FIN_LEDGER', 'FIN_INVOICE_SETTLE', 'FIN_PAYABLE',
                'HR_CANDIDATE_HIRE', 'CAP_PROJECT', 'DEV_PROJECT_DELIVER',
                'STR_COMPETITOR_WATCH', 'STR_STRATEGY_ITEM', 'GRC_RISK_TREAT', 'GRC_COMPLIANCE_ITEM',
                'STK_PARTY_ENGAGE', 'DIG_IT_TICKET', 'DIG_IT_CHANGE', 'AST_ASSET_LIFECYCLE', 'AR_HITL_APPROVAL'
        ])
        (out.groups as List<Map>).every { Map g ->
            (g.processes as List<Map>).every { it.owner == g.name && it.coverage == 'implemented' }
        }
        link(out, 'SALES_QUOTE_TO_ORDER', 'FIN_INVOICE_SETTLE').kind == 'depends'
        (out.links as List).count { it.from == 'SALES_QUOTE_TO_ORDER' && it.to == 'FIN_INVOICE_SETTLE' } == 1
        link(out, 'FIN_LEDGER', 'FIN_INVOICE_SETTLE').kind == 'depends'
        link(out, 'FIN_LEDGER', 'SCM_PO_FULFILL').kind == 'depends'
        link(out, 'DIG_IT_TICKET', 'DIG_IT_CHANGE').kind == 'depends'
        link(out, 'SALES_OPPORTUNITY', 'SALES_QUOTE_TO_ORDER').kind == 'related'
        link(out, 'AS_INQUIRY', 'AS_RMA').kind == 'related'
        (out.links as List<Map>).findAll { it.kind == 'related' }.every { !dependsPairs.contains("${it.from}->${it.to}") }
    }
}
