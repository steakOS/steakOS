// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.production

import groovy.transform.CompileStatic

/** Gold BOM vocabulary (DW-06). Produced, installed, serviced. At most 12 levels. */
@CompileStatic
class GoldBomRules {

    static final List<String> STAGES = ['PBOM', 'IBOM', 'SBOM'].asImmutable()
    static final int MAX_LEVEL = 12

    static String normalizeStage(Object raw) {
        String t = (raw?.toString() ?: 'PBOM').trim().toUpperCase()
        if (t in ['P', 'PRODUCED', 'MANUFACTURED', 'PBOM']) return 'PBOM'
        if (t in ['I', 'INSTALLED', 'IBOM']) return 'IBOM'
        if (t in ['S', 'SERVICED', 'SBOM']) return 'SBOM'
        throw new IllegalArgumentException('bomStage must be PBOM, IBOM, or SBOM')
    }

    static int normalizeLevel(Object raw) {
        int n = 1
        if (raw != null && raw.toString().trim()) {
            n = new BigDecimal(raw.toString().trim()).intValue()
        }
        if (n < 1 || n > MAX_LEVEL) {
            throw new IllegalArgumentException('BOM level must be from 1 to 12')
        }
        n
    }

    /**
     * A root is level 1. A parent sets the next level, up to 12.
     * The parent chain must stay in one stage and must not loop.
     */
    static void apply(BillOfMaterials bom) {
        if (bom == null) {
            return
        }
        bom.bomStage = normalizeStage(bom.bomStage)
        BillOfMaterials parent = bom.parentBom
        if (parent == null) {
            if (bom.structureLevel != null && bom.structureLevel.intValue() != 1) {
                throw new IllegalArgumentException('A root BOM is level 1. Add a parent to go deeper, up to 12.')
            }
            bom.structureLevel = 1
            return
        }
        if (bom.npubOwner && parent.npubOwner && bom.npubOwner != parent.npubOwner) {
            throw new IllegalArgumentException('A child BOM must belong to the same company as its parent')
        }
        if (parent.bomStage != bom.bomStage) {
            throw new IllegalArgumentException('A child BOM must use the same stage as its parent')
        }
        if (parent.id != null && bom.id != null && parent.id == bom.id) {
            throw new IllegalArgumentException('A BOM cannot be its own parent')
        }
        Set<Long> seen = new LinkedHashSet<>()
        if (bom.id != null) {
            seen.add(bom.id as Long)
        }
        int depth = 1
        BillOfMaterials cursor = parent
        while (cursor != null) {
            depth++
            if (depth > MAX_LEVEL) {
                throw new IllegalArgumentException('BOM level must be from 1 to 12')
            }
            if (cursor.id != null) {
                Long cid = cursor.id as Long
                if (!seen.add(cid)) {
                    throw new IllegalArgumentException('A BOM parent chain cannot loop')
                }
            }
            cursor = cursor.parentBom
        }
        bom.structureLevel = depth
    }
}
