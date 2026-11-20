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

import grails.gorm.transactions.Transactional
import steakos.capability.Project

/**
 * GS-10 Basics sample for the signed-in company.
 * Finds or creates one Competitor, two StrategyItems, and one capability Project.
 */
@Transactional
class StrategySampleService {

    Map start(String npubOwner) {
        Map raw = StrategySamplePlan.ensure(npubOwner,
                { String npub, Map spec -> findRow(npub, spec) },
                { String npub, Map spec -> createRow(npub, spec) }
        )
        [
                alreadyStarted: raw.alreadyStarted,
                competitor    : idName(raw.competitor),
                factor        : idName(raw.factor),
                strategy      : idName(raw.strategy),
                project       : idName(raw.project),
        ]
    }

    private Map findRow(String npub, Map spec) {
        String name = spec.name as String
        switch (spec.domain as String) {
            case 'Competitor':
                return idName(firstOf(Competitor.findAllByNpubOwnerAndName(npub, name, [sort: 'id', order: 'asc', max: 1])))
            case 'StrategyItem':
                return idName(firstOf(StrategyItem.findAllByNpubOwnerAndName(npub, name, [sort: 'id', order: 'asc', max: 1])))
            case 'Project':
                return idName(firstOf(Project.findAllByNpubOwnerAndName(npub, name, [sort: 'id', order: 'asc', max: 1])))
            default:
                throw new IllegalArgumentException("unknown sample domain: ${spec.domain}")
        }
    }

    private Map createRow(String npub, Map spec) {
        String name = spec.name as String
        String description = spec.description as String
        String status = spec.status as String
        switch (spec.domain as String) {
            case 'Competitor':
                Competitor competitor = new Competitor(
                        npubOwner  : npub,
                        name       : name,
                        description: description,
                        status     : status
                )
                competitor.save(failOnError: true, flush: true)
                return idName(competitor)
            case 'StrategyItem':
                StrategyItem item = new StrategyItem(
                        npubOwner  : npub,
                        name       : name,
                        description: description,
                        itemKind   : spec.itemKind as String,
                        status     : status
                )
                item.save(failOnError: true, flush: true)
                return idName(item)
            case 'Project':
                Project project = new Project(
                        npubOwner    : npub,
                        name         : name,
                        description  : description,
                        projectStatus: status,
                        status       : status
                )
                project.save(failOnError: true, flush: true)
                return idName(project)
            default:
                throw new IllegalArgumentException("unknown sample domain: ${spec.domain}")
        }
    }

    private static Object firstOf(List rows) {
        rows ? rows[0] : null
    }

    private static Map idName(Object row) {
        if (row == null) return null
        [id: row.id, name: row.name]
    }
}
