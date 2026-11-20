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

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import org.slf4j.LoggerFactory
import spock.lang.Specification
import steakos.configuration.CompanyConfigService
import steakos.events.DomainEvent
import steakos.events.DomainEventBusService
import steakos.events.DomainEventNames

/**
 * PR-8 — flags default off (no-op); enabled+configured sends via stub transports.
 */
class MessagingOutboundServiceSpec extends Specification {

    Map<String, String> stored = [:]
    CompanyConfigService configs
    RecordingEmailTransport emailTransport
    RecordingTelegramTransport telegramTransport
    RecordingWhatsAppTransport whatsAppTransport
    DomainEventBusService bus
    MessagingOutboundService service
    List<DomainEvent> audited = []

    def setup() {
        stored.clear()
        audited.clear()
        configs = Stub(CompanyConfigService) {
            getString(_, _, _) >> { String npub, String key, String defVal ->
                stored.containsKey("${npub}|${key}".toString()) ? stored.get("${npub}|${key}".toString()) : defVal
            }
            getBoolean(_, _, _) >> { String npub, String key, Boolean defVal ->
                String v = stored.get("${npub}|${key}".toString())
                if (v == null) return defVal
                return v.equalsIgnoreCase('true') || v == '1'
            }
        }
        emailTransport = new RecordingEmailTransport()
        telegramTransport = new RecordingTelegramTransport()
        whatsAppTransport = new RecordingWhatsAppTransport()
        bus = new DomainEventBusService()
        bus.subscribe(DomainEventNames.MESSAGING_OUTBOUND_SENT) { DomainEvent e ->
            audited << e
        }

        def crypto = Stub(steakos.FieldEncryptionService) {
            decrypt(_) >> { args -> args[0] }
            encrypt(_) >> { args -> args[0] }
        }
        EmailSmtpSender email = new EmailSmtpSender(
                companyConfigService: configs,
                emailTransport: emailTransport,
                fieldEncryptionService: crypto
        )
        TelegramBotSender telegram = new TelegramBotSender(
                companyConfigService: configs,
                telegramTransport: telegramTransport,
                fieldEncryptionService: crypto
        )
        WhatsAppCloudSender whatsapp = new WhatsAppCloudSender(
                companyConfigService: configs,
                whatsAppTransport: whatsAppTransport,
                fieldEncryptionService: crypto
        )
        service = new MessagingOutboundService(
                companyConfigService: configs,
                domainEventBusService: bus,
                emailSmtpSender: email,
                telegramBotSender: telegram,
                whatsAppSender: whatsapp
        )
    }

    def cleanup() {
        bus.clearSubscribers()
    }

    def "keys match PR-3 SetupService constants"() {
        expect:
        MessagingKeys.EMAIL_ENABLED == 'messaging.emailEnabled'
        MessagingKeys.TELEGRAM_ENABLED == 'messaging.telegramEnabled'
        MessagingKeys.EMAIL_SMTP_HOST == 'messaging.email.smtpHost'
        MessagingKeys.TELEGRAM_BOT_TOKEN == 'messaging.telegram.botToken'
        MessagingKeys.WHATSAPP_ENABLED == 'messaging.whatsappEnabled'
        MessagingKeys.WHATSAPP_ACCESS_TOKEN == 'messaging.whatsapp.accessToken'
        MessagingKeys.WHATSAPP_PHONE_NUMBER_ID == 'messaging.whatsapp.phoneNumberId'
        MessagingKeys.WHATSAPP_API_BASE == 'messaging.whatsapp.apiBase'
        MessagingKeys.CHANNEL_WHATSAPP == 'whatsapp'
        MessagingKeys.DEFAULT_WHATSAPP_API_BASE == 'https://graph.facebook.com/v27.0'
    }

    def "adapterFor whatsapp returns the whatsapp sender"() {
        expect:
        service.adapterFor('whatsapp').is(service.whatsAppSender)
        service.adapterFor('WhatsApp').is(service.whatsAppSender)
    }

    def "whatsapp flag off does not send"() {
        given:
        String npub = 'company:demo'

        when:
        MessagingSendResult wa = service.send(npub, 'whatsapp', 'finance.invoice.overdue',
                [text: 'Overdue', whatsappTo: '15551212000'])

        then:
        wa.isSkipped()
        wa.reason == 'disabled'
        whatsAppTransport.sent.isEmpty()
        audited.isEmpty()
    }

