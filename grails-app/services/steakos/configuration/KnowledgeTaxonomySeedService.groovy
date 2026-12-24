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

package steakos.configuration

import grails.gorm.transactions.Transactional
import groovy.util.logging.Slf4j
import org.springframework.transaction.annotation.Propagation
import steakos.capability.TaxonomyTerm

/**
 * Writes the wizard menu tree into knowledge taxonomy terms.
 * One term per menu item that the chosen metal and desks show.
 */
@Slf4j
class KnowledgeTaxonomySeedService {

    /** Own transaction so a seed failure does not roll back the rest of setup apply. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    int seed(String npubOwner, List nodes) {
        String npub = npubOwner?.trim()
        if (!npub || !nodes) return 0
        if (TaxonomyTerm.countByNpubOwner(npub) > 0) {
            log.info('Knowledge taxonomy already present for {}', npub)
            return 0
        }
        int made = write(npub, nodes, null)
        log.info('Seeded {} knowledge taxonomy terms for {}', made, npub)
        made
    }

    private int write(String npub, List nodes, Long parentId) {
        int n = 0
        (nodes ?: []).each { Object raw ->
            if (!(raw instanceof Map)) return
            Map node = raw as Map
            String name = node.name?.toString()?.trim()
            if (!name) return
            if (name.length() > 255) name = name.substring(0, 255)
            String record = node.systemOfRecord?.toString()?.trim()
            if (record && record.length() > 255) record = record.substring(0, 255)
            TaxonomyTerm row = new TaxonomyTerm(
                    npubOwner: npub,
                    name: name,
                    parentId: parentId,
                    systemOfRecord: record,
                    status: 'ACTIVE',
            )
            row.save(failOnError: true, flush: true)
            n++
            Object children = node.children
            List childList = children instanceof List ? (List) children : null
            n += write(npub, childList, row.id as Long)
        }
        n
    }
}
