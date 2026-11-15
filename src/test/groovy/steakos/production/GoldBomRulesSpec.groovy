// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.production

import spock.lang.Specification

class GoldBomRulesSpec extends Specification {

    def "stages are produced, installed, and serviced"() {
        expect:
        GoldBomRules.normalizeStage('produced') == 'PBOM'
        GoldBomRules.normalizeStage('installed') == 'IBOM'
        GoldBomRules.normalizeStage('serviced') == 'SBOM'
        GoldBomRules.normalizeStage(null) == 'PBOM'
    }

    def "level stays between 1 and 12"() {
        expect:
        GoldBomRules.normalizeLevel(1) == 1
        GoldBomRules.normalizeLevel(12) == 12

        when:
        GoldBomRules.normalizeLevel(13)

        then:
        thrown(IllegalArgumentException)
    }

    def "a root stays at level 1 and a parent sets the next level"() {
        given:
        BillOfMaterials root = new BillOfMaterials(name: 'root', bomStage: 'produced', structureLevel: 1)
        GoldBomRules.apply(root)
        BillOfMaterials child = new BillOfMaterials(name: 'child', bomStage: 'PBOM', structureLevel: 1, parentBom: root)

        when:
        GoldBomRules.apply(child)

        then:
        root.bomStage == 'PBOM'
        root.structureLevel == 1
        child.structureLevel == 2
        child.bomStage == 'PBOM'
    }

    def "level 13 and a mixed stage are rejected"() {
        given:
        BillOfMaterials cursor = new BillOfMaterials(name: 'L1', bomStage: 'IBOM', structureLevel: 1)
        (2..12).each { int n ->
            BillOfMaterials next = new BillOfMaterials(name: "L${n}", bomStage: 'IBOM', parentBom: cursor)
            GoldBomRules.apply(next)
            cursor = next
        }
        BillOfMaterials tooDeep = new BillOfMaterials(name: 'L13', bomStage: 'IBOM', parentBom: cursor)
        BillOfMaterials mixed = new BillOfMaterials(name: 'other', bomStage: 'SBOM', parentBom: cursor)

        when:
        GoldBomRules.apply(tooDeep)

        then:
        thrown(IllegalArgumentException)

        when:
        GoldBomRules.apply(mixed)

        then:
        thrown(IllegalArgumentException)
    }

    def "a root cannot claim a deeper level"() {
        when:
        GoldBomRules.apply(new BillOfMaterials(name: 'fake', bomStage: 'PBOM', structureLevel: 5))

        then:
        thrown(IllegalArgumentException)
    }
}