    def "whatsapp enabled and configured sends via stub and audits"() {
        given:
        String npub = 'company:demo'
        String token = 'EAAG-test-token'
        stored["${npub}|${MessagingKeys.WHATSAPP_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.WHATSAPP_ACCESS_TOKEN}"] = token
        stored["${npub}|${MessagingKeys.WHATSAPP_PHONE_NUMBER_ID}"] = '106540352242922'

        when:
        MessagingSendResult r = service.send(npub, 'whatsapp', 'agent.proposal.submitted',
                [text: 'Approve proposal?', whatsappTo: '15551212000'])

        then:
        r.isSent()
        r.channel == 'whatsapp'
        whatsAppTransport.sent.size() == 1
        whatsAppTransport.sent[0].phoneNumberId == '106540352242922'
        whatsAppTransport.sent[0].to == '15551212000'
        whatsAppTransport.sent[0].text == 'Approve proposal?'
        whatsAppTransport.sent[0].hasToken == true
        whatsAppTransport.sent[0].apiBase == MessagingKeys.DEFAULT_WHATSAPP_API_BASE
        !whatsAppTransport.sent[0].containsKey('accessToken')
        !whatsAppTransport.sent[0].toString().contains(token)
        audited.size() == 1
        audited[0].name == DomainEventNames.MESSAGING_OUTBOUND_SENT
        audited[0].payload.channel == 'whatsapp'
        audited[0].payload.templateId == 'agent.proposal.submitted'
        audited[0].payload.status == 'sent'
        !audited[0].payload.toString().contains(token)
        service.health(npub).whatsapp.configured == true
        service.health(npub).whatsapp.enabled == true
        !service.health(npub).whatsapp.containsKey('accessToken')
        !service.health(npub).whatsapp.toString().contains(token)
    }

    def "whatsapp failed decrypt does not print the secret"() {
        given:
        String npub = 'company:demo'
        String secret = 'EAAG-leaked-whatsapp-secret'
        stored["${npub}|${MessagingKeys.WHATSAPP_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.WHATSAPP_ACCESS_TOKEN}"] = 'cipher-blob-not-printed'
        stored["${npub}|${MessagingKeys.WHATSAPP_PHONE_NUMBER_ID}"] = '106540352242922'
        def crypto = Stub(steakos.FieldEncryptionService) {
            decrypt(_) >> {
                throw new steakos.security.FieldDecryptionException("cannot decrypt ${secret}")
            }
            encrypt(_) >> { args -> args[0] }
        }
        service.whatsAppSender = new WhatsAppCloudSender(
                companyConfigService: configs,
                whatsAppTransport: whatsAppTransport,
                fieldEncryptionService: crypto
        )
        Logger logger = (Logger) LoggerFactory.getLogger(WhatsAppCloudSender)
        logger.setLevel(Level.WARN)
        ListAppender<ILoggingEvent> appender = new ListAppender<>()
        appender.start()
        logger.addAppender(appender)

        when:
        MessagingSendResult r = service.send(npub, 'whatsapp', 'agent.proposal.submitted',
                [text: 'Approve proposal?', whatsappTo: '15551212000'])

        then:
        r.isFailed()
        r.reason == 'secret_decrypt_failed'
        !r.toMap().toString().contains(secret)
        !r.toMap().toString().contains('cipher-blob-not-printed')
        whatsAppTransport.sent.isEmpty()
        audited.isEmpty()
        appender.list.size() >= 1
        appender.list.every { ILoggingEvent ev ->
            !ev.formattedMessage.contains(secret) &&
                    !ev.formattedMessage.contains('cipher-blob-not-printed') &&
                    !(ev.throwableProxy?.message ?: '').contains(secret)
        }

        cleanup:
        logger.detachAppender(appender)
    }

