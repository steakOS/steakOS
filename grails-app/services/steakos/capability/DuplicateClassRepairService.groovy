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

import grails.gorm.transactions.Transactional
import steakos.sales.GoToMarket
import steakos.sales.SalesChannel

/**
 * Explicit duplicate repair for one company.
 * Not invoked from startup or company metal upgrade.
 */
@Transactional
class DuplicateClassRepairService {

    /**
     * Drop legacy rows that already have a same-name successor for this npub.
     * A second call deletes nothing further.
     */
    Map repair(String npub) {
        String owner = npub?.trim()
        int gtmDeleted = 0
        int gtmKept = 0
        int qsDeleted = 0
        int qsKept = 0
        int kpiDeleted = 0
        int kpiKept = 0
        if (owner) {
            List<GoToMarket> markets = GoToMarket.findAllByNpubOwner(owner).toList()
            for (GoToMarket row : markets) {
                if (SalesChannel.findByNpubOwnerAndName(owner, row.name)) {
                    row.delete(flush: true)
                    gtmDeleted++
                } else {
                    gtmKept++
                }
            }

            List<QualitySystem> systems = QualitySystem.findAllByNpubOwner(owner).toList()
            for (QualitySystem row : systems) {
                if (Quality.findByNpubOwnerAndName(owner, row.name)) {
                    row.delete(flush: true)
                    qsDeleted++
                } else {
                    qsKept++
                }
            }

            List<KpiDefinition> kpis = KpiDefinition.findAllByNpubOwner(owner).toList()
            for (KpiDefinition row : kpis) {
                boolean standardExists = Standard.findByNpubOwnerAndName(owner, row.name) != null
                boolean noReadings = KpiReading.countByKpiId(row.id) == 0
                if (standardExists && noReadings) {
                    row.delete(flush: true)
                    kpiDeleted++
                } else {
                    kpiKept++
                }
            }
        }

        [
            goToMarket   : [deleted: gtmDeleted, kept: gtmKept],
            qualitySystem: [deleted: qsDeleted, kept: qsKept],
            kpi          : [deleted: kpiDeleted, kept: kpiKept],
        ]
    }
}
