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

package steakos.strategy

import spock.lang.Specification

/**
 * GS-10 find-or-create rule. No database.
 */
class StrategySamplePlanSpec extends Specification {

    def "names, kinds, and statuses are the Basics sample"() {
        when:
        List<Map> rows = StrategySamplePlan.blueprints()

        then:
        rows.collect { it.name } == [
                'Sample: competitor',
                'Sample: strategic factor',
                'Sample: business strategy',
                'Sample: strategic project',
        ]
        rows.find { it.key == 'factor' }.itemKind == 'FACTOR'
        rows.find { it.key == 'strategy' }.itemKind == 'STRATEGY'
        rows.find { it.key == 'factor' }.domain == 'StrategyItem'
        rows.find { it.key == 'strategy' }.domain == 'StrategyItem'
        rows.find { it.key == 'competitor' }.domain == 'Competitor'
        rows.find { it.key == 'project' }.domain == 'Project'
        rows.find { it.key == 'competitor' }.status == 'WATCH'
        rows.find { it.key == 'factor' }.status == 'DRAFT'
        rows.find { it.key == 'strategy' }.status == 'DRAFT'
        rows.find { it.key == 'project' }.status == 'DRAFT'
        rows.every { it.status != 'ACTIVE' }
        StrategySamplePlan.statusFor(StrategySamplePlan.COMPETITOR_STATUSES) == 'WATCH'
        StrategySamplePlan.statusFor(StrategySamplePlan.ITEM_STATUSES) == 'DRAFT'
        StrategySamplePlan.statusFor(StrategySamplePlan.PROJECT_STATUSES) == 'DRAFT'
    }

    def "strategy item descriptions name the other records"() {
        when:
        List<Map> rows = StrategySamplePlan.blueprints()
        Map factor = rows.find { it.key == 'factor' }
        Map strategy = rows.find { it.key == 'strategy' }
        Map competitor = rows.find { it.key == 'competitor' }
        Map project = rows.find { it.key == 'project' }

        then:
        factor.description.contains('Sample: competitor')
        factor.description.contains('Sample: business strategy')
        factor.description.contains('Sample: strategic project')
        strategy.description.contains('Sample: competitor')
        strategy.description.contains('Sample: strategic factor')
        strategy.description.contains('Sample: strategic project')
        competitor.description.contains('Sample: strategic factor')
        competitor.description.contains('Sample: business strategy')
        project.description.contains('Sample: competitor')
        project.description.contains('Sample: business strategy')
    }

    def "second ensure returns the same four rows and creates nothing"() {
        given:
        List<Map> store = []
        int creates = 0
        long seq = 0
        Closure finder = { String npub, Map spec ->
            store.find { it.npubOwner == npub && it.name == spec.name && it.domain == spec.domain }
        }
        Closure creator = { String npub, Map spec ->
            creates++
            Map row = [
                    id         : ++seq,
                    npubOwner  : npub,
                    name       : spec.name,
                    domain     : spec.domain,
                    itemKind   : spec.itemKind,
                    status     : spec.status,
                    description: spec.description,
            ]
            store << row
            row
        }

        when:
        Map first = StrategySamplePlan.ensure('npub-a', finder, creator)
        int createsAfterFirst = creates
        Map second = StrategySamplePlan.ensure('npub-a', finder, creator)

        then:
        createsAfterFirst == 4
        creates == 4
        store.size() == 4
        first.alreadyStarted == false
        second.alreadyStarted == true
        second.competitor.id == first.competitor.id
        second.factor.id == first.factor.id
        second.strategy.id == first.strategy.id
        second.project.id == first.project.id
        second.competitor.name == 'Sample: competitor'
        second.factor.name == 'Sample: strategic factor'
        second.factor.itemKind == 'FACTOR'
        second.strategy.name == 'Sample: business strategy'
        second.strategy.itemKind == 'STRATEGY'
        second.project.name == 'Sample: strategic project'
        second.project.status == 'DRAFT'
        second.competitor.status == 'WATCH'
    }

    def "a missing row is created and rows already stored are kept"() {
        given:
        List<Map> store = [[
                id       : 9L,
                npubOwner: 'npub-a',
                name     : 'Sample: competitor',
                domain   : 'Competitor',
                status   : 'WATCH',
        ]]
        Closure finder = { String npub, Map spec ->
            store.find { it.npubOwner == npub && it.name == spec.name && it.domain == spec.domain }
        }
        Closure creator = { String npub, Map spec ->
            Map row = [id: 100L + store.size(), npubOwner: npub, name: spec.name, domain: spec.domain, itemKind: spec.itemKind, status: spec.status]
            store << row
            row
        }

        when:
        Map result = StrategySamplePlan.ensure('npub-a', finder, creator)

        then:
        store.size() == 4
        result.alreadyStarted == false
        result.competitor.id == 9L
        result.factor.itemKind == 'FACTOR'
        result.strategy.itemKind == 'STRATEGY'
        result.project.name == 'Sample: strategic project'
    }

    def "another company does not reuse the first company's rows"() {
        given:
        List<Map> store = []
        long seq = 0
        Closure finder = { String npub, Map spec ->
            store.find { it.npubOwner == npub && it.name == spec.name && it.domain == spec.domain }
        }
        Closure creator = { String npub, Map spec ->
            Map row = [id: ++seq, npubOwner: npub, name: spec.name, domain: spec.domain]
            store << row
            row
        }

        when:
        Map first = StrategySamplePlan.ensure('npub-a', finder, creator)
        Map other = StrategySamplePlan.ensure('npub-b', finder, creator)

        then:
        store.size() == 8
        other.alreadyStarted == false
        other.competitor.id != first.competitor.id
        other.competitor.name == first.competitor.name
    }

    def "blank npub is rejected"() {
        when:
        StrategySamplePlan.ensure('  ', { n, spec -> null }, { n, spec -> [:] })

        then:
        thrown(IllegalArgumentException)
    }
}
