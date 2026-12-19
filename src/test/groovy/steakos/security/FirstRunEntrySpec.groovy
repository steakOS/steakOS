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

class FirstRunEntrySpec extends Specification {

    def 'incomplete setup sends the homepage to the packaged tour'() {
        expect:
        FirstRunEntry.redirectPath('GET', '/', false, true) == '/tour/'
        FirstRunEntry.redirectPath('GET', '/index', false, true) == '/tour/'
        FirstRunEntry.redirectPath('GET', '/index.gsp', false, true) == '/tour/'
        FirstRunEntry.redirectPath('get', '/index/', false, true) == '/tour/'
    }

    def 'incomplete setup sends the homepage to setup when the tour is not packaged'() {
        expect:
        FirstRunEntry.redirectPath('GET', '/', false, false) == '/setup'
        FirstRunEntry.redirectPath('GET', '/index', false, false) == '/setup'
    }

    def 'a finished setup leaves the homepage to the authentication rule'() {
        expect:
        FirstRunEntry.redirectPath('GET', '/', true, true) == null
        FirstRunEntry.redirectPath('GET', '/index', true, false) == null
    }

    def 'a query string on the homepage still goes to the tour'() {
        expect:
        FirstRunEntry.redirectPath('GET', '/?next=/admin', false, true) == '/tour/'
        FirstRunEntry.redirectPath('GET', '/index?x=1', false, true) == '/tour/'
    }

    def 'other paths and methods are not redirected'() {
        expect:
        FirstRunEntry.redirectPath('POST', '/', false, true) == null
        FirstRunEntry.redirectPath('GET', '/login/auth', false, true) == null
        FirstRunEntry.redirectPath('GET', '/api/health', false, true) == null
    }

    def 'static homepage rules still require authentication'() {
        given:
        String rules = new File('grails-app/conf/application.groovy').getText('UTF-8')

        expect:
        rules.contains("[pattern: '/',               access: ['IS_AUTHENTICATED_REMEMBERED']]")
        rules.contains("[pattern: '/index',          access: ['IS_AUTHENTICATED_REMEMBERED']]")
    }
}
