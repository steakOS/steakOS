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

package steakos.security

import spock.lang.Specification
import steakos.messaging.MessagingKeys

/**
 * GS-11 — read the signed checklist and the channel-secret key constants.
 * No database and no Spring context.
 */
class GoldSecurityChecklistSpec extends Specification {

    private static final File CHECKLIST = new File(
            '/home/matt/Dev/grails/steakOS-dev/docs/metals/gold/GOLD-SECURITY-CHECKLIST.md')

    def "MessagingKeys names the telegram and whatsapp secret settings"() {
        expect:
        MessagingKeys.TELEGRAM_BOT_TOKEN == 'messaging.telegram.botToken'
        MessagingKeys.WHATSAPP_ACCESS_TOKEN == 'messaging.whatsapp.accessToken'
        MessagingKeys.simpleName == 'MessagingKeys'
    }

    def "checklist file exists and carries the GS-11 headings"() {
        given:
        String text = CHECKLIST.getText('UTF-8')

        expect:
        CHECKLIST.isFile()
        text.contains('## RBAC')
        text.contains('## Segregation')
        text.contains('## Agent policy')
        text.contains('## Channel secrets')
        text.contains('## Audit')
        text.contains('## Self-host')
        text.contains('claim99 stays false')
    }
}
