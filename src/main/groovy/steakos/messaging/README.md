# steakos.messaging — Email + Telegram + WhatsApp adapters (ADR-022 / PR-8 / GS-05)

CORE_PLATFORM outbound adapters. **Not** a family plugin.
WhatsApp is an opt-in Gold channel (token encrypted). WeChat is a later gate.

## Pieces

| Type | Role |
|------|------|
| `MessagingAdapter` | Channel port: `isEnabled` / `isConfigured` / `send` / `health` |
| `EmailSmtpSender` | SMTP adapter; no-op when `messaging.emailEnabled` is false |
| `TelegramBotSender` | Telegram Bot API adapter; no-op when `messaging.telegramEnabled` is false |
| `WhatsAppCloudSender` | WhatsApp Cloud API adapter; no-op when `messaging.whatsappEnabled` is false |
| `MessagingOutboundService` | Façade + domain-event triggers → outbound; publishes `messaging.outbound.sent` |
| `PartnerOutboundMessageService` | OI-I18N02 PR4a — partner-locale email subject/body (+ `to` from Customer/Vendor) |
| `MessagingMessageBundle` | EN/DE packs under `steakos/messaging/messages_*.properties` |
| `*Transport` / `Recording*` | Pluggable delivery; recording stubs for unit tests |

## CompanySetting keys (PR-3)

| Key | Default | Notes |
|-----|---------|-------|
| `messaging.emailEnabled` | `false` | Opt-in |
| `messaging.telegramEnabled` | `false` | Opt-in |
| `messaging.email.smtpHost` / `.smtpPort` / `.username` / `.password` / `.fromAddress` | empty | Password encrypted |
| `messaging.telegram.botToken` / `.chatId` / `.apiBase` | empty | Token encrypted; apiBase defaults to `https://api.telegram.org` |
| `messaging.whatsappEnabled` | `false` | Opt-in. Gold UI only |
| `messaging.whatsapp.accessToken` / `.phoneNumberId` / `.apiBase` | empty | Token encrypted; apiBase defaults to `https://graph.facebook.com/v27.0` |

## Behaviour

- **Disabled (default):** `send` returns `skipped` / `disabled` — no network.
- **Enabled but not configured:** `skipped` / `not_configured`.
- **Enabled + configured:** deliver via SMTP / Telegram / WhatsApp HTTP; audit event on success. Token values are not logged.
- Triggers (Si-M): `finance.invoice.*`, `stakeholder.communication.logged`, `agent.proposal.*`.

## Usage

```groovy
messagingOutboundService.send(npub, 'email', 'finance.invoice.overdue',
        [to: 'ops@example.com', subject: 'Overdue', text: 'Invoice 42 is overdue'])
messagingOutboundService.notifyAll(npub, 'agent.proposal.submitted', [text: 'Approve?'])
```
