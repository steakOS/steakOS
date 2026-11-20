// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.ops

import steakos.configuration.TemplateTiers
import spock.lang.Specification

class OpsHealthServiceSpec extends Specification {

    def "health tier follows the company metal, not a blank install default"() {
        expect:
        OpsHealthService.resolveReportedTier('GOLD', 'BRONZE', '') == TemplateTiers.GOLD
        OpsHealthService.resolveReportedTier(null, 'SILVER', 'BRONZE') == TemplateTiers.SILVER
        OpsHealthService.resolveReportedTier('  gold ', null, 'BRONZE') == TemplateTiers.GOLD
        OpsHealthService.resolveReportedTier(null, null, '') == TemplateTiers.BRONZE
        OpsHealthService.resolveReportedTier('', '', 'silver') == TemplateTiers.SILVER
    }
}
