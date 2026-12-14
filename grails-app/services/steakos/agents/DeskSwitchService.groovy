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

import grails.gorm.transactions.Transactional

/** Company desk switches. A missing row is off. Nothing is seeded on. */
@Transactional
class DeskSwitchService {

    /**
     * True only when a matching row exists and is enabled.
     * A blank family or code matches a row stored with null.
     */
    @Transactional(readOnly = true)
    boolean enabled(String npub, String desk, String family, String code) {
        DeskSwitch row = find(npub, desk, family, code)
        row?.enabled == Boolean.TRUE
    }

    /** Create or update the switch for this company, desk, family, and code. */
    Map setEnabled(String npub, String desk, String family, String code, boolean on) {
        String owner = requireBounded(npub, 'npubOwner', 200)
        String deskKey = requireBounded(desk, 'desk', 40)
        String familyKey = optionalBounded(family, 'family', 80)
        String codeKey = optionalBounded(code, 'code', 40)
        DeskSwitch row = find(owner, deskKey, familyKey, codeKey)
        if (!row) {
            row = new DeskSwitch(
                    npubOwner: owner,
                    desk: deskKey,
                    family: familyKey,
                    code: codeKey,
                    enabled: on
            )
        } else {
            row.enabled = on
        }
        row.save(failOnError: true, flush: true)
        toMap(row)
    }

    /** Switches owned by the company, as maps. */
    @Transactional(readOnly = true)
    List<Map> list(String npub) {
        String owner = requireBounded(npub, 'npubOwner', 200)
        List<DeskSwitch> rows = DeskSwitch.createCriteria().list {
            eq('npubOwner', owner)
            order('desk', 'asc')
            order('family', 'asc')
            order('code', 'asc')
        } as List<DeskSwitch>
        rows.collect { DeskSwitch row -> toMap(row) }
    }

    private DeskSwitch find(String npub, String desk, String family, String code) {
        String owner = npub?.trim()
        String deskKey = desk?.trim()
        if (!owner || !deskKey) return null
        String familyKey = blankToNull(family)
        String codeKey = blankToNull(code)
        List<DeskSwitch> rows = DeskSwitch.createCriteria().list(max: 1) {
            eq('npubOwner', owner)
            eq('desk', deskKey)
            if (familyKey) {
                eq('family', familyKey)
            } else {
                isNull('family')
            }
            if (codeKey) {
                eq('code', codeKey)
            } else {
                isNull('code')
            }
        } as List<DeskSwitch>
        rows ? rows[0] : null
    }

    private static Map toMap(DeskSwitch row) {
        [
                id       : row.id,
                npubOwner: row.npubOwner,
                desk     : row.desk,
                family   : row.family,
                code     : row.code,
                enabled  : row.enabled == Boolean.TRUE,
        ]
    }

    private static String requireBounded(String value, String label, int max) {
        String trimmed = value?.trim()
        if (!trimmed) throw new IllegalArgumentException("${label} is required")
        if (trimmed.length() > max) throw new IllegalArgumentException("${label} exceeds ${max}")
        trimmed
    }

    private static String optionalBounded(String value, String label, int max) {
        String trimmed = blankToNull(value)
        if (trimmed && trimmed.length() > max) throw new IllegalArgumentException("${label} exceeds ${max}")
        trimmed
    }

    /** Blank family/code are stored and matched as null. */
    private static String blankToNull(String value) {
        String trimmed = value?.trim()
        trimmed ? trimmed : null
    }
}
