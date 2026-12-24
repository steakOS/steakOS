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

package steakos.configuration

import grails.gorm.transactions.Transactional
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import groovy.util.logging.Slf4j
import steakos.FieldEncryptionService
import steakos.User
import steakos.finance.Account
import steakos.messaging.MessagingKeys
import steakos.finance.FinanceLedgerService
import steakos.finance.FinanceTreasuryService
import steakos.finance.PostingRulesetService
import steakos.generic.ObjectContent
import steakos.capability.CapProcessService

/**
 * Config wizard apply / complete / reset (ADR-026, OI-W01–W03).
 */
@Slf4j
@Transactional
class SetupService {

    FinanceLedgerService financeLedgerService
    KnowledgeTaxonomySeedService knowledgeTaxonomySeedService
    FinanceTreasuryService financeTreasuryService
    PostingRulesetService postingRulesetService
    CompanyConfigService companyConfigService
    FieldEncryptionService fieldEncryptionService
    CapProcessService capProcessService
    CompanyContextService companyContextService
    CompanyCurrencyService companyCurrencyService
    CompanyTaxService companyTaxService
    steakos.payments.BtcIntegrationLevelService btcIntegrationLevelService
    steakos.nostr.NostrIntegrationService nostrIntegrationService
    steakos.nostr.NostrPublishService nostrPublishService
    DatabaseBackupService databaseBackupService
    DatabaseWipeService databaseWipeService

    static final String DEFAULT_NPUB = 'user:admin'
    /** Bumped for Silver depth + messaging payload (plan-wizard-versioning P2). */
    static final int WIZARD_VERSION = 2

    /** CompanySetting: JSON map {sales,finance,…} → BASICS|ADVANCED|PRO */
    static final String KEY_PLUGIN_DEPTH = 'template.pluginDepth'
    /** CompanySetting: outbound email adapter opt-in (default false). */
    static final String KEY_MESSAGING_EMAIL = 'messaging.emailEnabled'
    /** CompanySetting: Telegram notifies opt-in (default false). */
    static final String KEY_MESSAGING_TELEGRAM = 'messaging.telegramEnabled'
    /** CompanySetting: WhatsApp notifies opt-in (default false). Gold only in the UI. */
    static final String KEY_MESSAGING_WHATSAPP = MessagingKeys.WHATSAPP_ENABLED
    static final String KEY_WHATSAPP_ACCESS_TOKEN = MessagingKeys.WHATSAPP_ACCESS_TOKEN
    static final String KEY_WHATSAPP_PHONE_NUMBER_ID = MessagingKeys.WHATSAPP_PHONE_NUMBER_ID
    static final String KEY_WHATSAPP_API_BASE = MessagingKeys.WHATSAPP_API_BASE
    /**
     * Nested secret / config keys (Integrations only — never written by wizard draft plaintext):
     * messaging.email.smtpHost, messaging.email.smtpPort, messaging.email.username,
     * messaging.email.password (encrypted), messaging.email.fromAddress;
     * messaging.telegram.botToken (encrypted), messaging.telegram.chatId, messaging.telegram.apiBase;
     * messaging.whatsapp.accessToken (encrypted), messaging.whatsapp.phoneNumberId, messaging.whatsapp.apiBase.
     */

    SetupState ensureState(String npubOwner) {
        String npub = resolveNpub(npubOwner)
        SetupState state = SetupState.findByNpubOwner(npub)
        if (state) return state

        // Legacy golden installs already have a real company and a chart.
        // A brand-new install also gets a placeholder company and a seeded chart at boot.
        // That seed must not close the wizard, or the matrix answers "Not authorized"
        // before an Admin account exists.
        boolean legacy = operatorInstallAlreadyLive(npub)
        state = new SetupState(
                npubOwner     : npub,
                setupComplete : legacy,
                templateTier  : TemplateTiers.DEFAULT_OPERATOR_TIER,
                draftStep     : 0,
                wizardVersion : WIZARD_VERSION,
                notes         : legacy ? 'legacy-bootstrap-complete' : null
        )
        if (legacy) {
            state.completedAt = new Date()
            state.completedBy = 'SYSTEM'
            companyConfigService.put(npub, 'template.tier', TemplateTiers.DEFAULT_OPERATOR_TIER, 'template', 'string')
            companyConfigService.putJson(npub, 'template.enabledFamilies',
                    TemplateTiers.defaultFamilies(TemplateTiers.DEFAULT_OPERATOR_TIER), 'template')
        }
        state.save(failOnError: true)
        // Best-effort SYSTEM process seed for legacy-complete tenants
        if (legacy) {
            try {
                if (capProcessService != null) {
                    capProcessService.seedSystemProcesses(npub)
                }
            } catch (Exception ignored) {
            }
        }
        state
    }

    Map statusMap(String npubOwner) {
        SetupState s = ensureState(npubOwner)
        String npub = s.npubOwner
        String tier = companyConfigService.getString(npub, 'template.tier', s.templateTier ?: TemplateTiers.DEFAULT_OPERATOR_TIER)
        [
                setupComplete  : s.setupComplete,
                templateTier   : s.templateTier,
                draftStep      : s.draftStep,
                wizardVersion  : s.wizardVersion ?: WIZARD_VERSION,
                completedAt    : s.completedAt?.time,
                completedBy    : s.completedBy,
                enabledFamilies: companyConfigService.enabledFamilies(npub),
                enabledDesks   : companyConfigService.enabledDesks(npub),
                // Silver config (exposed even while Silver card locked — for future wizard)
                pluginDepth    : readPluginDepth(npub, tier),
                messaging      : readMessagingFlags(npub),
                hermesAgentAi  : companyConfigService.getBoolean(npub, 'hermes.agentAi', false),
                tiers          : TemplateTiers.catalog(),
                npubOwner      : npub,
                // Bronze BR-R6 — privacy ack when HR (human) is in pack
                privacy        : [
                        hrAcknowledged: companyConfigService.getBoolean(npub, 'privacy.hrAcknowledged', false),
                        hrAcknowledgedAt: companyConfigService.getString(npub, 'privacy.hrAcknowledgedAt', null),
                        hrAcknowledgedBy: companyConfigService.getString(npub, 'privacy.hrAcknowledgedBy', null)
                ]
        ]
    }

