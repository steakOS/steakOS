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

class GoldCoverageServiceSpec extends Specification {

    private Map item(Map report, String id) {
        (report.items as List<Map>).find { it.id == id }
    }

    def "eight masters have screens on the existing desks and claim99 stays false"() {
        when:
        Map report = new GoldCoverageService().report()

        then:
        report.claim99 == false
        item(report, 'PRO-PATH').implemented == true
        item(report, 'PRO-PATH').planned == false
        item(report, 'PRO-PATH').label == 'Sales plan → opportunity → quote is the Pro path. Finance stays Advanced.'
        item(report, 'UNBOUND-8').implemented == true
        item(report, 'UNBOUND-8').label == 'Eight masters have screens on the existing desks'
        item(report, 'UNBOUND-8').planned == false
        item(report, 'AGENTS-100').implemented == true
        item(report, 'AGENTS-100').label == 'Named catalogue of 100 specialists on the Agents desk. They are not running.'
        item(report, 'AGENTS-100').planned == false
        item(report, 'CHANNEL-WA').implemented == true
        item(report, 'CHANNEL-WA').planned == false
        item(report, 'CHANNEL-WA').label == 'WhatsApp adapter, opt-in, secret encrypted'
        item(report, 'CHANNEL-WC').implemented == false
        item(report, 'MULTI-ENTITY').implemented == false
        item(report, 'PROCESS-MAP').implemented == true
        item(report, 'PROCESS-MAP').label == 'Process browser shows implemented and planned, with links'
        item(report, 'PROCESS-MAP').planned == false
        report.claim99 == false
    }
}
