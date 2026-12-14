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
import steakos.core.Task
import steakos.delivery.ServiceOrder
import steakos.procurement.PurchaseOrder
import steakos.sales.CustomerQuote

/** Drafts a quote, case, or reorder when that desk switch is on. Does not post money or change stock. */
@Transactional
class DraftRecordService {

    DeskSwitchService deskSwitchService

    /** Sales switch is the customer-kind family with no code. */
    Map draftQuote(String npub) {
        requireOn(npub, 'sales', 'sales.customer.kind')
        CustomerQuote quote = new CustomerQuote(
                npubOwner: npub,
                name: 'Draft quote',
                quoteStatus: 'DRAFT',
                status: 'DRAFT',
                amountEur: BigDecimal.ZERO,
                currencyCode: 'EUR',
        )
        quote.save(failOnError: true, flush: true)
        Task task = acceptTask(npub, 'Accept draft quote', 'QUOTE', quote.id)
        [quoteId: quote.id, taskId: task.id]
    }

    /** After-sales desk switch is not family-scoped. */
    Map draftCase(String npub) {
        requireOn(npub, 'aftersales', null)
        ServiceOrder order = new ServiceOrder(
                npubOwner: npub,
                name: 'Draft case',
                fulfillStatus: 'DRAFT',
                status: 'DRAFT',
                amountEur: BigDecimal.ZERO,
                currencyCode: 'EUR',
        )
        order.save(failOnError: true, flush: true)
        Task task = acceptTask(npub, 'Accept draft case', 'CASE', order.id)
        [caseId: order.id, taskId: task.id]
    }

    /** Buyers desk switch is not family-scoped. */
    Map draftReorder(String npub) {
        requireOn(npub, 'buyers', null)
        PurchaseOrder po = new PurchaseOrder(
                npubOwner: npub,
                name: 'Draft reorder',
                poStatus: 'DRAFT',
                status: 'DRAFT',
                amountEur: BigDecimal.ZERO,
                currencyCode: 'EUR',
        )
        po.save(failOnError: true, flush: true)
        Task task = acceptTask(npub, 'Accept draft reorder', 'PURCHASE', po.id)
        [purchaseId: po.id, taskId: task.id]
    }

    private void requireOn(String npub, String desk, String family) {
        if (!deskSwitchService.enabled(npub, desk, family, null)) {
            throw new IllegalStateException('switch is off')
        }
    }

    private static Task acceptTask(String npub, String name, String subjectKind, Long subjectId) {
        Task task = new Task(
                npubOwner: npub,
                name: name,
                subjectKind: subjectKind,
                subjectId: subjectId,
                draftAccept: true,
                status: 'OPEN',
        )
        task.save(failOnError: true, flush: true)
        task
    }
}
