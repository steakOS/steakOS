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

import groovy.json.JsonOutput
import groovy.json.JsonSlurper

import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

/**
 * WhatsApp Cloud API text send via java.net.http.
 * The access token is sent as a bearer header and is never logged.
 */
class HttpWhatsAppTransport implements WhatsAppTransport {

    int timeoutMs = 15000

    private final HttpClient http
    private final JsonSlurper slurper = new JsonSlurper()

    HttpWhatsAppTransport() {
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(timeoutMs as long))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build()
    }

    @Override
    Map sendText(String apiBase, String accessToken, String phoneNumberId, String to, String text) {
        String base = (apiBase ?: MessagingKeys.DEFAULT_WHATSAPP_API_BASE).replaceAll(/\/+$/, '')
        String url = "${base}/${phoneNumberId}/messages"
        String json = JsonOutput.toJson([
                messaging_product: 'whatsapp',
                recipient_type   : 'individual',
                to               : to,
                type             : 'text',
                text             : [body: text]
        ])
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(timeoutMs as long))
                .header('Content-Type', 'application/json')
                .header('Accept', 'application/json')
                .header('Authorization', "Bearer ${accessToken}")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build()
        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString())
        int code = resp.statusCode()
        Object body
        try {
            body = slurper.parseText(resp.body() ?: '{}')
        } catch (Exception ignored) {
            throw new IOException("WhatsApp non-JSON response HTTP ${code}")
        }
        if (code < 200 || code >= 300) {
            throw new IOException("WhatsApp HTTP ${code}")
        }
        if (!(body instanceof Map)) {
            throw new IOException("WhatsApp API error HTTP ${code}")
        }
        return body as Map
    }
}
