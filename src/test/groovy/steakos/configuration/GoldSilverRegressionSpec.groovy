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
import steakos.messaging.MessagingKeys

/**
 * GS-09: a Gold company still has the Silver paths. No database.
 * Does not require a new desk or WhatsApp.
 */
class GoldSilverRegressionSpec extends Specification {

    def "GS-09 every Silver spine desk is still in the Gold spine"() {
        given:
        List<String> silverSpine = ['core', 'sales', 'finance', 'delivery', 'aftersales', 'human']

        expect:
        TemplateTiers.spineDesks(TemplateTiers.SILVER).containsAll(silverSpine)
        TemplateTiers.spineDesks(TemplateTiers.GOLD).containsAll(silverSpine)
    }

    def "GS-09 every Silver family code is still allowed for Gold"() {
        given:
        List<String> silverFamilies = [
                'core', 'sales', 'scm', 'finance', 'delivery', 'aftersales', 'capability', 'agents',
                'human', 'digital', 'strategy', 'development', 'asset', 'grrc', 'stakeholder'
        ]
        List<String> silverDesks = [
                'core', 'sales', 'finance', 'delivery', 'aftersales', 'human',
                'buyers', 'production', 'quality', 'capability', 'agents', 'digital',
                'strategy', 'development', 'asset', 'grrc', 'stakeholder', 'analytics'
        ]

        expect:
        TemplateTiers.defaultFamilies(TemplateTiers.SILVER).containsAll(silverFamilies)
        TemplateTiers.defaultFamilies(TemplateTiers.GOLD).containsAll(silverFamilies)
        TemplateTiers.sanitizeEnabledFamilies(TemplateTiers.GOLD, silverFamilies).containsAll(silverFamilies)
        TemplateTiers.defaultDesks(TemplateTiers.SILVER).containsAll(silverDesks)
        TemplateTiers.sanitizeEnabledDesks(TemplateTiers.GOLD, silverDesks).containsAll(silverDesks)
        TemplateTiers.optionalDesks(TemplateTiers.GOLD).containsAll(TemplateTiers.optionalDesks(TemplateTiers.SILVER))
    }

    def "GS-09 Gold finance stays ADVANCED, Gold sales is PRO, Silver sales and finance stay ADVANCED"() {
        when:
        Map gold = TemplateTiers.defaultPluginDepth(TemplateTiers.GOLD)
        Map silver = TemplateTiers.defaultPluginDepth(TemplateTiers.SILVER)
        Map goldFromBasics = TemplateTiers.sanitizePluginDepth(TemplateTiers.GOLD, [
                sales: 'BASICS', finance: 'BASICS'
        ])
        Map goldFromAdvanced = TemplateTiers.sanitizePluginDepth(TemplateTiers.GOLD, [
                sales: 'ADVANCED', finance: 'ADVANCED'
        ])
        Map silverFromBasics = TemplateTiers.sanitizePluginDepth(TemplateTiers.SILVER, [
                sales: 'BASICS', finance: 'BASICS'
        ])

        then:
        gold.finance == TemplateTiers.DEPTH_ADVANCED
        gold.sales == TemplateTiers.DEPTH_PRO
        silver.sales == TemplateTiers.DEPTH_ADVANCED
        silver.finance == TemplateTiers.DEPTH_ADVANCED
        goldFromBasics.finance == TemplateTiers.DEPTH_ADVANCED
        goldFromBasics.sales == TemplateTiers.DEPTH_PRO
        goldFromAdvanced.finance == TemplateTiers.DEPTH_ADVANCED
        goldFromAdvanced.sales == TemplateTiers.DEPTH_PRO
        silverFromBasics.sales == TemplateTiers.DEPTH_ADVANCED
        silverFromBasics.finance == TemplateTiers.DEPTH_ADVANCED
    }

    def "GS-09 email and telegram settings are unchanged and WhatsApp stays a separate key"() {
        expect:
        MessagingKeys.EMAIL_ENABLED == 'messaging.emailEnabled'
        MessagingKeys.TELEGRAM_ENABLED == 'messaging.telegramEnabled'
        MessagingKeys.WHATSAPP_ENABLED
        MessagingKeys.WHATSAPP_ENABLED != MessagingKeys.EMAIL_ENABLED
        MessagingKeys.WHATSAPP_ENABLED != MessagingKeys.TELEGRAM_ENABLED
    }
}
