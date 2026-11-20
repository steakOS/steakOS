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

package steakos.strategy

import grails.converters.JSON
import grails.plugin.springsecurity.annotation.Secured
import groovy.util.logging.Slf4j
import steakos.configuration.TenantNpubService

/**
 * StrategyBasics sample (GS-10). POST /api/strategy/sample for the signed-in company.
 */
@Slf4j
@Secured(['IS_AUTHENTICATED_REMEMBERED'])
class StrategyApiController {

    static allowedMethods = [
            sample: 'POST'
    ]

    StrategySampleService strategySampleService
    TenantNpubService tenantNpubService

    def sample() {
        try {
            String npub = tenantNpubService.resolve(session)
            render(strategySampleService.start(npub) as JSON)
        } catch (IllegalArgumentException e) {
            render(status: 400, text: ([code: 'BAD_REQUEST', error: e.message] as JSON))
        } catch (Exception e) {
            log.error('strategy sample failed', e)
            render(status: 500, text: ([code: 'STRATEGY_SAMPLE_FAILED', error: e.message] as JSON))
        }
    }
}
