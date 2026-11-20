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

import groovy.util.logging.Slf4j
import steakos.FieldEncryptionService
import steakos.configuration.CompanyConfigService

/**
 * WhatsApp MessagingAdapter — Cloud API when enabled+configured; no-op when disabled.
 * Inject {@link RecordingWhatsAppTransport} in unit tests; production uses {@link HttpWhatsAppTransport}.
 * The access token is never logged and is not included in {@link #health}.
 */
@Slf4j
class WhatsAppCloudSender implements MessagingAdapter {

    CompanyConfigService companyConfigService
    FieldEncryptionService fieldEncryptionService

    /** Override for tests / stub mode. Null → {@link HttpWhatsAppTransport}. */
    WhatsAppTransport whatsAppTransport

    @Override
    String getChannel() { MessagingKeys.CHANNEL_WHATSAPP }

    @Override
    boolean isEnabled(String npubOwner) {
        companyConfigService.getBoolean(requireNpub(npubOwner), MessagingKeys.WHATSAPP_ENABLED, false)
    }

    @Override
    boolean isConfigured(String npubOwner) {
        String npub = requireNpub(npubOwner)
        String token = companyConfigService.getString(npub, MessagingKeys.WHATSAPP_ACCESS_TOKEN, null)?.trim()
        String phoneNumberId = companyConfigService.getString(npub, MessagingKeys.WHATSAPP_PHONE_NUMBER_ID, null)?.trim()
        return !!(token && phoneNumberId)
    }

    @Override
    MessagingSendResult send(String npubOwner, String templateId, Map payload) {
        String npub = requireNpub(npubOwner)
        if (!isEnabled(npub)) {
            return MessagingSendResult.skipped(channel, 'disabled')
        }
        if (!isConfigured(npub)) {
            return MessagingSendResult.skipped(channel, 'not_configured')
        }
        String phoneNumberId = companyConfigService.getString(npub, MessagingKeys.WHATSAPP_PHONE_NUMBER_ID, null)?.trim()
        String to = recipient(payload)
        if (!to) {
            return MessagingSendResult.failed(channel, 'missing_to')
        }
        String text = (payload?.text ?: payload?.body ?: '').toString()
        if (!text) {
            String subject = payload?.subject?.toString()
            text = subject ? subject.trim() : (templateId ?: 'steakOS notification')
        }
        String token
        try {
            token = decryptSecret(npub, MessagingKeys.WHATSAPP_ACCESS_TOKEN)
        } catch (Exception ignored) {
            log.warn('whatsapp secret could not be decrypted')
            return MessagingSendResult.failed(channel, 'secret_decrypt_failed', [templateId: templateId])
        }
        if (!token) {
            return MessagingSendResult.skipped(channel, 'not_configured')
        }
        String apiBase = companyConfigService.getString(npub, MessagingKeys.WHATSAPP_API_BASE, MessagingKeys.DEFAULT_WHATSAPP_API_BASE)
                ?: MessagingKeys.DEFAULT_WHATSAPP_API_BASE
        try {
            Map resp = resolveTransport().sendText(apiBase, token, phoneNumberId, to, text)
            String mid = messageId(resp)
            return MessagingSendResult.sent(channel, mid, [templateId: templateId, to: to])
        } catch (Exception e) {
            String reason = safeReason(e?.message, token)
            log.warn("whatsapp send failed npub=${npub} template=${templateId}: ${reason}")
            return MessagingSendResult.failed(channel, reason, [templateId: templateId])
        }
    }

    @Override
    Map health(String npubOwner) {
        String npub = requireNpub(npubOwner)
        boolean enabled = isEnabled(npub)
        boolean configured = isConfigured(npub)
        [
                channel   : channel,
                enabled   : enabled,
                configured: configured,
                ready     : enabled && configured
        ]
    }

    private WhatsAppTransport resolveTransport() {
        whatsAppTransport ?: new HttpWhatsAppTransport()
    }

    private static String recipient(Map payload) {
        (payload?.whatsappTo ?: payload?.phone)?.toString()?.trim() ?: null
    }

    private static String messageId(Map resp) {
        Object messages = resp?.messages
        if (!(messages instanceof List) || messages.isEmpty()) return null
        Object first = messages[0]
        if (first instanceof Map) return first.id?.toString()
        return null
    }

    /** Failure text returned to callers and logs. Never the access token. */
    private static String safeReason(String message, String token) {
        String reason = message?.trim() ?: 'send_failed'
        if (token && reason.contains(token)) return 'send_failed'
        return reason
    }

    private String decryptSecret(String npub, String key) {
        String raw = companyConfigService.getString(npub, key, null)
        if (!raw) return null
        if (!fieldEncryptionService) {
            throw new IllegalStateException('Field encryption is not available')
        }
        try {
            return fieldEncryptionService.decrypt(raw)
        } catch (steakos.security.FieldDecryptionException ignored) {
            log.warn('whatsapp secret could not be decrypted')
            throw new steakos.security.FieldDecryptionException('whatsapp secret could not be decrypted')
        } catch (Exception ignored) {
            if (System.getenv('STEAKOS_ENCRYPTION_ALLOW_LEGACY_PLAINTEXT') in ['true', '1'] &&
                    !steakos.security.CiphertextHints.looksLikeCiphertext(raw)) {
                return raw
            }
            log.warn('whatsapp secret could not be decrypted')
            throw new steakos.security.FieldDecryptionException('whatsapp secret could not be decrypted')
        }
    }

    private static String requireNpub(String npubOwner) {
        String npub = npubOwner?.toString()?.trim()
        if (!npub) throw new IllegalArgumentException('npubOwner is required')
        return npub
    }
}
