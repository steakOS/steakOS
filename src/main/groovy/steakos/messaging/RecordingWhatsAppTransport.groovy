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

package steakos.messaging

/**
 * In-memory WhatsApp Cloud API stub — records sendText calls without network I/O.
 * The access token is not stored.
 */
class RecordingWhatsAppTransport implements WhatsAppTransport {

    final List<Map> sent = Collections.synchronizedList([])

    @Override
    Map sendText(String apiBase, String accessToken, String phoneNumberId, String to, String text) {
        Map rec = [
                apiBase      : apiBase,
                phoneNumberId: phoneNumberId,
                to           : to,
                text         : text,
                // token redacted
                hasToken     : !!accessToken
        ]
        sent << rec
        String mid = "wamid.${sent.size()}"
        return [messaging_product: 'whatsapp', messages: [[id: mid]]]
    }

    void clear() {
        sent.clear()
    }
}
