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

package steakos.nostr

import spock.lang.Specification

class RelaySelfInstallSpec extends Specification {

    def 'production stays closed unless the operator sets the env var'() {
        expect:
        !NostrRelayOpsService.allowSelfInstall(null, false, true)
        !NostrRelayOpsService.allowSelfInstall(null, true, true)
        !NostrRelayOpsService.allowSelfInstall('', false, true)
        !NostrRelayOpsService.allowSelfInstall('false', false, true)
        !NostrRelayOpsService.allowSelfInstall('yes', false, true)
        NostrRelayOpsService.allowSelfInstall('true', false, true)
        NostrRelayOpsService.allowSelfInstall('1', false, true)
    }

    def 'development follows the config flag and still honors an explicit env var'() {
        expect:
        NostrRelayOpsService.allowSelfInstall(null, true, false)
        !NostrRelayOpsService.allowSelfInstall(null, false, false)
        NostrRelayOpsService.allowSelfInstall(null, null, false)
        !NostrRelayOpsService.allowSelfInstall('false', true, false)
        NostrRelayOpsService.allowSelfInstall('true', false, false)
    }
}
