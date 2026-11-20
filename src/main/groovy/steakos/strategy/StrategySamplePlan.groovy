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

import groovy.transform.CompileStatic

/**
 * GS-10 Basics sample keys and find-or-create rule. No GORM.
 * Stable names are the link. Competitor and Project have no foreign key to StrategyItem.
 */
@CompileStatic
class StrategySamplePlan {

    static final String NAME_COMPETITOR = 'Sample: competitor'
    static final String NAME_FACTOR = 'Sample: strategic factor'
    static final String NAME_STRATEGY = 'Sample: business strategy'
    static final String NAME_PROJECT = 'Sample: strategic project'

    static final String KIND_FACTOR = 'FACTOR'
    static final String KIND_STRATEGY = 'STRATEGY'

    /** Competitor inList is ACTIVE | WATCH | INACTIVE — no DRAFT. */
    static final List<String> COMPETITOR_STATUSES = ['ACTIVE', 'WATCH', 'INACTIVE'].asImmutable()
    static final List<String> ITEM_STATUSES = ['DRAFT', 'ACTIVE', 'ARCHIVED'].asImmutable()
    static final List<String> PROJECT_STATUSES = ['DRAFT', 'ACTIVE', 'DONE', 'CANCELLED'].asImmutable()

    /**
     * DRAFT when the domain allows it. Otherwise WATCH, never ACTIVE.
     */
    static String statusFor(List<String> allowed) {
        if (allowed != null && allowed.contains('DRAFT')) {
            return 'DRAFT'
        }
        if (allowed != null && allowed.contains('WATCH')) {
            return 'WATCH'
        }
        throw new IllegalArgumentException('domain has no DRAFT or WATCH status')
    }

    static List<Map> blueprints() {
        String competitorStatus = statusFor(COMPETITOR_STATUSES)
        String itemStatus = statusFor(ITEM_STATUSES)
        String projectStatus = statusFor(PROJECT_STATUSES)
        [
                row('competitor', NAME_COMPETITOR, 'Competitor', null, competitorStatus,
                        "Links ${NAME_FACTOR}, ${NAME_STRATEGY}, and ${NAME_PROJECT}."),
                row('factor', NAME_FACTOR, 'StrategyItem', KIND_FACTOR, itemStatus,
                        "Links ${NAME_COMPETITOR}, ${NAME_STRATEGY}, and ${NAME_PROJECT}."),
                row('strategy', NAME_STRATEGY, 'StrategyItem', KIND_STRATEGY, itemStatus,
                        "Links ${NAME_COMPETITOR}, ${NAME_FACTOR}, and ${NAME_PROJECT}."),
                row('project', NAME_PROJECT, 'Project', null, projectStatus,
                        "Links ${NAME_COMPETITOR}, ${NAME_FACTOR}, and ${NAME_STRATEGY}."),
        ]
    }

    /**
     * Find each blueprint by name for this npub, or create the missing ones.
     * A second call with the same finder returns the same four and creates nothing.
     * finder(npub, spec) returns the existing row or null.
     * creator(npub, spec) inserts one row and returns it.
     */
    static Map ensure(String npub, Closure finder, Closure creator) {
        if (!npub?.trim()) {
            throw new IllegalArgumentException('npubOwner is required')
        }
        String owner = npub.trim()
        boolean created = false
        Map<String, Object> records = new LinkedHashMap<>()
        for (Map spec : blueprints()) {
            String key = spec.get('key') as String
            Object found = finder.call(owner, spec)
            if (found != null) {
                records.put(key, found)
            } else {
                Object made = creator.call(owner, spec)
                if (made == null) {
                    throw new IllegalStateException("sample create returned nothing for ${spec.get('name')}")
                }
                records.put(key, made)
                created = true
            }
        }
        Map out = new LinkedHashMap()
        out.put('alreadyStarted', !created)
        for (Map.Entry<String, Object> entry : records.entrySet()) {
            out.put(entry.key, entry.value)
        }
        return out
    }

    private static Map row(String key, String name, String domain, String itemKind, String status, String description) {
        [
                key        : key,
                name       : name,
                domain     : domain,
                itemKind   : itemKind,
                status     : status,
                description: description,
        ]
    }
}
