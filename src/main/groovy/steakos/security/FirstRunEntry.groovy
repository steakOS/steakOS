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

import steakos.configuration.SetupState

/**
 * Where GET / and /index go before the first setup is finished.
 * A completed setup returns null so the static security rule still requires a login.
 */
final class FirstRunEntry {

    private FirstRunEntry() {}

    static String redirectPath(String method, String requestPath, boolean setupComplete, boolean tourPackaged) {
        if (setupComplete) {
            return null
        }
        if (method == null || !method.equalsIgnoreCase('GET')) {
            return null
        }
        String path = requestPath ?: '/'
        int query = path.indexOf('?')
        if (query >= 0) {
            path = path.substring(0, query)
        }
        if (path.length() > 1 && path.endsWith('/')) {
            path = path.substring(0, path.length() - 1)
        }
        if (!(path == '' || path == '/' || path == '/index' || path == '/index.gsp')) {
            return null
        }
        return tourPackaged ? '/tour/' : '/setup'
    }

    /** Unknown setup state stays closed: the homepage still requires a login. */
    static boolean setupCompleteFromDatabase() {
        try {
            Boolean complete = SetupState.withNewSession {
                SetupState.countBySetupComplete(true) > 0
            }
            return complete == true
        } catch (Exception ignored) {
            return true
        }
    }

    static boolean tourPackaged(ClassLoader loader = null) {
        ClassLoader cl = loader ?: Thread.currentThread().contextClassLoader ?: FirstRunEntry.classLoader
        return cl?.getResource('static/tour/index.html') != null
    }
}
