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

package steakos.production

import spock.lang.Specification
import steakos.catalogue.CatalogueItem
import steakos.events.DomainEvent
import steakos.events.DomainEventBusService
import steakos.events.DomainEventNames
import steakos.supplychain.ScmBomService

/**
 * GS-15 BOM chain. No database.
 */
class GoldBomChainSpec extends Specification {

    def "a root is level 1 PBOM and its child is level 2 in the same stage"() {
        given:
        BillOfMaterials root = new BillOfMaterials(name: 'root', bomStage: 'produced', structureLevel: 1)
        GoldBomRules.apply(root)
        BillOfMaterials child = new BillOfMaterials(name: 'child', bomStage: 'PBOM', parentBom: root)

        when:
        GoldBomRules.apply(child)

        then:
        root.bomStage == 'PBOM'
        root.structureLevel == 1
        child.bomStage == 'PBOM'
        child.structureLevel == 2
        child.parentBom.is(root)
    }

    def "IBOM and SBOM are valid stages"() {
        expect:
        GoldBomRules.STAGES == ['PBOM', 'IBOM', 'SBOM']
        ['IBOM', 'SBOM'].every { String stage ->
            BillOfMaterials root = new BillOfMaterials(name: 'root', bomStage: stage, structureLevel: 1)
            GoldBomRules.apply(root)
            BillOfMaterials child = new BillOfMaterials(name: 'child', bomStage: stage, parentBom: root)
            GoldBomRules.apply(child)
            root.bomStage == stage && root.structureLevel == 1 &&
                    child.bomStage == stage && child.structureLevel == 2
        }
    }

    def "a child with a different stage is rejected"() {
        given:
        BillOfMaterials root = new BillOfMaterials(name: 'root', bomStage: 'PBOM', structureLevel: 1)
        GoldBomRules.apply(root)
        BillOfMaterials child = new BillOfMaterials(name: 'other', bomStage: 'SBOM', parentBom: root)

        when:
        GoldBomRules.apply(child)

        then:
        thrown(IllegalArgumentException)
    }

    def "level 13 is rejected"() {
        given:
        BillOfMaterials cursor = new BillOfMaterials(name: 'L1', bomStage: 'IBOM', structureLevel: 1)
        GoldBomRules.apply(cursor)
        (2..12).each { int n ->
            BillOfMaterials next = new BillOfMaterials(name: "L${n}", bomStage: 'IBOM', parentBom: cursor)
            GoldBomRules.apply(next)
            cursor = next
        }
        BillOfMaterials tooDeep = new BillOfMaterials(name: 'L13', bomStage: 'IBOM', parentBom: cursor)

        expect:
        cursor.structureLevel == 12

        when:
        GoldBomRules.apply(tooDeep)

        then:
        thrown(IllegalArgumentException)

        when:
        GoldBomRules.normalizeLevel(13)

        then:
        thrown(IllegalArgumentException)
    }

    def "a staged bill publishes stage and level"() {
        given:
        DomainEventBusService bus = new DomainEventBusService()
        List<DomainEvent> seen = []
        bus.subscribe(DomainEventNames.PRODUCTION_BOM_STAGED) { DomainEvent e ->
            seen << e
        }
        CatalogueItem product = new CatalogueItem(name: 'Widget', npubOwner: 'npub-gs15')
        product.id = 7L
        BillOfMaterials root = new BillOfMaterials(
                name: 'root', bomStage: 'PBOM', npubOwner: 'npub-gs15', catalogueItem: product)
        root.id = 10L
        GoldBomRules.apply(root)
        BillOfMaterials child = new BillOfMaterials(
                name: 'child', bomStage: 'PBOM', npubOwner: 'npub-gs15',
                catalogueItem: product, parentBom: root)
        child.id = 11L
        GoldBomRules.apply(child)
        ScmBomService service = new ScmBomService(domainEventBusService: bus)

        when:
        service.publishStaged(child)

        then:
        seen.size() == 1
        seen[0].name == 'production.bom.staged'
        seen[0].npubOwner == 'npub-gs15'
        seen[0].payload.bomId == 11L
        seen[0].payload.productId == 7L
        seen[0].payload.bomStage == 'PBOM'
        seen[0].payload.structureLevel == 2
        seen[0].payload.parentBomId == 10L

        cleanup:
        bus.clearSubscribers()
    }

    def "an absent bus does not throw the staged bill away"() {
        given:
        BillOfMaterials root = new BillOfMaterials(name: 'root', bomStage: 'PBOM', structureLevel: 1)
        GoldBomRules.apply(root)
        ScmBomService service = new ScmBomService()

        when:
        service.publishStaged(root)

        then:
        noExceptionThrown()
        root.bomStage == 'PBOM'
        root.structureLevel == 1
    }
}