    def "notifyAll includes whatsapp only when enabled and configured"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.EMAIL_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.EMAIL_SMTP_HOST}"] = 'smtp.example.com'
        stored["${npub}|${MessagingKeys.EMAIL_FROM}"] = 'noreply@steakos.local'
        Map payload = [to: 'ops@example.com', text: 'Issued', whatsappTo: '15551212000']

        when:
        List<MessagingSendResult> off = service.notifyAll(npub, 'finance.invoice.issued', payload)

        then:
        off*.channel == ['email']
        whatsAppTransport.sent.isEmpty()

        when:
        stored["${npub}|${MessagingKeys.WHATSAPP_ENABLED}"] = 'true'
        List<MessagingSendResult> bare = service.notifyAll(npub, 'finance.invoice.issued', payload)

        then:
        bare*.channel == ['email']
        whatsAppTransport.sent.isEmpty()

        when:
        stored["${npub}|${MessagingKeys.WHATSAPP_ACCESS_TOKEN}"] = 'EAAG-test-token'
        stored["${npub}|${MessagingKeys.WHATSAPP_PHONE_NUMBER_ID}"] = '106540352242922'
        List<MessagingSendResult> on = service.notifyAll(npub, 'finance.invoice.issued', payload)

        then:
        on*.channel == ['email', 'whatsapp']
        on.every { it.isSent() }
        whatsAppTransport.sent.size() == 1
    }

    def "flags default false — email and telegram no-op"() {
        given:
        String npub = 'company:demo'

        when:
        MessagingSendResult email = service.send(npub, 'email', 'finance.invoice.overdue',
                [to: 'ops@example.com', text: 'Overdue'])
        MessagingSendResult tg = service.send(npub, 'telegram', 'finance.invoice.overdue',
                [text: 'Overdue'])

        then:
        email.isSkipped()
        email.reason == 'disabled'
        tg.isSkipped()
        tg.reason == 'disabled'
        emailTransport.delivered.isEmpty()
        telegramTransport.sent.isEmpty()
        audited.isEmpty()
    }

    def "email enabled but not configured skips"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.EMAIL_ENABLED}"] = 'true'

        when:
        MessagingSendResult r = service.send(npub, 'email', 't1', [to: 'a@b.c', text: 'hi'])

        then:
        r.isSkipped()
        r.reason == 'not_configured'
        emailTransport.delivered.isEmpty()
    }

    def "email enabled and configured sends via stub and audits"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.EMAIL_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.EMAIL_SMTP_HOST}"] = 'smtp.example.com'
        stored["${npub}|${MessagingKeys.EMAIL_FROM}"] = 'noreply@steakos.local'

        when:
        MessagingSendResult r = service.send(npub, 'email', 'finance.invoice.overdue',
                [to: 'ops@example.com', subject: 'Overdue', text: 'Invoice 9'])

        then:
        r.isSent()
        r.channel == 'email'
        emailTransport.delivered.size() == 1
        emailTransport.delivered[0].to == 'ops@example.com'
        emailTransport.delivered[0].subject == 'Overdue'
        emailTransport.delivered[0].host == 'smtp.example.com'
        !emailTransport.delivered[0].containsKey('password')
        audited.size() == 1
        audited[0].name == DomainEventNames.MESSAGING_OUTBOUND_SENT
        audited[0].payload.channel == 'email'
    }

    def "telegram enabled and configured sends via stub and audits"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.TELEGRAM_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.TELEGRAM_BOT_TOKEN}"] = '123:ABC'
        stored["${npub}|${MessagingKeys.TELEGRAM_CHAT_ID}"] = '-1001'

        when:
        MessagingSendResult r = service.send(npub, 'telegram', 'agent.proposal.submitted',
                [text: 'Approve proposal?'])

        then:
        r.isSent()
        r.channel == 'telegram'
        telegramTransport.sent.size() == 1
        telegramTransport.sent[0].chatId == '-1001'
        telegramTransport.sent[0].text == 'Approve proposal?'
        telegramTransport.sent[0].hasToken == true
        audited.size() == 1
        audited[0].payload.channel == 'telegram'
    }

    def "notifyAll with both channels on delivers to both"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.EMAIL_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.EMAIL_SMTP_HOST}"] = 'smtp.example.com'
        stored["${npub}|${MessagingKeys.EMAIL_FROM}"] = 'noreply@steakos.local'
        stored["${npub}|${MessagingKeys.TELEGRAM_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.TELEGRAM_BOT_TOKEN}"] = '123:ABC'
        stored["${npub}|${MessagingKeys.TELEGRAM_CHAT_ID}"] = '-1001'

        when:
        List<MessagingSendResult> results = service.notifyAll(npub, 'finance.invoice.issued',
                [to: 'ops@example.com', text: 'Issued'])

        then:
        results.size() == 2
        results.every { it.isSent() }
        emailTransport.delivered.size() == 1
        telegramTransport.sent.size() == 1
        audited.size() == 2
    }

    def "domain event trigger no-ops when flags off"() {
        given:
        String npub = 'company:demo'
        DomainEvent ev = DomainEvent.of(
                DomainEventNames.FINANCE_INVOICE_OVERDUE, 'finance', npub,
                [invoiceId: 42, to: 'ops@example.com'])

        when:
        service.onDomainEvent(ev)

        then:
        emailTransport.delivered.isEmpty()
        telegramTransport.sent.isEmpty()
        audited.isEmpty()
    }

    def "domain event trigger sends when email enabled+configured"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.EMAIL_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.EMAIL_SMTP_HOST}"] = 'smtp.example.com'
        stored["${npub}|${MessagingKeys.EMAIL_FROM}"] = 'noreply@steakos.local'
        DomainEvent ev = DomainEvent.of(
                DomainEventNames.FINANCE_INVOICE_OVERDUE, 'finance', npub,
                [invoiceId: 42, to: 'ops@example.com'])

        when:
        service.onDomainEvent(ev)

        then:
        emailTransport.delivered.size() == 1
        emailTransport.delivered[0].to == 'ops@example.com'
        audited.size() == 1
        audited[0].payload.templateId == DomainEventNames.FINANCE_INVOICE_OVERDUE
    }

    def "GS-08 smoke — one domain event reaches email and telegram when both are enabled"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.EMAIL_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.EMAIL_SMTP_HOST}"] = 'smtp.example.com'
        stored["${npub}|${MessagingKeys.EMAIL_FROM}"] = 'noreply@steakos.local'
        stored["${npub}|${MessagingKeys.TELEGRAM_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.TELEGRAM_BOT_TOKEN}"] = '123:ABC'
        stored["${npub}|${MessagingKeys.TELEGRAM_CHAT_ID}"] = '-1001'
        stored["${npub}|${MessagingKeys.WHATSAPP_ENABLED}"] = 'false'
        DomainEvent ev = DomainEvent.of(
                DomainEventNames.FINANCE_INVOICE_ISSUED, 'finance', npub,
                [invoiceId: 42, to: 'ops@example.com', text: 'Issued'])

        when:
        service.onDomainEvent(ev)

        then:
        MessagingOutboundService.TRIGGER_EVENTS.contains(DomainEventNames.FINANCE_INVOICE_ISSUED)
        emailTransport.delivered.size() == 1
        telegramTransport.sent.size() == 1
        audited.size() == 2
        audited.every { it.payload.status == 'sent' }
        audited*.payload.channel as Set == ['email', 'telegram'] as Set
        (whatsAppTransport?.sent ?: []).isEmpty()
    }

    def "domain event uses partner locale compose when customerId present"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.EMAIL_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.EMAIL_SMTP_HOST}"] = 'smtp.example.com'
        stored["${npub}|${MessagingKeys.EMAIL_FROM}"] = 'noreply@steakos.local'
        service.partnerOutboundMessageService = Stub(PartnerOutboundMessageService) {
            composeForEvent(_, _) >> { String name, Map p ->
                [
                        locale : 'de_DE',
                        to     : 'billing@partner.de',
                        email  : 'billing@partner.de',
                        subject: 'Rechnung INV-9 ist überfällig',
                        text   : 'Offener Betrag: 50 EUR'
                ]
            }
        }
        DomainEvent ev = DomainEvent.of(
                DomainEventNames.FINANCE_INVOICE_OVERDUE, 'finance', npub,
                [invoiceId: 9, customerId: 7L, invoiceNumber: 'INV-9'])

        when:
        service.onDomainEvent(ev)

        then:
        emailTransport.delivered.size() == 1
        emailTransport.delivered[0].to == 'billing@partner.de'
        emailTransport.delivered[0].subject == 'Rechnung INV-9 ist überfällig'
        emailTransport.delivered[0].text.contains('Offener Betrag')
    }

    def "health reports enabled/configured flags"() {
        given:
        String npub = 'company:demo'
        stored["${npub}|${MessagingKeys.EMAIL_ENABLED}"] = 'true'
        stored["${npub}|${MessagingKeys.EMAIL_SMTP_HOST}"] = 'smtp.example.com'
        stored["${npub}|${MessagingKeys.EMAIL_FROM}"] = 'noreply@steakos.local'

        when:
        Map h = service.health(npub)

        then:
        h.email.enabled == true
        h.email.configured == true
        h.email.ready == true
        h.telegram.enabled == false
        h.telegram.ready == false
        h.whatsapp.enabled == false
        h.whatsapp.configured == false
        h.whatsapp.ready == false
        !h.whatsapp.containsKey('accessToken')
    }
}
