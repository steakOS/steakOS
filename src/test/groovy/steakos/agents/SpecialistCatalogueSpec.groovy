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

package steakos.agents

import spock.lang.Specification

class SpecialistCatalogueSpec extends Specification {

    def "catalogue json has at least 100 specialists and unique codes"() {
        when:
        Map body = new SpecialistCatalogueService().catalogue()
        List<Map> rows = body.specialists as List<Map>
        List<String> codes = rows.collect { it.code?.toString() }

        then:
        body.catalogueOnly == true
        body.total >= 100
        body.total == rows.size()
        codes.every { it }
        codes.size() == (codes as Set).size()
        rows.every { it.description?.toString()?.trim() }
        rows.every { it.taskContext?.toString()?.trim() }
        rows.every { it.soul?.toString()?.trim() }
        rows.findAll { it.family == 'generalists' }*.code as Set == [
                'generalists-general-manager',
                'generalists-assistant',
                'generalists-lead-analyst',
                'generalists-principal',
                'generalists-special-agent',
                'generalists-head-of-department',
        ] as Set
    }

    def "draft field copy keeps the template text and stays a draft"() {
        given:
        Map row = new SpecialistCatalogueService().find('sales-quote-clerk')

        when:
        Map fields = AgAgentService.draftFields(row)

        then:
        row.code == 'sales-quote-clerk'
        fields.agentKey == row.code
        fields.name == row.name
        fields.description == row.description
        fields.taskContext == row.taskContext
        fields.soul == row.soul
        fields.runtimeKind == 'HERMES'
        fields.agentStatus == 'DRAFT'
        fields.hiveId == null
        new SpecialistCatalogueService().find('not-a-specialist') == null
    }
}
