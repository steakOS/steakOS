// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.configuration

import groovy.transform.CompileStatic

/**
 * Honest Gold coverage for dev testing (DW-03).
 * The denominator is the steakOS map below, not the APQC PDF line counts.
 * This is not a 99% claim.
 */
@CompileStatic
class GoldCoverageService {

    Map report() {
        List<Map> map = steakOsMap()
        int implemented = map.count { it.implemented == true } as int
        int total = map.size()
        [
                version     : '0.3.5',
                denominator : 'steakOS process map',
                implemented : implemented,
                total       : total,
                percent     : total ? ((implemented * 100) / total) : 0,
                claim99     : false,
                note        : 'Development testing. Not the 99% Gold claim. WeChat is a later gate.',
                items       : map
        ]
    }

    private static List<Map> steakOsMap() {
        [
                item('BOM-PBOM', 'Produced BOM, up to 12 levels', true),
                item('BOM-IBOM', 'Installed BOM, up to 12 levels', true),
                item('BOM-SBOM', 'Serviced BOM, up to 12 levels', true),
                item('PRO-PATH', 'Sales plan → opportunity → quote is the Pro path. Finance stays Advanced.', true),
                item('COVERAGE', 'This report, gaps visible', true),
                item('AGENTS-100', 'Named catalogue of 100 specialists on the Agents desk. They are not running.', true),
                item('CHANNEL-WA', 'WhatsApp adapter, opt-in, secret encrypted', true),
                item('CHANNEL-WC', 'WeChat adapter', false),
                item('MULTI-ENTITY', 'Second ledger and intercompany entries', false),
                item('UNBOUND-8', 'Eight masters have screens on the existing desks', true),
                item('PROCESS-MAP', 'Process browser shows implemented and planned, with links', true)
        ]
    }

    private static Map item(String id, String label, boolean implemented) {
        [id: id, label: label, implemented: implemented, planned: !implemented]
    }
}
