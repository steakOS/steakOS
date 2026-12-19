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

import spock.lang.Specification

class TemplateTiersDeskSpec extends Specification {

    def 'null request turns every optional desk on and keeps the spine'() {
        when:
        List<String> desks = TemplateTiers.sanitizeEnabledDesks('BRONZE', null)

        then:
        desks.containsAll(['core', 'sales', 'finance', 'delivery', 'strategy', 'production', 'quality'])
        !desks.contains('grrc')
        !desks.contains('analytics')
    }

    def 'a cleared desk stays off and the spine cannot be removed'() {
        when:
        List<String> desks = TemplateTiers.sanitizeEnabledDesks('SILVER',
                ['sales', 'buyers', 'capability'])

        then:
        desks.containsAll(['core', 'sales', 'finance', 'delivery', 'aftersales', 'human', 'buyers', 'capability'])
        !desks.contains('production')
        !desks.contains('quality')
        !desks.contains('strategy')
        !desks.contains('digital')
    }

    def 'families follow the desks that are on'() {
        expect:
        TemplateTiers.familiesFromDesks(['core', 'sales', 'finance', 'delivery', 'buyers', 'quality'])
                .containsAll(['core', 'sales', 'finance', 'delivery', 'scm', 'capability'])
        !TemplateTiers.familiesFromDesks(['core', 'sales']).contains('scm')
    }

    def 'legacy scm opens buyers and production'() {
        when:
        List<String> desks = TemplateTiers.desksFromFamilies('SILVER', ['core', 'sales', 'scm', 'capability'])

        then:
        desks.containsAll(['buyers', 'production', 'capability', 'quality', 'analytics'])
        desks.contains('aftersales')
    }

    def 'bronze to silver adds the silver desks and keeps a cleared desk off'() {
        given:
        List current = TemplateTiers.sanitizeEnabledDesks('BRONZE',
                ['core', 'sales', 'finance', 'delivery', 'buyers'])

        when:
        List<String> next = TemplateTiers.desksForTierChange('BRONZE', 'SILVER', current)

        then:
        !next.contains('production')
        next.containsAll(['grrc', 'stakeholder', 'analytics', 'aftersales', 'human', 'buyers'])
    }

    def 'gold keeps go-to-market and cpq and does not add a second customer desk'() {
        expect:
        TemplateTiers.spineDesks('GOLD').containsAll(['sales', 'gtm', 'cpq'])
        !TemplateTiers.spineDesks('GOLD').contains('customers')
        !TemplateTiers.sanitizeEnabledDesks('GOLD', ['sales', 'customers', 'gtm']).contains('customers')
        TemplateTiers.sanitizeEnabledDesks('GOLD', ['sales', 'customers', 'gtm']).contains('gtm')
    }

    def 'shop floor api is production and quality is not the rest of capability'() {
        expect:
        TemplateTiers.deskForApiPath('/api/scm/production-orders/4') == 'production'
        TemplateTiers.deskForApiPath('/api/scm/vendors') == 'buyers'
        TemplateTiers.deskForApiPath('/api/capability/quality-items') == 'quality'
        TemplateTiers.deskForApiPath('/api/capability/projects') == 'capability'
        TemplateTiers.deskForApiPath('/api/kpi/catalogue') == 'analytics'
        TemplateTiers.deskForApiPath('/api/kpi/ar-aging') == null
        TemplateTiers.apiCollectionGet('/api/scm/vendors')
        !TemplateTiers.apiCollectionGet('/api/scm/vendors/9')
    }
}