    /**
     * Bronze BR-R6: operator acknowledges HR personal-data duties.
     */
    Map acknowledgeHrPrivacy(String npubOwner, String actor) {
        String npub = resolveNpub(npubOwner)
        String when = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'").with {
            timeZone = TimeZone.getTimeZone('UTC')
            format(new Date())
        }
        companyConfigService.put(npub, 'privacy.hrAcknowledged', 'true', 'privacy', 'boolean')
        companyConfigService.put(npub, 'privacy.hrAcknowledgedAt', when, 'privacy', 'string')
        companyConfigService.put(npub, 'privacy.hrAcknowledgedBy', (actor ?: 'operator') as String, 'privacy', 'string')
        statusMap(npub)
    }

    Map getDraft(String npubOwner) {
        SetupState s = ensureState(npubOwner)
        Map draft = [:]
        if (s.draftJson) {
            try {
                draft = (Map) new JsonSlurper().parseText(s.draftJson)
            } catch (Exception ignored) {
                draft = [:]
            }
        }
        [draftStep: s.draftStep, draft: draft, setupComplete: s.setupComplete]
    }

    SetupState saveDraft(String npubOwner, Integer step, Map draft) {
        SetupState s = ensureState(npubOwner)
        if (s.setupComplete) {
            throw new IllegalStateException('Setup already complete — use Settings or admin reset')
        }
        if (step != null) s.draftStep = step
        s.draftJson = draft != null ? JsonOutput.toJson(draft) : s.draftJson
        s.save(failOnError: true)
        s
    }

    /**
     * Apply draft: LegalEntity, Site, BankAccount, settings, optional COA seed.
     */
    Map apply(String npubOwner, Map draft, String actor) {
        String npub = resolveNpub(npubOwner)
        SetupState s = ensureState(npub)
        if (s.setupComplete) {
            throw new IllegalStateException('Setup already complete — reset first to re-apply')
        }
        Map d = draft ?: [:]
        // IR-02: only productized tiers may be applied (today: Bronze only).
        // Explicit closed operator metals → hard 400 (clearer than silent Bronze fallback).
        String requestedTier = d.templateTier as String
        if (requestedTier?.trim()) {
            String normalizedReq = TemplateTiers.normalize(requestedTier)
            if (TemplateTiers.isOperatorFacing(normalizedReq) && !TemplateTiers.isOpenForMetalSelection(normalizedReq)) {
                throw new IllegalArgumentException("metal not open for selection: ${normalizedReq}")
            }
        }
        String tier = TemplateTiers.normalizeMetalSelection(requestedTier ?: s.templateTier)

        LegalEntity le = LegalEntity.findByNpubOwner(npub)
        if (!le) {
            le = new LegalEntity(npubOwner: npub)
        }
        le.name = (d.companyName as String)?.trim() ?: le.name ?: 'My Company'
        // PDR-026 — operator company is LIVE primary
        if (!le.code) {
            le.code = LegalEntity.CODE_PRIMARY
        }
        le.kind = LegalEntity.KIND_LIVE
        le.legalForm = d.legalForm as String
        le.taxId = d.taxId as String
        le.countryCode = (d.countryCode as String) ?: 'DE'
        // PDR-023: primary value rail = functional currency (T1)
        Map money = TenantMoneyService.normalizeDraft(d)
        String rail = money.primaryValueRail as String
        le.functionalCurrency = money.functionalCurrency as String
        le.dualSats = Boolean.FALSE // hints replace dual persist on documents
        if (rail == 'BTC') {
            String unit = money.bitcoinDisplayUnit as String
            String fiat = money.displayFiat as String
            if (!unit || !fiat) {
                throw new IllegalArgumentException('bitcoinDisplayUnit and displayFiat required when primaryValueRail=BTC')
            }
        }
        le.registeredAddressText = d.address as String
        le.description = d.companyDescription as String
        le.website = normalizeWebsite(d.website as String)
        le.mainEmail = normalizeMainEmail(d.mainEmail as String)
        le.markCreatedBy(actor ?: npub)
        le.markUpdatedBy(actor ?: npub)
        le.save(failOnError: true)

        try {
            companyContextService?.ensureBootstrapped()
        } catch (ignored) {
        }

        // New/configured company becomes the actor's active company (Settings preference).
        try {
            User actorUser = User.findByUsername(actor ?: 'admin')
            if (actorUser && le) {
                companyContextService?.ensureMembership(actorUser, le, true)
                companyContextService?.persistPreferredCompany(actorUser, le.id as Long)
            }
        } catch (ignored) {
        }

        String siteName = (d.siteName as String)?.trim() ?: 'Main'
        Site site = Site.findByNpubOwnerAndName(npub, siteName)
        if (!site) {
            site = new Site(npubOwner: npub, name: siteName, legalEntity: le)
        }
        site.legalEntity = le
        site.siteType = (d.siteType as String) ?: 'HQ'
        site.addressText = d.siteAddress as String ?: d.address as String
        site.active = Boolean.TRUE
        site.markCreatedBy(actor ?: npub)
        site.save(failOnError: true)

        // OI-BTC01 D1: banking is fiat only — do not treat btcpayUrl as "connected"
        boolean hasBank = d.bankName || d.iban || d.bic || d.accountNumber || d.routingNumber ||
                d.branchName || d.paymentScheme
        if (hasBank) {
            String bankName = (d.bankName as String)?.trim() ?: 'Primary'
            BankAccount ba = BankAccount.findByNpubOwnerAndName(npub, bankName)
            if (!ba) {
                ba = new BankAccount(npubOwner: npub, name: bankName, legalEntity: le)
            }
            ba.legalEntity = le
            ba.accountKind = (d.accountKind as String) ?: 'BANK'
            String scheme = (d.paymentScheme as String)?.trim()?.toUpperCase()
            if (!(scheme in ['SEPA', 'ACH'])) {
                // Default from company country when operator did not pick a scheme
                String cc = (le.countryCode ?: d.countryCode ?: '').toString().trim().toUpperCase()
                scheme = (cc == 'US' || cc == 'USA') ? 'ACH' : 'SEPA'
            }
            ba.paymentScheme = scheme
            ba.iban = d.iban as String
            ba.bic = d.bic as String
            ba.branchName = d.branchName as String
            ba.accountNumber = d.accountNumber as String
            ba.routingNumber = d.routingNumber as String
            // Fiat bank rail: use displayFiat when books are BTC, else functional fiat
            ba.currencyCode = rail == 'BTC' ? (money.displayFiat as String) : le.functionalCurrency
            ba.active = Boolean.TRUE
            ba.markCreatedBy(actor ?: npub)
            ba.save(failOnError: true)
        }

        // OI-BTC01: Bitcoin integration level (wizard step after banking)
        Map btcLevel = [:]
        try {
            if (btcIntegrationLevelService != null) {
                btcLevel = btcIntegrationLevelService.applyFromWizard(npub, d, actor)
            }
        } catch (IllegalArgumentException e) {
            throw e
        } catch (Exception e) {
            // non-fatal only when level omitted; invalid Level 2 address must fail apply
            if (d.btcIntegrationLevel || d.btcReceiveAddress || d.btcpayBaseUrl || d.btcpayApiKey) {
                throw e
            }
        }

        // OI-NOSTR01: Nostr step after Bitcoin (micro-decision: banking → Bitcoin → Nostr)
        Map nostrLevel = [:]
        try {
            if (nostrIntegrationService != null) {
                nostrLevel = nostrIntegrationService.applyFromWizard(npub, d, actor)
            }
        } catch (IllegalArgumentException e) {
            throw e
        } catch (Exception e) {
            if (d.nostrIntegrationLevel || d.nostrOperatorNpub || d.nostrRelayUrl) {
                throw e
            }
        }

        List<String> desks
        if (d.enabledDesks instanceof List) {
            desks = TemplateTiers.sanitizeEnabledDesks(tier, d.enabledDesks as List)
        } else if (d.enabledFamilies instanceof List) {
            desks = TemplateTiers.desksFromFamilies(tier, d.enabledFamilies as List)
        } else {
            desks = TemplateTiers.defaultDesks(tier)
        }
        List<String> families = TemplateTiers.familiesFromDesks(desks)
        companyConfigService.put(npub, 'template.tier', tier, 'template', 'string')
        companyConfigService.putJson(npub, 'template.enabledDesks', desks, 'template')
        companyConfigService.putJson(npub, 'template.enabledFamilies', families, 'template')
        // Silver config keys (defaults: Advanced when Silver pack; messaging off)
        Map depthRaw = extractPluginDepthFromDraft(d)
        Map<String, String> pluginDepth = TemplateTiers.sanitizePluginDepth(tier, depthRaw)
        persistPluginDepth(npub, pluginDepth)
        Map messagingFlags = extractMessagingFromDraft(d)
        persistMessagingFlags(npub, messagingFlags)
        companyConfigService.put(npub, 'finance.primaryValueRail', rail, 'finance', 'string')
        companyConfigService.put(npub, 'finance.functionalCurrency', le.functionalCurrency, 'finance', 'string')
        companyConfigService.put(npub, 'finance.dualSats', 'false', 'finance', 'boolean')
        if (rail == 'BTC') {
            companyConfigService.put(npub, 'finance.bitcoinDisplayUnit', money.bitcoinDisplayUnit as String, 'finance', 'string')
            companyConfigService.put(npub, 'finance.displayFiat', money.displayFiat as String, 'finance', 'string')
        }
        if (d.defaultTaxRate != null) {
            companyConfigService.put(npub, 'finance.default_tax_rate', d.defaultTaxRate.toString(), 'finance', 'number')
        }

        // OI-F23 D3/D7 — tax regime from wizard or LegalEntity country
        try {
            if (companyTaxService != null) {
                String regime = (d.taxRegime as String)?.trim()
                if (!regime) {
                    regime = CompanyTaxService.regimeForCountry(le.countryCode)
                }
                if (d.kleinunternehmer == true || d.kleinunternehmer == Boolean.TRUE ||
                        d.smallBusiness == true || d.smallBusiness == Boolean.TRUE) {
                    regime = CompanyTaxService.REGIME_DE_SMALL
                }
                companyTaxService.applyRegimeSettings(npub, regime, d.defaultTaxCode as String)
            }
        } catch (Exception e) {
            log.warn("tax regime apply skipped: ${e.message}")
        }

        // OI-CUR01 D7: auto-enable functional (+ displayFiat if distinct)
        try {
            companyCurrencyService?.ensureCompanyDefaults(npub)
        } catch (Exception ignored) {
        }

        if (d.locale) {
            UserPreference pref = UserPreference.findByUsernameAndPrefKey(actor ?: 'admin', 'ui.locale')
            if (!pref) {
                pref = new UserPreference(username: actor ?: 'admin', prefKey: 'ui.locale')
            }
            pref.prefValue = d.locale as String
            pref.category = 'ui'
            pref.lastUpdatedBy = actor
            pref.save(failOnError: true)
        }

        int taxonomyCount = 0
        boolean seedTaxonomy = d.seedKnowledgeTaxonomy == true || d.seedKnowledgeTaxonomy?.toString() == 'true'
        if (seedTaxonomy && knowledgeTaxonomySeedService != null) {
            try {
                taxonomyCount = knowledgeTaxonomySeedService.seed(npub, d.knowledgeTaxonomy as List)
            } catch (Exception e) {
                log.warn('knowledge taxonomy seed skipped: {}', e.message)
            }
        }

        boolean seedCoa = d.seedCoa == null || Boolean.valueOf(d.seedCoa as String)
        List coa = []
        int treasuryCount = 0
        String accountingMode = PostingRulesetService.MODE_CASH
        Map postingSeed = null
        if (seedCoa && financeLedgerService != null) {
            coa = financeLedgerService.ensureChartSeeded(npub)
            // PDR-023 T2: dual treasury (fiat + BTC/LN) under one COA
            if (financeTreasuryService != null) {
                try {
                    treasuryCount = financeTreasuryService.ensureDefaultPositions(npub)?.size() ?: 0
                } catch (Exception e) {
                    // non-fatal for setup
                }
            }
        }

        // OI-F30 / PDR-027 PR7 — books step: accounting mode + posting rules seed
        String modeRaw = (d.accountingMode ?: d.financeAccountingMode)?.toString()?.trim()?.toUpperCase()
        if (modeRaw in [PostingRulesetService.MODE_CASH, PostingRulesetService.MODE_ACCRUAL]) {
            accountingMode = modeRaw
        }
        if (postingRulesetService != null && (seedCoa || modeRaw)) {
            try {
                postingSeed = postingRulesetService.ensureSeeded(npub)
                if (accountingMode != PostingRulesetService.MODE_CASH ||
                        postingRulesetService.getAccountingMode(npub) != accountingMode) {
                    postingRulesetService.saveAccountingMode(npub, accountingMode, [
                            actor : actor ?: 'setup',
                            reason: 'Setup wizard Finance books step',
                    ])
                } else if (accountingMode == PostingRulesetService.MODE_CASH) {
                    // ensure KEY_MODE is set even when already CASH default
                    companyConfigService?.put(npub, PostingRulesetService.KEY_MODE,
                            accountingMode, 'finance', 'string')
                }
            } catch (Exception e) {
                log.warn('posting rules seed/mode apply skipped: {}', e.message)
            }
        }

        s.templateTier = tier
        Map persistedDraft = new LinkedHashMap(d)
        persistedDraft.remove('knowledgeTaxonomy')
        s.draftJson = JsonOutput.toJson(persistedDraft)
        s.draftStep = (d.step as Integer) ?: s.draftStep
        s.save(failOnError: true)

        [
                legalEntityId : le.id,
                siteId        : site.id,
                templateTier  : tier,
                families      : families,
                pluginDepth   : pluginDepth,
                messaging     : readMessagingFlags(npub),
                coaCount      : coa?.size() ?: 0,
                treasuryCount : treasuryCount,
                accountingMode: accountingMode,
                postingRulesSeeded: postingSeed != null,
                taxonomyCount : taxonomyCount,
                btcIntegration: btcLevel ?: null,
                nostrIntegration: nostrLevel ?: null
        ]
    }

    /**
     * Persist setupComplete only. Post-complete hooks (Nostr, currency, process catalogue,
     * birth note) run via {@link #runAfterCompleteHooks} in a separate transaction so a
     * nested failure cannot mark this transaction rollback-only and silently undo Finish
     * (celebration ↔ Review loop).
     */
    SetupState complete(String npubOwner, String actor) {
        String npub = resolveNpub(npubOwner)
        SetupState s = ensureState(npub)
        if (s.setupComplete) return s

        // Require company name applied
        LegalEntity le = LegalEntity.findByNpubOwner(npub)
        if (!le?.name) {
            throw new IllegalStateException('Apply company identity before completing setup')
        }

        s.setupComplete = Boolean.TRUE
        s.completedAt = new Date()
        s.completedBy = actor ?: 'admin'
        s.save(flush: true, failOnError: true)
        s
    }

    /**
     * Best-effort work after setupComplete is committed. Must not run inside {@link #complete}
     * (joined @Transactional callees that throw mark the outer tx rollback-only even when caught).
     */
    void runAfterCompleteHooks(String npubOwner, String actor) {
        String npub = resolveNpub(npubOwner)
        SetupState s = ensureState(npub)
        LegalEntity le = LegalEntity.findByNpubOwner(npub)

        // OI-NOSTR01: dual-write setup-complete audit when Level ≥ 1 (stub-safe)
        try {
            nostrPublishService?.publishAuditEvent(npub, "setup.complete by ${actor ?: 'admin'}", [
                    event: 'setup.complete',
                    templateTier: s.templateTier
            ])
        } catch (Exception ignored) {
        }

        // OI-CUR01 D7: ensure company currency in-use on complete
        try {
            companyCurrencyService?.ensureCompanyDefaults(npub)
        } catch (Exception ignored) {
        }

        // SYSTEM process catalogue (PROCESS-CATALOG D4)
        try {
            if (capProcessService != null) {
                capProcessService.seedSystemProcesses(npub)
            }
        } catch (Exception e) {
            log.warn("setup after-complete process seed failed for {}: {}", npub, e.message)
        }

        // Birth certificate companion note
        try {
            if (le && !ObjectContent.findByNpubOwnerAndHostPackageAndHostResourceAndTitle(
                    'SYSTEM', 'system', 'Tenant', "Setup complete — ${s.templateTier}")) {
                new ObjectContent(
                        name            : "Setup ${s.templateTier}",
                        npubOwner       : 'SYSTEM',
                        hostPackage     : 'system',
                        hostResource    : 'Tenant',
                        hostId          : le.id ?: 1L,
                        channel         : 'BODY',
                        contentTypeCode : 'Note',
                        title           : "Setup complete — ${s.templateTier}",
                        bodyFormat      : 'MARKDOWN',
                        bodyText        : "Tenant setup finished as **${s.templateTier}** on ${s.completedAt}.",
                        pinned          : Boolean.TRUE
                ).save(failOnError: false)
            }
        } catch (Exception ignored) {
            // non-fatal
        }
    }

    /**
     * Switch template tier + default families for an existing tenant (Copper pack E2).
     * Only metals open for metal selection are accepted (OI-A07 / metal selection honesty).
     * Does not wipe seed data or reopen the wizard.
     * When Silver opens: upgrades write Advanced pluginDepth + messaging defaults (off).
     *
     * @param options optional map: pluginDepth (Map), messaging (Map with emailEnabled/telegramEnabled)
     */
    Map setTemplateTier(String npubOwner, String tierCode, List enabledFamiliesOverride = null, Map options = null) {
        String npub = resolveNpub(npubOwner)
        // Reject closed metals before normalize fallback (explicit SILVER while locked → 400)
        if (tierCode?.trim()) {
            String normalizedReq = TemplateTiers.normalize(tierCode)
            if (TemplateTiers.isOperatorFacing(normalizedReq) && !TemplateTiers.isOpenForMetalSelection(normalizedReq)) {
                throw new IllegalArgumentException("metal not open for selection: ${normalizedReq}")
            }
        }
        String tier = TemplateTiers.normalizeMetalSelection(tierCode)
        if (!TemplateTiers.isOpenForMetalSelection(tier)) {
            throw new IllegalArgumentException("metal not open for selection: ${tierCode}")
        }
        String previousTier = companyConfigService.getString(npub, 'template.tier', TemplateTiers.DEFAULT_OPERATOR_TIER)
        List<String> desks
        if (options?.enabledDesks instanceof List) {
            desks = TemplateTiers.sanitizeEnabledDesks(tier, options.enabledDesks as List)
        } else {
            Object stored = companyConfigService.getJson(npub, 'template.enabledDesks', null)
            if (stored instanceof List) {
                desks = TemplateTiers.desksForTierChange(previousTier, tier, stored as List)
            } else if (enabledFamiliesOverride instanceof List && enabledFamiliesOverride) {
                desks = TemplateTiers.desksFromFamilies(tier, enabledFamiliesOverride)
            } else {
                desks = TemplateTiers.defaultDesks(tier)
            }
        }
        List<String> families = TemplateTiers.familiesFromDesks(desks)
        // Bronze BR-R6: enabling human requires privacy ack first
        if (families.contains('human') && !companyConfigService.getBoolean(npub, 'privacy.hrAcknowledged', false)) {
            throw new IllegalArgumentException(
                    'HR privacy acknowledgement required before enabling people data (POST /api/setup/privacy/hr-ack)')
        }
        companyConfigService.put(npub, 'template.tier', tier, 'template', 'string')
        companyConfigService.putJson(npub, 'template.enabledDesks', desks, 'template')
        companyConfigService.putJson(npub, 'template.enabledFamilies', families, 'template')
        // Depth: override when provided, else pack defaults (Silver Advanced; Gold sales Pro, finance Advanced)
        Map depthRaw = options?.pluginDepth instanceof Map ? (options.pluginDepth as Map) : null
        persistPluginDepth(npub, TemplateTiers.sanitizePluginDepth(tier, depthRaw))
        // Messaging: override when provided; else keep existing or default false
        if (options?.messaging instanceof Map) {
            persistMessagingFlags(npub, options.messaging as Map)
        } else if (companyConfigService.getString(npub, KEY_MESSAGING_EMAIL, null) == null) {
            persistMessagingFlags(npub, [emailEnabled: false, telegramEnabled: false])
        }
        SetupState s = ensureState(npub)
        s.templateTier = tier
        s.save(failOnError: true)
        statusMap(npub)
    }

    /**
     * Settings → Pack options: update messaging toggles (and optional pluginDepth) without
     * changing template tier or requiring metal-open. Silver depth stays pack-mandatory Advanced.
     * Gold sales stays pack-mandatory Pro; finance stays Advanced.
     *
     * @param options map: messaging {emailEnabled, telegramEnabled}, optional pluginDepth
     */
    Map setPackOptions(String npubOwner, Map options) {
        String npub = resolveNpub(npubOwner)
        SetupState s = ensureState(npub)
        String tier = companyConfigService.getString(npub, 'template.tier', s.templateTier ?: TemplateTiers.DEFAULT_OPERATOR_TIER)
        tier = TemplateTiers.normalize(tier)

        if (options?.messaging instanceof Map) {
            persistMessagingFlags(npub, options.messaging as Map)
        } else if (options != null && (options.containsKey('emailEnabled') || options.containsKey('telegramEnabled'))) {
            persistMessagingFlags(npub, options)
        }

        Map depthRaw = options?.pluginDepth instanceof Map ? (options.pluginDepth as Map) : null
        if (depthRaw != null || TemplateTiers.advancedFamilies(tier)) {
            // Re-sanitize so Silver+ cannot drop below Advanced even if UI sends Basics
            persistPluginDepth(npub, TemplateTiers.sanitizePluginDepth(tier, depthRaw))
        }

        statusMap(npub)
    }

    /**
     * Admin full reset.
     * <ul>
     *   <li>wipeAll — backup DB then truncate all app tables (keeps login users/roles)</li>
     *   <li>wipeSeed — remove company settings + entities for this npub (re-demo)</li>
     *   <li>neither — reopen wizard only; company data kept</li>
     * </ul>
     * Memberships must go before LegalEntity (FK user_company_membership.legal_entity_id).
     *
     * @return map: state (SetupState), backup (Map|null), wipe (Map|null)
     */
    Map reset(String npubOwner, boolean wipeSeed, boolean wipeAll, String actor) {
        String npub = resolveNpub(npubOwner)
        Map backupInfo = null
        Map wipeInfo = null

        if (wipeAll) {
            // Backup MUST succeed before any truncate — fail closed.
            backupInfo = databaseBackupService.backupBeforeWipe('admin-wipe-all')
            wipeInfo = databaseWipeService.wipeAllData()
        } else if (wipeSeed) {
            List<LegalEntity> entities = LegalEntity.findAllByNpubOwner(npub)
            entities.each { LegalEntity le ->
                UserCompanyMembership.findAllByLegalEntity(le).each { it.delete(flush: false) }
            }
            BankAccount.findAllByNpubOwner(npub).each { it.delete(flush: false) }
            Site.findAllByNpubOwner(npub).each { it.delete(flush: false) }
            // flush membership/site/bank deletes before removing legal entities
            BankAccount.withSession { session -> session.flush() }
            entities.each { it.delete(flush: false) }
            CompanySetting.findAllByNpubOwner(npub).each { it.delete(flush: false) }
            CompanySetting.withSession { session -> session.flush() }
        }

        SetupState s = SetupState.findByNpubOwner(npub)
        if (!s) {
            s = new SetupState(
                    npubOwner     : npub,
                    setupComplete : Boolean.FALSE,
                    templateTier  : TemplateTiers.DEFAULT_OPERATOR_TIER,
                    draftStep     : 0,
                    wizardVersion : WIZARD_VERSION,
            )
        }
        s.setupComplete = Boolean.FALSE
        s.completedAt = null
        s.completedBy = null
        s.draftStep = 0
        s.draftJson = null
        s.templateTier = TemplateTiers.DEFAULT_OPERATOR_TIER
        String mode = wipeAll ? ' (wipe-all)' : (wipeSeed ? ' (wipe-seed)' : '')
        s.notes = "reset by ${actor ?: 'admin'}${mode}"
        if (backupInfo?.fileName) {
            s.notes = "${s.notes}; backup=${backupInfo.fileName}"
        }
        s.save(failOnError: true)

        [state: s, backup: backupInfo, wipe: wipeInfo]
    }

    /** Backward-compatible overload used by older callers/tests. */
    SetupState reset(String npubOwner, boolean wipeSeed, String actor) {
        reset(npubOwner, wipeSeed, false, actor).state as SetupState
    }

    Map consistencyReport(String npubOwner) {
        String npub = resolveNpub(npubOwner)
        LegalEntity le = LegalEntity.findByNpubOwner(npub)
        int sites = Site.countByNpubOwner(npub)
        int coa = Account.countByNpubOwner(npub)
        List issues = []
        if (!le) issues << [code: 'NO_LEGAL_ENTITY', message: 'No legal entity configured']
        if (sites < 1) issues << [code: 'NO_SITE', message: 'No site configured']
        if (coa < 1) issues << [code: 'NO_COA', message: 'Chart of accounts empty — seed recommended']
        [
                ok    : issues.isEmpty(),
                issues: issues,
                counts: [legalEntity: le ? 1 : 0, sites: sites, accounts: coa]
        ]
    }

    /**
     * Read-only tenant profile for System → Company profile (display-only).
     * Live domains + CompanySetting — not draftJson as primary truth.
     */
    Map profile(String npubOwner, String username) {
        String npub = resolveNpub(npubOwner)
        SetupState s = ensureState(npub)
        LegalEntity le = LegalEntity.findByNpubOwner(npub)
        List sites = Site.findAllByNpubOwner(npub, [sort: 'name', order: 'asc'])
        List banks = BankAccount.findAllByNpubOwner(npub, [sort: 'name', order: 'asc'])

        String tier = companyConfigService.getString(npub, 'template.tier', s.templateTier ?: TemplateTiers.DEFAULT_OPERATOR_TIER)
        List families = companyConfigService.enabledFamilies(npub)
        Map moneyPrefs = TenantMoneyService.normalizeDraft([
                primaryValueRail   : companyConfigService.getString(npub, 'finance.primaryValueRail', null),
                functionalCurrency : companyConfigService.getString(npub, 'finance.functionalCurrency',
                        le?.functionalCurrency ?: 'EUR'),
                bitcoinDisplayUnit : companyConfigService.getString(npub, 'finance.bitcoinDisplayUnit', 'SATS'),
                displayFiat        : companyConfigService.getString(npub, 'finance.displayFiat', 'EUR')
        ])
        String finCur = moneyPrefs.functionalCurrency as String
        Boolean dualSats = Boolean.FALSE
        String taxRate = companyConfigService.getString(npub, 'finance.default_tax_rate', null)
        String taxRegime = companyConfigService.getString(npub, CompanyTaxService.KEY_REGIME, null)
                ?: (companyTaxService != null ? companyTaxService.taxRegime(npub) : null)
        String defaultTaxCode = companyConfigService.getString(npub, CompanyTaxService.KEY_DEFAULT_CODE, null)
                ?: (companyTaxService != null ? companyTaxService.defaultTaxCode(npub) : null)

        String locale = null
        if (username?.trim()) {
            UserPreference pref = UserPreference.findByUsernameAndPrefKey(username.trim(), 'ui.locale')
            locale = pref?.prefValue
        }

        [
                setup        : [
                        setupComplete : s.setupComplete,
                        templateTier  : s.templateTier,
                        wizardVersion : s.wizardVersion,
                        completedAt   : s.completedAt?.time,
                        completedBy   : s.completedBy,
                        draftStep     : s.draftStep,
                        npubOwner     : s.npubOwner
                ],
                legalEntity  : le ? mapLegalEntity(le) : null,
                sites        : sites.collect { mapSite(it as Site) },
                bankAccounts : banks.collect { mapBankAccount(it as BankAccount) },
                template     : [
                        tier            : tier,
                        enabledFamilies : families,
                        pluginDepth     : readPluginDepth(npub, tier)
                ],
                messaging    : readMessagingFlags(npub),
                finance      : [
                        primaryValueRail   : moneyPrefs.primaryValueRail,
                        functionalCurrency : finCur,
                        bitcoinDisplayUnit : moneyPrefs.bitcoinDisplayUnit,
                        displayFiat        : moneyPrefs.displayFiat,
                        dualSats           : dualSats,
                        defaultTaxRate     : taxRate,
                        taxRegime          : taxRegime,
                        defaultTaxCode     : defaultTaxCode,
                        btcIntegration     : (btcIntegrationLevelService != null
                                ? btcIntegrationLevelService.publicLevel(npub) : null)
                ],
                preferences  : [
                        locale: locale
                ]
        ]
    }

    private static Map mapLegalEntity(LegalEntity le) {
        [
                id                    : le.id,
                name                  : le.name,
                description           : le.description,
                legalForm             : le.legalForm,
                taxId                 : le.taxId,
                countryCode           : le.countryCode,
                functionalCurrency    : le.functionalCurrency,
                dualSats              : le.dualSats,
                registeredAddressText : le.registeredAddressText,
                website               : le.website,
                mainEmail             : le.mainEmail,
                incorporationDate     : le.incorporationDate?.time
        ]
    }

    /** Task 7623 D3 — trim; blank → null; bare host → https:// */
    private static String normalizeWebsite(String raw) {
        String s = raw?.trim()
        if (!s) return null
        String lower = s.toLowerCase()
        if (!(lower.startsWith('http://') || lower.startsWith('https://') || lower.startsWith('mailto:'))) {
            // bare host / path — prepend https
            if (s.contains('.') || s.contains('/')) {
                s = 'https://' + s
            }
        }
        s.length() > 2000 ? s.substring(0, 2000) : s
    }

    private static String normalizeMainEmail(String raw) {
        String s = raw?.trim()
        if (!s) return null
        s.length() > 255 ? s.substring(0, 255) : s
    }

    private static Map mapSite(Site site) {
        [
                id          : site.id,
                name        : site.name,
                description : site.description,
                siteType    : site.siteType,
                addressText : site.addressText,
                active      : site.active
        ]
    }

    private static Map mapBankAccount(BankAccount ba) {
        [
                id            : ba.id,
                name          : ba.name,
                description   : ba.description,
                accountKind   : ba.accountKind,
                paymentScheme : ba.paymentScheme ?: 'SEPA',
                iban          : ba.iban,
                bic           : ba.bic,
                branchName    : ba.branchName,
                accountNumber : ba.accountNumber,
                routingNumber : ba.routingNumber,
                currencyCode  : ba.currencyCode,
                externalRef   : ba.externalRef,
                active        : ba.active
        ]
    }

    /** Read pluginDepth from CompanySetting; fall back to tier defaults. */
    Map<String, String> readPluginDepth(String npub, String tier) {
        Object raw = companyConfigService.getJson(npub, KEY_PLUGIN_DEPTH, null)
        if (raw instanceof Map) {
            return TemplateTiers.sanitizePluginDepth(tier, raw as Map)
        }
        return TemplateTiers.defaultPluginDepth(tier)
    }

    /** Messaging toggles only — never secrets. Defaults off. */
    Map readMessagingFlags(String npub) {
        Map wa = whatsAppPublic(npub)
        [
                emailEnabled          : companyConfigService.getBoolean(npub, KEY_MESSAGING_EMAIL, false),
                telegramEnabled       : companyConfigService.getBoolean(npub, KEY_MESSAGING_TELEGRAM, false),
                whatsappEnabled       : wa.enabled,
                whatsappConfigured    : wa.configured,
                whatsappPhoneNumberId : wa.phoneNumberId
        ]
    }

    /**
     * Public WhatsApp view. Configured is true/false only — the access token is never returned.
     */
    Map whatsAppPublic(String npub) {
        String storedToken = companyConfigService.getString(npub, KEY_WHATSAPP_ACCESS_TOKEN, null)
        String phone = companyConfigService.getString(npub, KEY_WHATSAPP_PHONE_NUMBER_ID, null)?.trim()
        [
                enabled      : companyConfigService.getBoolean(npub, KEY_MESSAGING_WHATSAPP, false),
                configured   : !!(storedToken?.trim() && phone),
                phoneNumberId: phone ?: null
        ]
    }

    /**
     * Persist WhatsApp opt-in and credentials. A blank access token keeps the stored ciphertext.
     * The returned map does not contain the token.
     */
    Map saveWhatsAppSettings(String npubOwner, Map body) {
        String npub = resolveNpub(npubOwner)
        Map src = body ?: [:]
        boolean touched = false
        if (src.containsKey('whatsappEnabled') || src.containsKey('enabled')) {
            boolean on = coerceBool(src.containsKey('whatsappEnabled') ? src.whatsappEnabled : src.enabled, false)
            companyConfigService.put(npub, KEY_MESSAGING_WHATSAPP, on ? 'true' : 'false', 'messaging', 'boolean')
            touched = true
        }
        if (src.containsKey('phoneNumberId') || src.containsKey('whatsappPhoneNumberId')) {
            String phone = (src.containsKey('phoneNumberId') ? src.phoneNumberId : src.whatsappPhoneNumberId)
                    ?.toString()?.trim() ?: ''
            if (phone.length() > 64) phone = phone.substring(0, 64)
            companyConfigService.put(npub, KEY_WHATSAPP_PHONE_NUMBER_ID, phone, 'messaging', 'string')
            touched = true
        }
        if (src.containsKey('apiBase') || src.containsKey('whatsappApiBase')) {
            String apiBase = (src.containsKey('apiBase') ? src.apiBase : src.whatsappApiBase)?.toString()?.trim() ?: ''
            if (apiBase && !apiBase.toLowerCase().startsWith('https://')) {
                throw new IllegalArgumentException('whatsapp apiBase must start with https://')
            }
            companyConfigService.put(npub, KEY_WHATSAPP_API_BASE, apiBase, 'messaging', 'string')
            touched = true
        }
        String token = null
        if (src.containsKey('accessToken')) token = src.accessToken?.toString()
        else if (src.containsKey('whatsappAccessToken')) token = src.whatsappAccessToken?.toString()
        if (token?.trim()) {
            companyConfigService.put(npub, KEY_WHATSAPP_ACCESS_TOKEN, encryptWhatsAppToken(token.trim()), 'messaging', 'string')
            touched = true
        }
        if (!touched) {
            throw new IllegalArgumentException('whatsapp settings required')
        }
        whatsAppPublic(npub)
    }

    private String encryptWhatsAppToken(String plain) {
        if (!fieldEncryptionService) {
            throw new IllegalStateException('Field encryption is not available')
        }
        try {
            return fieldEncryptionService.encrypt(plain)
        } catch (RuntimeException ignored) {
            throw new IllegalStateException('WhatsApp access token could not be stored')
        }
    }

    private void persistPluginDepth(String npub, Map<String, String> depth) {
        companyConfigService.putJson(npub, KEY_PLUGIN_DEPTH, depth, 'template')
    }

    private void persistMessagingFlags(String npub, Map flags) {
        boolean email = coerceBool(flags?.emailEnabled, false)
        boolean telegram = coerceBool(flags?.telegramEnabled, false)
        companyConfigService.put(npub, KEY_MESSAGING_EMAIL, email ? 'true' : 'false', 'messaging', 'boolean')
        companyConfigService.put(npub, KEY_MESSAGING_TELEGRAM, telegram ? 'true' : 'false', 'messaging', 'boolean')
        if (flags?.containsKey('whatsappEnabled')) {
            boolean whatsapp = coerceBool(flags.whatsappEnabled, false)
            companyConfigService.put(npub, KEY_MESSAGING_WHATSAPP, whatsapp ? 'true' : 'false', 'messaging', 'boolean')
        }
    }

    private static Map extractPluginDepthFromDraft(Map d) {
        if (d.pluginDepth instanceof Map) return d.pluginDepth as Map
        return null
    }

    private static Map extractMessagingFromDraft(Map d) {
        if (d.messaging instanceof Map) return d.messaging as Map
        Map out = [:]
        if (d.emailEnabled != null) out.emailEnabled = d.emailEnabled
        if (d.telegramEnabled != null) out.telegramEnabled = d.telegramEnabled
        if (d.whatsappEnabled != null) out.whatsappEnabled = d.whatsappEnabled
        if (d.containsKey('messaging.emailEnabled')) out.emailEnabled = d['messaging.emailEnabled']
        if (d.containsKey('messaging.telegramEnabled')) out.telegramEnabled = d['messaging.telegramEnabled']
        if (d.containsKey('messaging.whatsappEnabled')) out.whatsappEnabled = d['messaging.whatsappEnabled']
        return out
    }

    private static boolean coerceBool(Object v, boolean defaultValue) {
        if (v == null) return defaultValue
        if (v instanceof Boolean) return (Boolean) v
        String s = v.toString().trim()
        if (!s) return defaultValue
        return s.equalsIgnoreCase('true') || s == '1'
    }

    private boolean operatorInstallAlreadyLive(String npub) {
        if (Account.countByNpubOwner(npub) < 1) return false
        LegalEntity company = LegalEntity.findByNpubOwner(npub)
        String name = company?.name?.trim()
        return name && name != 'My Company'
    }

    private String resolveNpub(String npubOwner) {
        if (npubOwner?.trim()) return npubOwner.trim()
        return DEFAULT_NPUB
    }
}
