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
                version     : '0.3.0',
                denominator : 'steakOS process map',
                implemented : implemented,
                total       : total,
                percent     : total ? ((implemented * 100) / total) : 0,
                claim99     : false,
                note        : 'Development testing. Not the 99% Gold claim. WhatsApp, WeChat, and the 100-agent list are later gates.',
                items       : map
        ]
    }

    private static List<Map> steakOsMap() {
        [
                item('BOM-PBOM', 'Produced BOM, up to 12 levels', true),
                item('BOM-IBOM', 'Installed BOM, up to 12 levels', true),
                item('BOM-SBOM', 'Serviced BOM, up to 12 levels', true),
                item('PRO-PATH', 'Advanced sales and finance desks stand in for one Pro path. No new Pro screen in 0.3.0.', true),
                item('COVERAGE', 'This report, gaps visible', true),
                item('AGENTS-100', 'Named list of 100 specialists', false),
                item('CHANNEL-WA', 'WhatsApp adapter', false),
                item('CHANNEL-WC', 'WeChat adapter', false),
                item('MULTI-ENTITY', 'Second ledger and intercompany entries', false),
                item('UNBOUND-8', 'Screens for the eight bound masters', false)
        ]
    }

    private static Map item(String id, String label, boolean implemented) {
        [id: id, label: label, implemented: implemented, planned: !implemented]
    }
}
