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

package steakos.helper

import spock.lang.Specification

class SupportedLocaleCodesSpec extends Specification {

    def "unique countries derived from locales"() {
        when:
        def countries = SupportedLocaleCodes.uniqueCountries()

        then:
        countries*.code as Set == [
                'DE', 'CH', 'AT', 'US', 'GB', 'CA', 'AU', 'NZ', 'IE', 'NG', 'SG',
                'ES', 'MX', 'AR', 'CO', 'CL', 'SV', 'BR', 'PT', 'IN', 'VN', 'JP',
        ] as Set
        countries.find { it.code == 'DE' }.name == 'Germany'
        countries.find { it.code == 'ES' }.name == 'Spain'
        countries.find { it.code == 'CH' }.name == 'Switzerland'
        countries.find { it.code == 'IN' }.name == 'India'
        countries.find { it.code == 'BR' }.name == 'Brazil'
        countries.find { it.code == 'JP' }.name == 'Japan'
    }

    def "unique currencies collapse shared EUR"() {
        when:
        def currencies = SupportedLocaleCodes.uniqueCurrencies()

        then:
        currencies*.code as Set == [
                'EUR', 'CHF', 'USD', 'SGD', 'GBP', 'CAD', 'AUD', 'NZD', 'NGN',
                'MXN', 'ARS', 'COP', 'CLP', 'BRL', 'INR', 'VND', 'JPY',
        ] as Set
        currencies.find { it.code == 'EUR' }.name == 'Euro'
        currencies.find { it.code == 'BRL' }.name == 'Brazilian Real'
        currencies.find { it.code == 'INR' }.name == 'Indian Rupee'
        currencies.find { it.code == 'VND' }.name == 'Vietnamese Dong'
        currencies.find { it.code == 'JPY' }.name == 'Japanese Yen'
        currencies.find { it.code == 'GBP' }.name == 'Pound Sterling'
        // DE + AT + ES + IE + PT share EUR → only one entry
        currencies.count { it.code == 'EUR' } == 1
    }
}
