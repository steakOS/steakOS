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

import groovy.json.JsonSlurper

/**
 * GS-04 named specialist catalogue. Reads classpath JSON only.
 * Does not create agents, hives, or runtimes.
 */
class SpecialistCatalogueService {

    static transactional = false

    static final String RESOURCE = 'steakos/agents/specialist-catalogue.json'

    Map catalogue() {
        List<Map> rows = load().collect { Map row -> normalize(row) }
        [
                total         : rows.size(),
                catalogueOnly : true,
                specialists   : rows,
        ]
    }

    /** One template by code, or null when the code is not in the catalogue. */
    Map find(String code) {
        String key = code?.toString()?.trim()
        if (!key) return null
        catalogue().specialists.find { it.code == key } as Map
    }

    private static Map normalize(Map row) {
        [
                code       : row.code?.toString(),
                name       : row.name?.toString(),
                family     : row.family?.toString(),
                description: row.description?.toString(),
                taskContext: row.taskContext?.toString(),
                soul       : row.soul?.toString(),
        ]
    }

    List<Map> load() {
        InputStream stream = SpecialistCatalogueService.classLoader.getResourceAsStream(RESOURCE)
        if (!stream) {
            throw new IllegalStateException("${RESOURCE} not found on classpath")
        }
        try {
            def parsed = new JsonSlurper().parse(stream)
            if (parsed instanceof List) {
                return parsed.collect { it as Map }
            }
            List nested = (parsed as Map)?.specialists as List
            if (!nested) return []
            return nested.collect { it as Map }
        } finally {
            stream.close()
        }
    }
}
