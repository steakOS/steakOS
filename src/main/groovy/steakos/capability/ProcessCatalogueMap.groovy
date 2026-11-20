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

/**
 * Pure catalogue map (GS-02). No GORM.
 * Implemented = at least one step whose stub is not true; otherwise planned.
 * HUMAN / AGENTIC / OTHER are not part of the catalogue score (yours, if placed).
 * A loose pair that is already a depends link is not drawn again.
 * Missing codes are skipped.
 */
class ProcessCatalogueMap {

    private static final Set<String> COMPANY_KINDS = ['HUMAN', 'AGENTIC', 'OTHER'] as Set

    static Map build(Map catalog, Map mapDef) {
        Map<String, Map> byCode = [:]
        catalogueProcesses(catalog).each { Map p ->
            String code = codeOf(p)
            if (code && !byCode.containsKey(code)) {
                byCode[code] = p
            }
        }

        List<Map> groupsOut = []
        Set<String> placed = new LinkedHashSet<>()
        List groupDefs = (mapDef?.groups instanceof List) ? (mapDef.groups as List) : []
        groupDefs.each { Object graw ->
            if (!(graw instanceof Map)) return
            Map g = graw as Map
            String name = g.name?.toString()?.trim()
            if (!name) return
            List<Map> members = []
            stringList(g.codes ?: g.processCodes).each { String code ->
                Map p = byCode[code]
                if (!p || placed.contains(code)) return
                members << processNode(p, name)
                placed << code
            }
            if (members) {
                groupsOut << [name: name, processes: members]
            }
        }

        List<Map> other = []
        byCode.each { String code, Map p ->
            if (placed.contains(code) || companyKind(p)) return
            other << processNode(p, 'Other')
            placed << code
        }
        if (other) {
            Map existing = groupsOut.find { it.name == 'Other' }
            if (existing) {
                (existing.processes as List).addAll(other)
            } else {
                groupsOut << [name: 'Other', processes: other]
            }
        }

        Set<String> seen = new LinkedHashSet<>()
        List<Map> links = []
        placed.each { String to ->
            Map p = byCode[to]
            if (!p) return
            dependsOf(p).each { String from ->
                if (!from || from == to || !placed.contains(from)) return
                addLink(links, seen, from, to, 'depends')
            }
        }
        List related = (mapDef?.related instanceof List) ? (mapDef.related as List) : []
        related.each { Object rraw ->
            if (!(rraw instanceof Map)) return
            Map r = rraw as Map
            String from = r.from?.toString()?.trim()
            String to = r.to?.toString()?.trim()
            if (!from || !to || from == to) return
            if (!placed.contains(from) || !placed.contains(to)) return
            // Same ordered pair already recorded as depends is not also related.
            addLink(links, seen, from, to, 'related')
        }

        int implemented = 0
        int total = 0
        groupsOut.each { Map g ->
            (g.processes as List<Map>).each { Map n ->
                String coverage = n.coverage as String
                if (coverage == 'yours') return
                total++
                if (coverage == 'implemented') implemented++
            }
        }

        [
                implemented: implemented,
                total      : total,
                claim99    : false,
                note       : "${implemented} of ${total} catalogue processes are implemented. The rest are planned. This is not a 99% claim.".toString(),
                groups     : groupsOut,
                links      : links,
        ]
    }

    private static void addLink(List<Map> links, Set<String> seen, String from, String to, String kind) {
        String key = "${from}\u0000${to}"
        if (!seen.add(key)) return
        links << [from: from, to: to, kind: kind]
    }

    private static Map processNode(Map p, String owner) {
        String coverage
        if (companyKind(p)) {
            coverage = 'yours'
        } else if (hasNonStubStep(p)) {
            coverage = 'implemented'
        } else {
            coverage = 'planned'
        }
        [
                code    : codeOf(p),
                name    : (p.name?.toString()?.trim()) ?: codeOf(p),
                coverage: coverage,
                owner   : owner,
        ]
    }

    /** True when at least one step is not stub:true. No steps → planned. */
    private static boolean hasNonStubStep(Map p) {
        List steps = (p.steps instanceof List) ? (p.steps as List) : []
        steps.any { Object step -> !stubTrue(step) }
    }

    private static boolean stubTrue(Object step) {
        if (!(step instanceof Map)) return false
        Object stub = (step as Map).stub
        if (stub == null) return false
        if (stub instanceof Boolean) return (Boolean) stub
        stub.toString().equalsIgnoreCase('true')
    }

    private static boolean companyKind(Map p) {
        String kind = p?.processKind?.toString()?.trim()?.toUpperCase()
        kind && COMPANY_KINDS.contains(kind)
    }

    private static List<Map> catalogueProcesses(Map catalog) {
        if (!catalog) return []
        Object raw = catalog.processes
        if (!(raw instanceof List)) return []
        (raw as List).findAll { it instanceof Map } as List<Map>
    }

    private static String codeOf(Map p) {
        String code = (p?.processCode ?: p?.code)?.toString()?.trim()
        code ?: null
    }

    private static List<String> dependsOf(Map p) {
        Object raw = p?.dependsOnProcessCodes
        if (raw == null) raw = p?.dependsOnCodes
        stringList(raw)
    }

    private static List<String> stringList(Object raw) {
        if (raw == null) return []
        if (raw instanceof CharSequence) {
            return raw.toString().split(',').collect { it?.trim() }.findAll { it } as List<String>
        }
        if (raw instanceof Collection) {
            return (raw as Collection).collect { it?.toString()?.trim() }.findAll { it } as List<String>
        }
        []
    }
}
