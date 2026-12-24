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

import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { meApi, nostrApi, setupApi } from '../api/client'
import AuthAppGuide from '../components/AuthAppGuide'
import DeskChoice from '../components/DeskChoice'
import { RULES_HINT, validatePassword } from '../util/passwordPolicy'
import {
  defaultDesks,
  familiesFromDesks,
  optionalFor,
  spineFor,
} from '../config/deskCatalog'
import { countTaxonomyNodes, knowledgeTaxonomyTree } from '../nav/menuTaxonomy'
import { validateBtcReceiveAddress } from '../util/btcAddress'
import { companyNameSpecialCharWarn } from '../util/companyNameWarn'
import { mainEmailFormatWarn } from '../util/mainEmailFormatWarn'

const STEP_IDS = [
  'tour',
  'company',
  'site',
  'banking',
  'bitcoin',
  'nostr', // OI-NOSTR01 — after Bitcoin (micro-decision: banking → BTC → Nostr)
  'template',
  'families',
  'books', // OI-F30 / PDR-027 PR7 — accounting mode + COA/posting seed
  'adminAccount',
  'adminTotp',
  'ceoAccount',
  'ceoTotp',
  'summary',
]
const CELEBRATION_KEY = 'steakos.setupCelebration'

function openMetalCodes(tiers) {
  return (tiers || [])
    .filter(
      (tier) =>
        tier.openForMetalSelection === true ||
        (tier.openForMetalSelection == null && tier.choosable === true),
    )
    .map((tier) => String(tier.code || '').toUpperCase())
}

/** QA only: ?previewSilver=1 or localStorage steakos.previewSilverWizard=1 */
function previewSilverWizard() {
  try {
    if (typeof window !== 'undefined') {
      const q = new URLSearchParams(window.location.search || '')
      if (q.get('previewSilver') === '1') return true
    }
    return localStorage.getItem('steakos.previewSilverWizard') === '1'
  } catch {
    return false
  }
}

function defaultPluginDepthForTier(tier) {
  const t = String(tier || 'BRONZE').toUpperCase()
  if (t === 'GOLD') return { sales: 'PRO', finance: 'ADVANCED' }
  if (t === 'SILVER' || t === 'IRON') return { sales: 'ADVANCED', finance: 'ADVANCED' }
  return { sales: 'BASICS', finance: 'BASICS' }
}

function defaultMessagingFlags() {
  return { emailEnabled: false, telegramEnabled: false }
}

function preferredTemplateFromTour(openSet) {
  // Accept tour preference only when that metal is open (API / openSet). Else Bronze.
  try {
    const t = (localStorage.getItem('steakos.preferredTemplate') || '').toUpperCase()
    const open = openSet?.length ? openSet : ['BRONZE']
    if (t && open.includes(t)) return t
  } catch {
    /* ignore */
  }
  return 'BRONZE'
}

/** PDR-023 D13: en-US → USD, else EUR */
function defaultPrimaryRail() {
  try {
    const loc = (typeof navigator !== 'undefined' ? navigator.language : '') || ''
    const n = loc.toLowerCase().replace('_', '-')
    if (n === 'en-us' || n.startsWith('en-us')) return 'USD'
  } catch {
    /* ignore */
  }
  return 'EUR'
}

const EMPTY = {
  companyName: '',
  legalForm: 'SOLE',
  taxId: '',
  countryCode: 'DE',
  primaryValueRail: defaultPrimaryRail(),
  functionalCurrency: defaultPrimaryRail(),
  bitcoinDisplayUnit: 'SATS',
  displayFiat: 'EUR',
  dualSats: false,
  address: '',
  /** Public company website (Task 7623). Optional. */
  website: '',
  /** Primary public contact email (Task 7623). Optional. */
  mainEmail: '',
  siteName: 'Main',
  siteType: 'HQ',
  siteAddress: '',
  /** When true, main site address tracks company registered address. */
  siteAddressSameAsCompany: true,
  bankName: '',
  /** SEPA (IBAN/BIC) or ACH (US routing + account). Default from country when unset. */
  paymentScheme: '',
  iban: '',
  bic: '',
  branchName: '',
  accountNumber: '',
  routingNumber: '',
  /** OI-BTC01 — DEFERRED | SINGLE_ADDRESS | BTCPAY */
  btcIntegrationLevel: 'DEFERRED',
  btcReceiveAddress: '',
  btcReceiveAddressLabel: '',
  btcpayBaseUrl: '',
  btcpayStoreId: '',
  btcpayDefaultCurrency: 'EUR',
  btcpayApiKey: '',
  btcpayWebhookSecret: '',
  /** OI-NOSTR01 — DEFERRED | LOGIN_AUDIT | LOGIN_AUDIT_NOTIFY */
  nostrIntegrationLevel: 'DEFERRED',
  nostrRelayUrl: 'ws://127.0.0.1:7777',
  nostrOperatorNpub: '',
  templateTier: preferredTemplateFromTour(),
  enabledFamilies: null,
  /** G5 depth map — Advanced pack-mandatory on Silver; Basics on Bronze. */
  pluginDepth: defaultPluginDepthForTier(preferredTemplateFromTour()),
  /** SI-R7 optional adapters — defaults off until credentials under Integrations. */
  messaging: defaultMessagingFlags(),
  seedDemo: true,
  seedCoa: true,
  /** PDR-027 — CASH (default) | ACCRUAL */
  accountingMode: 'CASH',
  /** Bronze BR-R6 — people-data controller ack (persisted in draft so remount/TOTP does not lose it). */
  hrPrivacyAcknowledged: false,
  locale: 'en_US',
  adminUsername: 'admin',
  adminPassword: '',
  ceoUsername: 'ceo',
  ceoPassword: '',
  ceoDisplayName: 'CEO',
}

function markCelebration() {
  try {
    sessionStorage.setItem(CELEBRATION_KEY, '1')
  } catch {
    /* ignore */
  }
}

function clearCelebration() {
  try {
    sessionStorage.removeItem(CELEBRATION_KEY)
  } catch {
    /* ignore */
  }
}

function hasCelebrationFlag() {
  try {
    return sessionStorage.getItem(CELEBRATION_KEY) === '1'
  } catch {
    return false
  }
}

export default function SetupWizard() {
  const { t } = useTranslation(['setup', 'common'])
  const [searchParams] = useSearchParams()
  const launchFromTour = useMemo(() => {
    if (searchParams.get('launch') === '2') return true
    try {
      return sessionStorage.getItem('steakos.launchPhase') === '2'
    } catch {
      return false
    }
  }, [searchParams])
  const [step, setStep] = useState(0)
  const [draft, setDraft] = useState(EMPTY)
  const [tiers, setTiers] = useState([])
  const [status, setStatus] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)
  const [setupTokenNeeded, setSetupTokenNeeded] = useState(false)
  const [setupTokenInput, setSetupTokenInput] = useState('')
  /** Inline BTC address feedback on wizard bitcoin step (Task 7620). */
  const [btcAddressError, setBtcAddressError] = useState(null)
  /** Soft (non-blocking) company-name special-char tip (Task 7622). */
  const [companyNameWarn, setCompanyNameWarn] = useState(null)
  /** Soft (non-blocking) mainEmail format tip (Task 7623). */
  const [mainEmailWarn, setMainEmailWarn] = useState(null)
  const [check, setCheck] = useState(null)
  /** 'wizard' | 'celebration' — celebration is post-complete, no further apply */
  const [phase, setPhase] = useState(() => (hasCelebrationFlag() ? 'celebration' : 'wizard'))
  const [hermesPrompt, setHermesPrompt] = useState('')
  const skippedTourStep = useRef(false)

  useEffect(() => {
    if (searchParams.get('launch') === '2') {
      try { sessionStorage.setItem('steakos.launchPhase', '2') } catch { /* private mode */ }
    }
  }, [searchParams])

  useEffect(() => {
    if (!launchFromTour || skippedTourStep.current) return
    skippedTourStep.current = true
    setStep((current) => (current === 0 ? 1 : current))
  }, [launchFromTour])

  // AUTH02 — Admin + CEO passwords + TOTP in wizard
  const [meUser, setMeUser] = useState(null)
  const [adminEnrol, setAdminEnrol] = useState(null)
  const [ceoEnrol, setCeoEnrol] = useState(null)
  const [adminCode, setAdminCode] = useState('')
  const [ceoCode, setCeoCode] = useState('')
  const [adminTotpOk, setAdminTotpOk] = useState(false)
  const [ceoTotpOk, setCeoTotpOk] = useState(false)
  const [adminRecovery, setAdminRecovery] = useState(null)
  const [ceoRecovery, setCeoRecovery] = useState(null)
  const [accountsMsg, setAccountsMsg] = useState(null)
  /** Celebration: user confirms they have auth apps + recovery codes before login. */


  /** OI-NOSTR01 — local relay install/start status on wizard Nostr step */
  const [nostrRelay, setNostrRelay] = useState(null)
  const [nostrRelayBusy, setNostrRelayBusy] = useState(false)
  const [nostrRelayMsg, setNostrRelayMsg] = useState(null)

  // Keep site address in sync while "same as company" is checked
  useEffect(() => {
    if (!draft.siteAddressSameAsCompany) return
    const companyAddr = draft.address || ''
    if (draft.siteAddress === companyAddr) return
    setDraft((prev) =>
      prev.siteAddressSameAsCompany ? { ...prev, siteAddress: companyAddr } : prev,
    )
  }, [draft.siteAddressSameAsCompany, draft.address, draft.siteAddress])

  // Probe local Nostr relay when entering the Nostr step
  useEffect(() => {
    if (phase !== 'wizard' || STEP_IDS[step] !== 'nostr') return
    let cancelled = false
    ;(async () => {
      try {
        const st = await nostrApi.relayStatus()
        if (!cancelled) setNostrRelay(st)
      } catch (e) {
        if (!cancelled) {
          setNostrRelay({ ok: false, reachable: false, detail: e.message || String(e) })
        }
      }
    })()
    return () => {
      cancelled = true
    }
  }, [phase, step])

  const loadGenRef = useRef(0)

  const load = useCallback(async () => {
    const gen = ++loadGenRef.current
    setError(null)
    let lastError = null
    for (let attempt = 0; attempt < 3; attempt++) {
    try {
      const st = await setupApi.status()
      if (gen !== loadGenRef.current) return
      if (!st || typeof st !== 'object' || !('setupComplete' in st)) {
        setError(t('errors.loginAgain', { ns: 'common' }))
        return
      }
      setStatus(st)
      setTiers(st.tiers || [])
      if (st.setupTokenRequired) {
        let saved = ''
        try {
          saved = sessionStorage.getItem('steakos.setupToken') || ''
        } catch {
          saved = ''
        }
        setSetupTokenNeeded(!saved)
      } else {
        setSetupTokenNeeded(false)
      }

      if (st.setupComplete) {
        // Already done: show finale (not step 1 + "Setup already complete" errors)
        markCelebration()
        setPhase('celebration')
        return
      }

      // Drop orphaned finale flags (e.g. pre-fix Finish that rolled back setupComplete).
      clearCelebration()
      setPhase('wizard')
      const open = openMetalCodes(st.tiers || [])
      const d = await setupApi.getDraft()
      if (gen !== loadGenRef.current) return
      if (d?.draft && typeof d.draft === 'object' && Object.keys(d.draft).length) {
        setDraft((prev) => {
          const merged = { ...prev, ...d.draft }
          // Migrate legacy functionalCurrency-only drafts → primaryValueRail
          if (!merged.primaryValueRail && merged.functionalCurrency) {
            const fc = String(merged.functionalCurrency).toUpperCase()
            merged.primaryValueRail =
              fc === 'USD' ? 'USD' : fc === 'BTC' || fc === 'XBT' ? 'BTC' : 'EUR'
          }
          if (!merged.primaryValueRail) merged.primaryValueRail = defaultPrimaryRail()
          merged.functionalCurrency = merged.primaryValueRail
          merged.dualSats = false
          if (merged.siteAddressSameAsCompany == null) {
            const co = (merged.address || '').trim()
            const sa = (merged.siteAddress || '').trim()
            merged.siteAddressSameAsCompany = !sa || sa === co
            if (merged.siteAddressSameAsCompany) merged.siteAddress = merged.address || ''
          }
          // Gate closed metals from tour/stale draft (keep tenant metal if already applied)
          const draftTier = String(merged.templateTier || '').toUpperCase()
          const statusTier = String(st.templateTier || '').toUpperCase()
          const allowClosed =
            previewSilverWizard() || (draftTier && draftTier === statusTier)
          if (draftTier && !open.includes(draftTier) && !allowClosed) {
            merged.templateTier = preferredTemplateFromTour(open)
            merged.enabledFamilies = null
          } else if (!draftTier) {
            merged.templateTier = preferredTemplateFromTour(open)
          }
          const depthBase =
            st.pluginDepth && typeof st.pluginDepth === 'object'
              ? st.pluginDepth
              : defaultPluginDepthForTier(merged.templateTier)
          merged.pluginDepth = {
            ...defaultPluginDepthForTier(merged.templateTier),
            ...depthBase,
            ...(merged.pluginDepth && typeof merged.pluginDepth === 'object'
              ? merged.pluginDepth
              : {}),
          }
          // Pack depth is fixed, not a toggle. Silver stays Advanced. Gold sales is Pro.
          const tierCode = String(merged.templateTier).toUpperCase()
          if (tierCode === 'GOLD') {
            merged.pluginDepth = {
              ...merged.pluginDepth,
              sales: 'PRO',
              finance: 'ADVANCED',
            }
          } else if (tierCode === 'SILVER' || tierCode === 'IRON') {
            merged.pluginDepth = {
              ...merged.pluginDepth,
              sales: 'ADVANCED',
              finance: 'ADVANCED',
            }
          }
          const msgBase =
            st.messaging && typeof st.messaging === 'object'
              ? st.messaging
              : defaultMessagingFlags()
          merged.messaging = {
            ...defaultMessagingFlags(),
            ...msgBase,
            ...(merged.messaging && typeof merged.messaging === 'object'
              ? merged.messaging
              : {}),
          }
          merged.hrPrivacyAcknowledged = !!(
            merged.hrPrivacyAcknowledged || prev.hrPrivacyAcknowledged
          )
          if (st.hermesAgentAi != null && merged.hermesAgentAi == null) {
            merged.hermesAgentAi = !!st.hermesAgentAi
          }
          return merged
        })
      } else {
        setDraft((prev) => {
          const tier = preferredTemplateFromTour(open)
          return {
            ...prev,
            templateTier: tier,
            pluginDepth: st.pluginDepth || defaultPluginDepthForTier(tier),
            messaging: {
              ...defaultMessagingFlags(),
              ...(st.messaging && typeof st.messaging === 'object' ? st.messaging : {}),
            },
            hermesAgentAi: !!st.hermesAgentAi,
          }
        })
      }
      if (typeof d?.draftStep === 'number' && d.draftStep > 0) {
        setStep(Math.min(d.draftStep, STEP_IDS.length - 1))
      }
      return
    } catch (e) {
      if (gen !== loadGenRef.current) return
      if (e?.code === 'UNAUTHORIZED') return
      lastError = e
      await new Promise((resolve) => window.setTimeout(resolve, 400 * (attempt + 1)))
    }
    }
    if (gen === loadGenRef.current) {
      setError(lastError?.message || 'Setup status did not load.')
    }
  }, [t])

  useEffect(() => {
    load()
  }, [load])

  const chosenDesks = useMemo(() => {
    if (Array.isArray(draft.enabledDesks) && draft.enabledDesks.length) {
      const allowed = new Set(defaultDesks(draft.templateTier))
      const kept = draft.enabledDesks.filter((code) => allowed.has(code))
      spineFor(draft.templateTier).forEach((code) => {
        if (!kept.includes(code)) kept.unshift(code)
      })
      return kept
    }
    return defaultDesks(draft.templateTier)
  }, [draft.enabledDesks, draft.templateTier])

  const familiesForTier = useMemo(
    () => familiesFromDesks(chosenDesks),
    [chosenDesks],
  )

  const isSilverPack = useMemo(() => {
    const t = String(draft.templateTier || '').toUpperCase()
    return t === 'SILVER' || t === 'GOLD' || t === 'IRON'
  }, [draft.templateTier])

  /** Full Silver options when metal is Silver (or QA preview while selection closed). */
  const showSilverOptions = isSilverPack || previewSilverWizard()

  const openMetals = useMemo(() => openMetalCodes(tiers), [tiers])

  const pluginDepth = useMemo(
    () => ({
      ...defaultPluginDepthForTier(draft.templateTier),
      ...(draft.pluginDepth && typeof draft.pluginDepth === 'object' ? draft.pluginDepth : {}),
    }),
    [draft.pluginDepth, draft.templateTier],
  )

  const messaging = useMemo(
    () => ({
      ...defaultMessagingFlags(),
      ...(draft.messaging && typeof draft.messaging === 'object' ? draft.messaging : {}),
    }),
    [draft.messaging],
  )

  /** People data (HR) in pack → privacy ack required before finish */
  const needsHrPrivacyAck = useMemo(
    () => familiesForTier.includes('human'),
    [familiesForTier],
  )
  /** Server may already have an ack from a prior run; UI still requires an explicit click each setup. */
  const hrPrivacyAlreadyAcked = !!(status?.privacy?.hrAcknowledged)
  /** Draft-backed so Next/remount/TOTP cannot drop a just-checked ack (stale React state). */
  const hrPrivacyChecked = !!draft.hrPrivacyAcknowledged
  /** Sync flag for Finish click that races setState after checking the box. */
  const hrPrivacyCheckedRef = useRef(hrPrivacyChecked)
  hrPrivacyCheckedRef.current = hrPrivacyChecked

  const patch = (fields) => {
    setDraft((d) => {
      const next = { ...d, ...fields }
      if (fields.templateTier != null) {
        const tier = String(fields.templateTier).toUpperCase()
        next.pluginDepth = defaultPluginDepthForTier(tier)
        // Messaging stays operator choice; keep existing or default off
        if (!next.messaging) next.messaging = defaultMessagingFlags()
      }
      return next
    })
  }

  const patchMessaging = (key, value) => {
    setDraft((d) => ({
      ...d,
      messaging: {
        ...defaultMessagingFlags(),
        ...(d.messaging && typeof d.messaging === 'object' ? d.messaging : {}),
        [key]: value,
      },
    }))
  }

  const buildDraftPayload = (base = draft, extra = {}) => {
    const tier = String(
      (extra.templateTier != null ? extra.templateTier : base.templateTier) || '',
    ).toUpperCase()
    const depth =
      tier === 'GOLD'
        ? { ...pluginDepth, sales: 'PRO', finance: 'ADVANCED' }
        : tier === 'SILVER' || tier === 'IRON'
          ? { ...pluginDepth, sales: 'ADVANCED', finance: 'ADVANCED' }
          : pluginDepth
    return {
      ...base,
      ...extra,
      enabledFamilies: familiesForTier,
      pluginDepth: depth,
      messaging,
    }
  }

  const saveDraft = async (nextStep = step, extra = {}) => {
    await setupApi.saveDraft({
      step: nextStep,
      draft: buildDraftPayload(draft, extra),
    })
  }

  /** Persist people-data ack into the server draft immediately (not only on Next). */
  const setHrPrivacyChecked = (checked) => {
    const value = !!checked
    hrPrivacyCheckedRef.current = value
    patch({ hrPrivacyAcknowledged: value })
    setupApi
      .saveDraft({
        step,
        draft: buildDraftPayload(draft, { hrPrivacyAcknowledged: value }),
      })
      .catch((e) => setError(e.message || String(e)))
  }

  const refreshAccountTotpFlags = useCallback(async () => {
    try {
      const me = await meApi.get()
      setMeUser(me)
    } catch {
      /* non-fatal while loading */
    }
  }, [])

  useEffect(() => {
    const id = STEP_IDS[step]
    if (
      phase === 'wizard' &&
      (id === 'adminAccount' || id === 'adminTotp' || id === 'ceoAccount' || id === 'ceoTotp' || id === 'summary')
    ) {
      refreshAccountTotpFlags()
    }
  }, [step, phase, refreshAccountTotpFlags])

  const adminLoginName = () => (draft.adminUsername || 'admin').trim().toLowerCase()

  const provisionAccounts = async ({ admin = false, ceo = false } = {}) => {
    const adminName = adminLoginName()
    const body = {}
    if (admin) {
      if (!adminName) throw new Error('Admin username required')
      const err = validatePassword(draft.adminPassword)
      if (err) throw new Error(`Admin ${err}`)
      body.adminUsername = adminName
      body.adminPassword = draft.adminPassword
    }
    if (ceo) {
      const ceoName = (draft.ceoUsername || 'ceo').trim().toLowerCase()
      if (!ceoName) throw new Error('CEO username required')
      if (ceoName === adminName) throw new Error('CEO username must be different from the Admin username')
      const ceoPwErr = validatePassword(draft.ceoPassword)
      if (ceoPwErr) throw new Error(`CEO ${ceoPwErr}`)
      body.ceoUsername = ceoName
      body.ceoPassword = draft.ceoPassword
      body.ceoDisplayName = draft.ceoDisplayName || 'CEO'
    }
    const r = await setupApi.provisionAccounts(body)
    if (r.admin?.username) {
      setMeUser({ username: r.admin.username, totpEnabled: !!r.admin.totpEnabled })
    }
    return r
  }

  const beginAdminTotp = async () => {
    setBusy(true)
    setError(null)
    setAccountsMsg(null)
    try {
      if (draft.adminPassword && !validatePassword(draft.adminPassword)) {
        await provisionAccounts({ admin: true })
      }
      const r = await setupApi.totpBegin(adminLoginName())
      if (!r?.secret && !r?.qrDataUrl) {
        throw new Error('Authenticator setup did not return a secret — try again or reload.')
      }
      setAdminEnrol(r)
      setAccountsMsg('Scan the QR (or enter the key) in your authenticator app, then confirm the code.')
    } catch (e) {
      setError(e.message || String(e))
    } finally {
      setBusy(false)
    }
  }

  const confirmAdminTotp = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const r = await setupApi.totpConfirm(adminLoginName(), adminCode.trim())
      setAdminRecovery(r.recoveryCodes || [])
      setAdminEnrol(null)
      setAdminTotpOk(true)
      setAccountsMsg('Admin authenticator enabled — save recovery codes offline.')
    } catch (ex) {
      setError(ex.message || String(ex))
    } finally {
      setBusy(false)
    }
  }

  const beginCeoTotp = async () => {
    setBusy(true)
    setError(null)
    setAccountsMsg(null)
    try {
      if (draft.ceoPassword && !validatePassword(draft.ceoPassword)) {
        await provisionAccounts({
          admin: !!(draft.adminPassword && !validatePassword(draft.adminPassword)),
          ceo: true,
        })
      }
      const username = (draft.ceoUsername || 'ceo').trim().toLowerCase()
      const r = await setupApi.totpBegin(username)
      if (!r?.secret && !r?.qrDataUrl) {
        throw new Error('CEO authenticator setup did not return a secret — try again.')
      }
      setCeoEnrol(r)
      setAccountsMsg('CEO QR ready. Scan with the authenticator app, then confirm the code.')
    } catch (e) {
      setError(e.message || String(e))
    } finally {
      setBusy(false)
    }
  }

  // A previous authenticator must not skip these steps. Open the QR as soon as
  // the operator arrives, then they type the code and the recovery codes appear.
  const adminTotpBooted = useRef(false)
  const ceoTotpBooted = useRef(false)
  useEffect(() => {
    if (phase !== 'wizard' || STEP_IDS[step] !== 'adminTotp') return undefined
    if (adminTotpOk || adminEnrol || adminTotpBooted.current) return undefined
    adminTotpBooted.current = true
    beginAdminTotp()
    return undefined
  }, [step, phase, adminTotpOk, adminEnrol])
  useEffect(() => {
    if (phase !== 'wizard' || STEP_IDS[step] !== 'ceoTotp') return undefined
    if (ceoTotpOk || ceoEnrol || ceoTotpBooted.current) return undefined
    ceoTotpBooted.current = true
    beginCeoTotp()
    return undefined
  }, [step, phase, ceoTotpOk, ceoEnrol])

  const confirmCeoTotp = async (e) => {
    e.preventDefault()
    setBusy(true)
    setError(null)
    try {
      const username = (draft.ceoUsername || 'ceo').trim().toLowerCase()
      const r = await setupApi.totpConfirm(username, ceoCode.trim())
      setCeoRecovery(r.recoveryCodes || [])
      setCeoEnrol(null)
      setCeoTotpOk(true)
      setAccountsMsg('CEO authenticator enabled — save recovery codes offline.')
    } catch (ex) {
      setError(ex.message || String(ex))
    } finally {
      setBusy(false)
    }
  }

  const goNext = async () => {
    if (STEP_IDS[step] === 'bitcoin') {
      const lvl = draft.btcIntegrationLevel || 'DEFERRED'
      if (lvl === 'SINGLE_ADDRESS') {
        const v = validateBtcReceiveAddress(draft.btcReceiveAddress)
        if (!v.ok) {
          const msg =
            v.code === 'empty'
              ? t('bitcoin.addressRequired', {
                  defaultValue: v.message,
                })
              : v.code === 'seed'
                ? t('bitcoin.addressSeedRejected', {
                    defaultValue: v.message,
                  })
                : t('bitcoin.addressInvalid', {
                    defaultValue: v.message,
                  })
          setBtcAddressError(msg)
          setError(msg)
          return
        }
        setBtcAddressError(null)
      }
      if (
        lvl === 'BTCPAY' &&
        (!draft.btcpayBaseUrl?.trim() || !draft.btcpayStoreId?.trim() || !draft.btcpayApiKey?.trim())
      ) {
        setError(
          t('bitcoin.btcpayRequired', {
            defaultValue: 'Level 3 requires BTCPay base URL, store ID, and API key.',
          }),
        )
        return
      }
    }
    if (STEP_IDS[step] === 'nostr') {
      const npub = (draft.nostrOperatorNpub || '').trim()
      if (npub) {
        const lower = npub.toLowerCase()
        if (lower.startsWith('nsec') || lower.includes('nsec1')) {
          setError(
            t('nostr.nsecRejected', {
              defaultValue: 'Never paste a secret key (nsec). Public npub only, or leave blank.',
            }),
          )
          return
        }
        if (!lower.startsWith('npub1') && !/^[0-9a-fA-F]{64}$/.test(npub)) {
          setError(
            t('nostr.npubInvalid', {
              defaultValue: 'Operator public id must be npub1… or 64-char hex (or leave blank).',
            }),
          )
          return
        }
      }
      const relay = (draft.nostrRelayUrl || '').trim()
      if (relay && !relay.startsWith('ws://') && !relay.startsWith('wss://')) {
        setError(
          t('nostr.relayInvalid', {
            defaultValue: 'Relay URL must start with ws:// or wss://.',
          }),
        )
        return
      }
    }
    setBusy(true)
    setError(null)
    try {
      if (STEP_IDS[step] === 'adminAccount') {
        await provisionAccounts({ admin: true })
      }
      if (STEP_IDS[step] === 'adminTotp' && !adminTotpOk) {
        const msg = 'Finish the Admin authenticator on this step before continuing.'
        setAccountsMsg(msg)
        setError(msg)
        return
      }
      if (STEP_IDS[step] === 'ceoAccount') {
        await provisionAccounts({ admin: true, ceo: true })
      }
      if (STEP_IDS[step] === 'ceoTotp' && !ceoTotpOk) {
        const msg = 'Finish the CEO authenticator on this step before continuing.'
        setAccountsMsg(msg)
        setError(msg)
        return
      }
      // Level ≥ 1 → auto-install + start local nostr-rs-relay (project-local)
      if (STEP_IDS[step] === 'nostr') {
        const lvl = draft.nostrIntegrationLevel || 'DEFERRED'
        if (lvl === 'LOGIN_AUDIT' || lvl === 'LOGIN_AUDIT_NOTIFY') {
          setNostrRelayBusy(true)
          setNostrRelayMsg(
            t('nostr.relayEnsuring', {
              defaultValue: 'Installing/starting local Nostr relay (may take a minute if building)…',
            }),
          )
          try {
            const ensured = await nostrApi.relayEnsure()
            setNostrRelay(ensured)
            if (!ensured?.reachable && !ensured?.ok) {
              setNostrRelayMsg(
                ensured?.error ||
                  t('nostr.relayEnsureWarn', {
                    defaultValue:
                      'Relay not reachable yet. You can continue and finish under System → Integrations, or go Back and retry.',
                  }),
              )
              // Soft: allow continue with warning (don’t brick setup)
            } else {
              setNostrRelayMsg(
                t('nostr.relayReady', {
                  defaultValue: 'Local Nostr relay is reachable on loopback.',
                }),
              )
            }
          } catch (ex) {
            setNostrRelayMsg(ex.message || String(ex))
            // Soft continue
          } finally {
            setNostrRelayBusy(false)
          }
        }
      }
      const next = Math.min(step + 1, STEP_IDS.length - 1)
      await saveDraft(next)
      setStep(next)
    } catch (e) {
      setError(e.message || String(e))
    } finally {
      setBusy(false)
    }
  }

  const goBack = () => {
    if (step <= 1 && launchFromTour) {
      window.location.assign('/tour/index.html')
      return
    }
    setStep((s) => Math.max(0, s - 1))
  }

  /**
   * Apply + complete, then stay on a celebration screen.
   * Do NOT navigate to /dashboard here — SetupGate still thinks setup is incomplete
   * until a full reload or status re-fetch, which caused the step-1 flicker loop.
   */
  const finish = async () => {
    const showErr = (msg) => {
      setError(msg)
      try {
        window.scrollTo({ top: 0, behavior: 'smooth' })
      } catch {
        /* ignore */
      }
    }
    setError(null)
    if (!draft.companyName?.trim()) {
      showErr('Company name is required before finishing.')
      return
    }
    // Always read live TOTP flags (React state can be stale after HMR / remount)
    try {
      const flags = await setupApi.accountStatus(
        (draft.ceoUsername || 'ceo').trim(),
        adminLoginName(),
      )
      const adminOk = !!flags?.admin?.totpEnabled
      const ceoOk = !!flags?.ceo?.totpEnabled
      setAdminTotpOk(adminOk)
      setCeoTotpOk(ceoOk)
      if (flags?.admin?.username) {
        setMeUser({ username: flags.admin.username, totpEnabled: adminOk })
      }
      if (!adminOk || !ceoOk) {
        showErr(
          'Finish the Admin authenticator step and the CEO authenticator step before Finish.',
        )
        return
      }
    } catch (e) {
      showErr(
        e?.code === 'TOTP_REQUIRED'
          ? 'Session needs an authenticator code. Open /totp, enter a code, then return here and Finish again.'
          : e.message || String(e),
      )
      return
    }
    if (needsHrPrivacyAck && !hrPrivacyCheckedRef.current && !draft.hrPrivacyAcknowledged) {
      showErr(
        t('privacy.required', {
          defaultValue:
            'Acknowledge privacy duties before enabling people (HR) data on this instance.',
        }),
      )
      return
    }

    setBusy(true)
    try {
      if (needsHrPrivacyAck) {
        // Ensure draft carries the ack before apply (Finish may race checkbox setState).
        if (!draft.hrPrivacyAcknowledged) {
          await saveDraft(step, { hrPrivacyAcknowledged: true })
          patch({ hrPrivacyAcknowledged: true })
        }
        const ack = await setupApi.privacyHrAck({})
        setStatus(ack?.status || status)
      }
      // Only apply metals that are open for selection. Preview cannot escalate a closed metal.
      const applyTier = openMetals.includes(String(draft.templateTier || '').toUpperCase())
        ? draft.templateTier
        : preferredTemplateFromTour(openMetals)
      const applyTierUpper = String(applyTier || '').toUpperCase()
      const applyDepth =
        applyTierUpper === 'GOLD'
          ? { sales: 'PRO', finance: 'ADVANCED' }
          : applyTierUpper === 'SILVER' || applyTierUpper === 'IRON'
            ? { sales: 'ADVANCED', finance: 'ADVANCED' }
            : defaultPluginDepthForTier(applyTier)
      const applied = await setupApi.apply({
        ...draft,
        templateTier: applyTier,
        enabledDesks: chosenDesks,
        enabledFamilies: familiesFromDesks(chosenDesks),
        pluginDepth: applyDepth,
        messaging,
        hermesAgentAi: !!draft.hermesAgentAi,
        seedKnowledgeTaxonomy: !!draft.seedKnowledgeTaxonomy,
        knowledgeTaxonomy: draft.seedKnowledgeTaxonomy
          ? knowledgeTaxonomyTree({
              tier: applyTier,
              desks: chosenDesks,
              hermesAgentAi: !!draft.hermesAgentAi,
              t,
            })
          : [],
        seedCoa: draft.seedCoa,
        accountingMode: draft.accountingMode || 'CASH',
      })
      if (applied?.result?.hermes?.prompt) setHermesPrompt(applied.result.hermes.prompt)
      const report = await setupApi.check()
      setCheck(report)
      const done = await setupApi.complete({ seedDemo: draft.seedDemo !== false })
      if (!done?.status?.setupComplete) {
        showErr(
          t('errors.completeNotPersisted', {
            ns: 'setup',
            defaultValue:
              'Server accepted Finish but setupComplete is still false. Try Finish again, or check API logs.',
          }),
        )
        return
      }
      // Invalidate in-flight load() so a stale incomplete status cannot bounce to Review.
      loadGenRef.current += 1
      markCelebration()
      setPhase('celebration')
      setStatus(done.status)
    } catch (e) {
      const msg = e.message || String(e)
      // Only treat genuine "already complete" as success (not "completing" / incomplete).
      if (/already complete/i.test(msg) || e?.code === 'SETUP_COMPLETE') {
        try {
          const st = await setupApi.status()
          if (st?.setupComplete) {
            loadGenRef.current += 1
            markCelebration()
            setPhase('celebration')
            setStatus(st)
            setError(null)
            return
          }
        } catch {
          /* fall through */
        }
      }
      showErr(msg)
    } finally {
      setBusy(false)
    }
  }

  /** Leave setup for login → app (full navigation remounts SetupGate with complete=true). */
  const launchSystem = () => {
    clearCelebration()
    // Prefer SPA entry; session cookie usually still valid → lands in shell after login redirect
    window.location.assign('/login/auth')
  }

  if (phase === 'celebration') {
    const company = draft.companyName || status?.companyName || ''
    return (
      <div className="setup-wizard setup-wizard--finale">
        <header className="setup-header">
          <div className="setup-brand">
            <img src="/logo_small.png" alt="" className="setup-brand-logo" width={36} height={36} aria-hidden="true" />
            <span>{t('brand')}</span>
          </div>
          <div className="setup-meta">{t('celebration.meta')}</div>
          <div className="setup-progress">
            <div className="setup-progress-bar" style={{ width: '100%' }} />
          </div>
        </header>

        <main className="setup-main">
          <section className="setup-card setup-finale">
            <div className="setup-finale-art">
              <img
                src="/setup/bbq.jpg"
                alt=""
                className="setup-finale-img"
              />
            </div>
            <p className="setup-finale-eyebrow">{t('celebration.eyebrow')}</p>
            <h1>{t('celebration.title')}</h1>
            <p className="setup-finale-lead">{t('celebration.lead')}</p>
            {company ? (
              <p className="setup-finale-company">
                {t('celebration.forCompany', { name: company })}
              </p>
            ) : null}
            <p>
              {t('celebration.body', {
                defaultValue: 'Sign in with the Admin or CEO username and password you chose.',
              })}
            </p>
            <div className="setup-finale-creds">
              <div className="setup-finale-creds-title">{t('celebration.credsTitle')}</div>
              <dl className="setup-summary">
                <dt>Admin</dt>
                <dd className="mono">{draft.adminUsername || meUser?.username || 'admin'}</dd>
                <dt>CEO</dt>
                <dd className="mono">{draft.ceoUsername || 'ceo'}</dd>
              </dl>
            </div>

            {hermesPrompt ? (
              <div style={{ textAlign: 'left', marginTop: '1rem' }}>
                <p>
                  Paste this into Hermes on this machine, or on another machine that can reach steakOS.
                  The token is shown once.
                </p>
                <textarea readOnly className="mono" value={hermesPrompt} rows={12} style={{ width: '100%' }} />
              </div>
            ) : null}
            <p className="setup-finale-cta-copy">
              {t('celebration.ctaCopy', { defaultValue: 'Fire up the grill.' })}
            </p>
            <button type="button" className="btn btn-primary setup-finale-btn" onClick={launchSystem}>
              {t('celebration.cta')}
            </button>
          </section>
        </main>
      </div>
    )
  }

  const progress = ((step + 1) / STEP_IDS.length) * 100

  return (
    <div className="setup-wizard">
      <header className="setup-header">
        <div className="setup-brand">
          <img src="/logo_small.png" alt="" className="setup-brand-logo" width={36} height={36} aria-hidden="true" />
          <span>{t('brand')}</span>
        </div>
        <div className="setup-meta">
          {t('launch.phase2', { defaultValue: 'Phase 2 of 2 · Configuration' })}
          {' · '}
          {t('launch.section', { defaultValue: 'Section' })} {step + 1}/{STEP_IDS.length}
          {' · '}
          {t(`steps.${STEP_IDS[step]}`)}
          {' • '}
          {t('launch.page', { defaultValue: 'Page' })} 1 {t('launch.of', { defaultValue: 'of' })} 1
        </div>
        <div className="setup-progress">
          <div className="setup-progress-bar" style={{ width: `${progress}%` }} />
        </div>
      </header>

      <main className="setup-main">
        {error && <div className="setup-error">{error}</div>}

        {setupTokenNeeded && (
          <section className="setup-card">
            <h1>Setup token</h1>
            <p>
              Paste the token from the file <code>run/setup-token</code> on this server. The
              installer prints that path. The token stays in this browser tab.
            </p>
            <label>
              Token
              <input
                value={setupTokenInput}
                autoComplete="off"
                onChange={(e) => setSetupTokenInput(e.target.value)}
              />
            </label>
            <button
              type="button"
              className="btn btn-primary"
              style={{ marginTop: 12 }}
              onClick={() => {
                const token = setupTokenInput.trim()
                if (!token) return
                try {
                  sessionStorage.setItem('steakos.setupToken', token)
                } catch {
                  /* ignore */
                }
                setSetupTokenNeeded(false)
              }}
            >
              Save token
            </button>
          </section>
        )}

        {step === 0 && (
          <section className="setup-card">
            <h1>{t('tour.title')}</h1>
            <p>{t('tour.body')}</p>
            <p className="setup-tip">{t('tour.tip')}</p>
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', marginTop: 12 }}>
              <a className="btn btn-primary" href="/tour/index.html">
                {t('tour.open')}
              </a>
              <button type="button" className="btn" onClick={() => setStep(1)}>
                {t('tour.skip', { defaultValue: 'Continue to company setup' })}
              </button>
            </div>
          </section>
        )}

        {step === 1 && (
          <section className="setup-card">
            <h1>{t('company.title')}</h1>
            <p>{t('company.blurb')}</p>
            <label>
              {t('company.name')}
              <input
                value={draft.companyName}
                onChange={(e) => {
                  const value = e.target.value
                  patch({ companyName: value })
                  const w = companyNameSpecialCharWarn(value)
                  if (!w.warn) {
                    setCompanyNameWarn(null)
                    return
                  }
                  const msg =
                    w.code === 'html'
                      ? t('company.nameWarnHtml', { defaultValue: w.message })
                      : w.code === 'control'
                        ? t('company.nameWarnControl', { defaultValue: w.message })
                        : t('company.nameWarnUnusual', { defaultValue: w.message })
                  setCompanyNameWarn(msg)
                }}
                placeholder={t('ph.companyExample', { ns: 'common' })}
              />
            </label>
            {companyNameWarn && (
              <p className="setup-tip" style={{ color: 'var(--warning, #9a6700)', marginTop: 6 }}>
                {companyNameWarn}
              </p>
            )}
            <label>
              {t('company.legalForm')}
              <select value={draft.legalForm} onChange={(e) => patch({ legalForm: e.target.value })}>
                <optgroup label={t('company.legalGroupDach', { defaultValue: 'DACH (DE · AT · CH)' })}>
                  <option value="SOLE">{t('company.sole')}</option>
                  <option value="EK">{t('company.ek')}</option>
                  <option value="GBR">{t('company.gbr')}</option>
                  <option value="UG">{t('company.ug')}</option>
                  <option value="GMBH">{t('company.gmbh')}</option>
                  <option value="GMBH_CO_KG">{t('company.gmbhCoKg')}</option>
                  <option value="AG">{t('company.ag')}</option>
                  <option value="KG">{t('company.kg')}</option>
                  <option value="OHG">{t('company.ohg')}</option>
                  <option value="OG">{t('company.og')}</option>
                  <option value="KLG">{t('company.klg')}</option>
                  <option value="EG">{t('company.eg')}</option>
                </optgroup>
                <optgroup label={t('company.legalGroupUs', { defaultValue: 'United States' })}>
                  <option value="SOLE_US">{t('company.soleUs')}</option>
                  <option value="LLC">{t('company.llc')}</option>
                  <option value="PLLC">{t('company.pllc')}</option>
                  <option value="CORP">{t('company.corp')}</option>
                  <option value="SCORP">{t('company.scorp')}</option>
                  <option value="LLP">{t('company.llp')}</option>
                  <option value="LP">{t('company.lp')}</option>
                  <option value="PARTNERSHIP">{t('company.partnership')}</option>
                  <option value="NONPROFIT">{t('company.nonprofit')}</option>
                </optgroup>
                <optgroup label={t('company.legalGroupOther', { defaultValue: 'Other' })}>
                  <option value="SA">{t('company.sa')}</option>
                  <option value="OTHER">{t('company.other')}</option>
                </optgroup>
              </select>
            </label>
            <label>
              {t('company.country')}
              <input
                value={draft.countryCode}
                onChange={(e) => patch({ countryCode: e.target.value })}
                maxLength={8}
              />
            </label>
            <label>
              {t('company.taxId')}
              <input value={draft.taxId} onChange={(e) => patch({ taxId: e.target.value })} />
            </label>
            <label>
              {t('company.taxRegime', { defaultValue: 'Tax regime' })}
              <select
                value={
                  draft.taxRegime ||
                  (String(draft.countryCode || '').toUpperCase() === 'AT'
                    ? 'AT_VAT'
                    : String(draft.countryCode || '').toUpperCase() === 'US'
                      ? 'US_SALES'
                      : String(draft.countryCode || '').toUpperCase() === 'DE'
                        ? 'DE_VAT'
                        : 'NONE')
                }
                onChange={(e) => patch({ taxRegime: e.target.value })}
              >
                <option value="DE_VAT">{t('company.taxRegimeDe', { defaultValue: 'Germany VAT' })}</option>
                <option value="AT_VAT">{t('company.taxRegimeAt', { defaultValue: 'Austria VAT' })}</option>
                <option value="US_SALES">{t('company.taxRegimeUs', { defaultValue: 'US sales tax (stub)' })}</option>
                <option value="DE_SMALL_BUSINESS">{t('company.taxRegimeKlein', { defaultValue: 'Kleinunternehmer / small business (no VAT)' })}</option>
                <option value="NONE">{t('company.taxRegimeNone', { defaultValue: 'None / not registered' })}</option>
              </select>
            </label>
            <p className="setup-tip muted">
              {t('company.taxRegimeHelp', {
                defaultValue: 'Seeded from country. Operator owns rates — not legal advice (OI-F23).',
              })}
            </p>
            <label>
              {t('company.primaryRail')}
              <select
                value={draft.primaryValueRail || 'EUR'}
                onChange={(e) => {
                  const rail = e.target.value
                  patch({
                    primaryValueRail: rail,
                    functionalCurrency: rail,
                    dualSats: false,
                  })
                }}
              >
                <option value="EUR">{t('company.railEur')}</option>
                <option value="USD">{t('company.railUsd')}</option>
                <option value="BTC">{t('company.railBtc')}</option>
              </select>
            </label>
            <p className="setup-tip">{t('company.primaryRailHelp')}</p>
            <p className="setup-tip muted">{t('company.moneyHintNote')}</p>
            {draft.primaryValueRail === 'BTC' && (
              <>
                <label>
                  {t('company.bitcoinUnit')}
                  <select
                    value={draft.bitcoinDisplayUnit || 'SATS'}
                    onChange={(e) => patch({ bitcoinDisplayUnit: e.target.value })}
                  >
                    <option value="SATS">{t('company.unitSats')}</option>
                    <option value="BTC">{t('company.unitBtc')}</option>
                  </select>
                </label>
                <label>
                  {t('company.displayFiat')}
                  <select
                    value={draft.displayFiat || 'EUR'}
                    onChange={(e) => patch({ displayFiat: e.target.value })}
                  >
                    <option value="EUR">EUR</option>
                    <option value="USD">USD</option>
                  </select>
                </label>
                <p className="setup-tip">{t('company.btcRailHelp')}</p>
              </>
            )}
            <label>
              {t('company.address')}
              <textarea
                value={draft.address}
                onChange={(e) => patch({ address: e.target.value })}
                rows={3}
              />
            </label>
            <label>
              {t('company.website', { defaultValue: 'Website' })}
              <input
                type="text"
                inputMode="url"
                autoComplete="url"
                placeholder={t('company.websitePh', {
                  defaultValue: 'https://example.com',
                })}
                value={draft.website || ''}
                onChange={(e) => patch({ website: e.target.value })}
              />
            </label>
            <label>
              {t('company.mainEmail', { defaultValue: 'Main email' })}
              <input
                type="text"
                inputMode="email"
                autoComplete="email"
                placeholder={t('company.mainEmailPh', {
                  defaultValue: 'hello@example.com',
                })}
                value={draft.mainEmail || ''}
                onChange={(e) => {
                  const value = e.target.value
                  patch({ mainEmail: value })
                  const w = mainEmailFormatWarn(value)
                  setMainEmailWarn(
                    w.warn
                      ? t('company.mainEmailWarn', { defaultValue: w.message })
                      : null,
                  )
                }}
              />
            </label>
            {mainEmailWarn && (
              <p className="setup-tip" style={{ color: 'var(--warning, #9a6700)', marginTop: 6 }}>
                {mainEmailWarn}
              </p>
            )}
            <p className="setup-tip">
              {t('company.websiteEmailHelp', {
                defaultValue:
                  'Public company site and primary contact email (invoices, letterhead). Optional — not your login email.',
              })}
            </p>
          </section>
        )}

        {step === 2 && (
          <section className="setup-card">
            <h1>{t('site.title')}</h1>
            <p>{t('site.blurb')}</p>
            <label>
              {t('site.name')}
              <input value={draft.siteName} onChange={(e) => patch({ siteName: e.target.value })} />
            </label>
            <label>
              {t('site.type')}
              <select value={draft.siteType} onChange={(e) => patch({ siteType: e.target.value })}>
                <option value="HQ">{t('site.hq')}</option>
                <option value="WAREHOUSE">{t('site.warehouse')}</option>
                <option value="SALES">{t('site.sales')}</option>
                <option value="SERVICE">{t('site.service')}</option>
                <option value="OTHER">{t('site.other')}</option>
              </select>
            </label>
            <label className="setup-check" style={{ display: 'flex', alignItems: 'flex-start', gap: 8 }}>
              <input
                type="checkbox"
                checked={!!draft.siteAddressSameAsCompany}
                onChange={(e) => {
                  const on = e.target.checked
                  if (on) {
                    patch({
                      siteAddressSameAsCompany: true,
                      siteAddress: draft.address || '',
                    })
                  } else {
                    patch({ siteAddressSameAsCompany: false })
                  }
                }}
              />
              <span>
                {t('site.sameAsCompany', {
                  defaultValue: 'Use the same address as the company',
                })}
              </span>
            </label>
            <label>
              {t('site.address')}
              <textarea
                value={draft.siteAddress}
                onChange={(e) =>
                  patch({ siteAddressSameAsCompany: false, siteAddress: e.target.value })
                }
                rows={2}
                disabled={!!draft.siteAddressSameAsCompany}
                placeholder={
                  draft.siteAddressSameAsCompany
                    ? t('site.sameAsCompanyHint', {
                        defaultValue: 'Copied from company registered address',
                      })
                    : undefined
                }
              />
            </label>
            {draft.siteAddressSameAsCompany && !draft.address?.trim() && (
              <p className="muted" style={{ fontSize: '0.85rem' }}>
                {t('site.sameAsCompanyEmpty', {
                  defaultValue:
                    'Company address is empty — go back to the company step to fill it, or uncheck and enter a site address here.',
                })}
              </p>
            )}
          </section>
        )}

        {step === 3 && (
          <section className="setup-card">
            <h1>{t('banking.title')}</h1>
            <p>{t('banking.blurb')}</p>
            {(() => {
              const cc = (draft.countryCode || '').toUpperCase()
              const scheme =
                draft.paymentScheme ||
                (cc === 'US' || cc === 'USA' ? 'ACH' : 'SEPA')
              return (
                <>
                  <label>
                    {t('banking.scheme', { defaultValue: 'Payment scheme' })}
                    <select
                      value={scheme}
                      onChange={(e) => patch({ paymentScheme: e.target.value })}
                    >
                      <option value="SEPA">
                        {t('banking.schemeSepa', {
                          defaultValue: 'SEPA (Europe — IBAN / BIC)',
                        })}
                      </option>
                      <option value="ACH">
                        {t('banking.schemeAch', {
                          defaultValue: 'ACH (United States — routing / account)',
                        })}
                      </option>
                    </select>
                  </label>
                  <label>
                    {t('banking.label')}
                    <input
                      value={draft.bankName}
                      onChange={(e) => patch({ bankName: e.target.value })}
                      placeholder={t('ph.primaryBank', { ns: 'common' })}
                    />
                  </label>
                  {scheme === 'ACH' ? (
                    <>
                      <label>
                        {t('banking.branch', { defaultValue: 'Branch' })}
                        <input
                          value={draft.branchName}
                          onChange={(e) => patch({ branchName: e.target.value })}
                          placeholder={t('banking.branchPh', {
                            defaultValue: 'Branch name or number (optional)',
                          })}
                        />
                      </label>
                      <label>
                        {t('banking.accountNumber', { defaultValue: 'Account number' })}
                        <input
                          value={draft.accountNumber}
                          onChange={(e) => patch({ accountNumber: e.target.value })}
                          autoComplete="off"
                        />
                      </label>
                      <label>
                        {t('banking.routingNumber', { defaultValue: 'Routing number' })}
                        <input
                          value={draft.routingNumber}
                          onChange={(e) => patch({ routingNumber: e.target.value })}
                          inputMode="numeric"
                          autoComplete="off"
                          placeholder="9 digits"
                        />
                      </label>
                    </>
                  ) : (
                    <>
                      <label>
                        {t('banking.iban')}
                        <input
                          value={draft.iban}
                          onChange={(e) => patch({ iban: e.target.value })}
                        />
                      </label>
                      <label>
                        {t('banking.bic')}
                        <input
                          value={draft.bic}
                          onChange={(e) => patch({ bic: e.target.value })}
                        />
                      </label>
                    </>
                  )}
                </>
              )
            })()}
          </section>
        )}

        {step === 4 && (
          <section className="setup-card">
            <h1>{t('bitcoin.title', { defaultValue: 'Bitcoin receive' })}</h1>
            <p>
              {t('bitcoin.blurb', {
                defaultValue:
                  'How this company receives Bitcoin in steakOS. Separate from primary value rail (books currency). steakOS does not custody keys.',
              })}
            </p>
            <fieldset className="setup-tier-grid" style={{ border: 'none', padding: 0, margin: 0 }}>
              {[
                {
                  code: 'DEFERRED',
                  title: t('bitcoin.level1Title', { defaultValue: 'Level 1 — Not now' }),
                  body: t('bitcoin.level1Body', {
                    defaultValue:
                      'No live Bitcoin receive yet. Mock settle only. You can still book on a BTC primary rail. Basic literacy nudge.',
                  }),
                },
                {
                  code: 'SINGLE_ADDRESS',
                  title: t('bitcoin.level2Title', { defaultValue: 'Level 2 — Single address' }),
                  body: t('bitcoin.level2Body', {
                    defaultValue:
                      'Occasional on-chain payments to one software-wallet address. Manual mark paid. Not Lightning / merchant-grade.',
                  }),
                },
                {
                  code: 'BTCPAY',
                  title: t('bitcoin.level3Title', { defaultValue: 'Level 3 — BTCPay Server (experimental)' }),
                  body: t('bitcoin.level3Body', {
                    defaultValue:
                      'Operator-run BTCPay (Lightning + on-chain). Enter connection fields here; probe and enable live under Finance → Payments.',
                  }),
                },
              ].map((opt) => (
                <button
                  key={opt.code}
                  type="button"
                  className={`setup-tier${draft.btcIntegrationLevel === opt.code ? ' is-selected' : ''}`}
                  onClick={() => {
                    patch({ btcIntegrationLevel: opt.code })
                    if (opt.code !== 'SINGLE_ADDRESS') setBtcAddressError(null)
                  }}
                >
                  <strong>{opt.title}</strong>
                  <span>{opt.body}</span>
                </button>
              ))}
            </fieldset>

            {draft.btcIntegrationLevel === 'SINGLE_ADDRESS' && (
              <div style={{ marginTop: '1rem' }}>
                <p className="setup-tip" style={{ color: 'var(--warning, #9a6700)' }}>
                  {t('bitcoin.level2Warn', {
                    defaultValue:
                      'Security notice: single-address receive is for occasional payments only. Never paste a seed or xprv. Plan to upgrade to BTCPay for regular Lightning / on-chain.',
                  })}
                </p>
                <label>
                  {t('bitcoin.receiveAddress', { defaultValue: 'Bitcoin receive address *' })}
                  <input
                    value={draft.btcReceiveAddress}
                    onChange={(e) => {
                      const value = e.target.value
                      patch({ btcReceiveAddress: value })
                      // Validate as soon as the operator enters an address (step 5 / bitcoin).
                      const trimmed = value.trim()
                      if (!trimmed) {
                        setBtcAddressError(null)
                        return
                      }
                      const v = validateBtcReceiveAddress(value)
                      if (v.ok) {
                        setBtcAddressError(null)
                        setError(null)
                      } else {
                        const msg =
                          v.code === 'seed'
                            ? t('bitcoin.addressSeedRejected', { defaultValue: v.message })
                            : t('bitcoin.addressInvalid', { defaultValue: v.message })
                        setBtcAddressError(msg)
                      }
                    }}
                    onBlur={() => {
                      if ((draft.btcIntegrationLevel || 'DEFERRED') !== 'SINGLE_ADDRESS') return
                      const v = validateBtcReceiveAddress(draft.btcReceiveAddress)
                      if (!v.ok) {
                        const msg =
                          v.code === 'empty'
                            ? t('bitcoin.addressRequired', { defaultValue: v.message })
                            : v.code === 'seed'
                              ? t('bitcoin.addressSeedRejected', { defaultValue: v.message })
                              : t('bitcoin.addressInvalid', { defaultValue: v.message })
                        setBtcAddressError(msg)
                      } else {
                        setBtcAddressError(null)
                      }
                    }}
                    placeholder="bc1…"
                    autoComplete="off"
                    spellCheck={false}
                    aria-invalid={btcAddressError ? 'true' : undefined}
                  />
                </label>
                {btcAddressError && (
                  <p className="setup-tip" style={{ color: 'var(--danger, #b42318)', marginTop: 6 }}>
                    {btcAddressError}
                  </p>
                )}
                <label>
                  {t('bitcoin.receiveLabel', { defaultValue: 'Address label (optional)' })}
                  <input
                    value={draft.btcReceiveAddressLabel}
                    onChange={(e) => patch({ btcReceiveAddressLabel: e.target.value })}
                    placeholder={t('bitcoin.receiveLabelPh', {
                      defaultValue: 'e.g. steakOS receive',
                    })}
                  />
                </label>
              </div>
            )}

            {draft.btcIntegrationLevel === 'BTCPAY' && (
              <div className="form-grid" style={{ marginTop: '1rem' }}>
                <label>
                  {t('bitcoin.btcpayBaseUrl', { defaultValue: 'BTCPay base URL *' })}
                  <input
                    value={draft.btcpayBaseUrl}
                    onChange={(e) => patch({ btcpayBaseUrl: e.target.value })}
                    placeholder="https://pay.example.com"
                    autoComplete="off"
                  />
                </label>
                <label>
                  {t('bitcoin.btcpayStoreId', { defaultValue: 'Store ID *' })}
                  <input
                    value={draft.btcpayStoreId}
                    onChange={(e) => patch({ btcpayStoreId: e.target.value })}
                    autoComplete="off"
                  />
                </label>
                <label>
                  {t('bitcoin.btcpayDefaultCurrency', { defaultValue: 'Default currency' })}
                  <input
                    value={draft.btcpayDefaultCurrency || 'EUR'}
                    onChange={(e) => patch({ btcpayDefaultCurrency: e.target.value })}
                  />
                </label>
                <label>
                  {t('bitcoin.btcpayApiKey', { defaultValue: 'API key *' })}
                  <input
                    type="password"
                    value={draft.btcpayApiKey}
                    onChange={(e) => patch({ btcpayApiKey: e.target.value })}
                    autoComplete="new-password"
                  />
                </label>
                <label>
                  {t('bitcoin.btcpayWebhookSecret', { defaultValue: 'Webhook secret' })}
                  <input
                    type="password"
                    value={draft.btcpayWebhookSecret}
                    onChange={(e) => patch({ btcpayWebhookSecret: e.target.value })}
                    autoComplete="new-password"
                  />
                </label>
                <p className="muted" style={{ fontSize: '0.85rem' }}>
                  {t('bitcoin.level3Hint', {
                    defaultValue:
                      'Secrets are stored encrypted. Enable live after Probe under Finance → Payments.',
                  })}
                </p>
              </div>
            )}

            {draft.primaryValueRail === 'BTC' && draft.btcIntegrationLevel === 'DEFERRED' && (
              <p className="muted" style={{ fontSize: '0.85rem', marginTop: '0.75rem' }}>
                {t('bitcoin.railVsReceive', {
                  defaultValue:
                    'Your books use Bitcoin as primary rail; receive stays deferred (mock settle) until you upgrade the integration level.',
                })}
              </p>
            )}
          </section>
        )}

        {STEP_IDS[step] === 'nostr' && (
          <section className="setup-card">
            <h1>{t('nostr.title', { defaultValue: 'Nostr' })}</h1>
            <p>
              {t('nostr.blurb', {
                defaultValue:
                  'Company Nostr level (relay / audit) is configured here. Signing in with Alby is per person: after setup, each user links their extension under Security while signed in with password. Never paste a secret key (nsec).',
              })}
            </p>
            <NostrIdentityPanel
              draft={draft}
              patch={patch}
              t={t}
              onDetectLinked={async () => {
                try {
                  const hint = await nostrApi.identity()
                  if (hint?.linkedNpub) {
                    patch({ nostrOperatorNpub: hint.linkedNpub })
                  }
                  return hint
                } catch {
                  return null
                }
              }}
            />
            <div className="setup-tier-grid" style={{ marginTop: 16 }}>
              {[
                {
                  code: 'DEFERRED',
                  title: t('nostr.level0Title', { defaultValue: 'Level 1 — Not now' }),
                  body: t('nostr.level0Body', {
                    defaultValue:
                      'Skip company publish. People can still link Alby under Security for extension login. Local relay may stay idle.',
                  }),
                },
                {
                  code: 'LOGIN_AUDIT',
                  title: t('nostr.level1Title', { defaultValue: 'Level 2 — Login + private audit' }),
                  body: t('nostr.level1Body', {
                    defaultValue:
                      'Publish selected audit events to the private local relay (LIVE only). DEMO stays mock-safe. Each person still links Alby under Security for their own login.',
                  }),
                },
                {
                  code: 'LOGIN_AUDIT_NOTIFY',
                  title: t('nostr.level2Title', {
                    defaultValue: 'Level 3 — Login + audit + notify',
                  }),
                  body: t('nostr.level2Body', {
                    defaultValue:
                      'Adds in-app Nostr notifications later (giftwrap). Partner DMs are out of wizard v1.',
                  }),
                },
              ].map((opt) => (
                <button
                  key={opt.code}
                  type="button"
                  className={`setup-tier${draft.nostrIntegrationLevel === opt.code ? ' is-selected' : ''}`}
                  onClick={() => patch({ nostrIntegrationLevel: opt.code })}
                >
                  <strong>{opt.title}</strong>
                  <span>{opt.body}</span>
                </button>
              ))}
            </div>
            <div
              className="setup-tip"
              style={{
                marginTop: 16,
                padding: '10px 12px',
                borderRadius: 8,
                border: '1px solid var(--border, #d4c8b8)',
                background: nostrRelay?.reachable ? 'rgba(47,107,79,0.08)' : 'rgba(196,92,38,0.06)',
              }}
            >
              <strong>
                {t('nostr.relayStatusTitle', { defaultValue: 'Local Nostr relay' })}
              </strong>
              <div className="muted" style={{ fontSize: '0.85rem', marginTop: 4 }}>
                {nostrRelayBusy
                  ? t('nostr.relayEnsuring', {
                      defaultValue: 'Installing/starting local relay…',
                    })
                  : nostrRelay?.reachable
                    ? t('nostr.relayUp', {
                        defaultValue: 'Reachable at {{url}}',
                        url: nostrRelay.relayUrl || draft.nostrRelayUrl,
                      })
                    : t('nostr.relayDown', {
                        defaultValue:
                          'Not running yet. Choosing Level 2 or 3 will auto-install and start the project-local relay (loopback). Level 1 skips this.',
                      })}
              </div>
              {nostrRelay && (
                <div className="muted" style={{ fontSize: '0.8rem', marginTop: 4 }}>
                  {t('nostr.relayBinary', {
                    defaultValue: 'Binary: {{state}}',
                    state: nostrRelay.binaryPresent
                      ? t('nostr.binaryPresent', { defaultValue: 'present' })
                      : t('nostr.binaryMissing', { defaultValue: 'missing (will install)' }),
                  })}
                  {nostrRelay.detail ? ` — ${nostrRelay.detail}` : ''}
                </div>
              )}
              {nostrRelayMsg && (
                <div style={{ fontSize: '0.85rem', marginTop: 6 }}>{nostrRelayMsg}</div>
              )}
              <div style={{ marginTop: 8, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <button
                  type="button"
                  className="btn secondary"
                  disabled={busy || nostrRelayBusy}
                  onClick={async () => {
                    setNostrRelayBusy(true)
                    setNostrRelayMsg(null)
                    try {
                      const st = await nostrApi.relayStatus()
                      setNostrRelay(st)
                    } catch (ex) {
                      setNostrRelayMsg(ex.message || String(ex))
                    } finally {
                      setNostrRelayBusy(false)
                    }
                  }}
                >
                  {t('nostr.relayRefresh', { defaultValue: 'Refresh status' })}
                </button>
                <button
                  type="button"
                  className="btn secondary"
                  disabled={busy || nostrRelayBusy}
                  onClick={async () => {
                    setNostrRelayBusy(true)
                    setNostrRelayMsg(
                      t('nostr.relayEnsuring', {
                        defaultValue: 'Installing/starting local Nostr relay…',
                      }),
                    )
                    try {
                      const ensured = await nostrApi.relayEnsure()
                      setNostrRelay(ensured)
                      setNostrRelayMsg(
                        ensured?.reachable || ensured?.ok
                          ? t('nostr.relayReady', {
                              defaultValue: 'Local Nostr relay is reachable on loopback.',
                            })
                          : ensured?.error ||
                              t('nostr.relayEnsureWarn', {
                                defaultValue: 'Relay not reachable yet — see Integrations later.',
                              }),
                      )
                    } catch (ex) {
                      setNostrRelayMsg(ex.message || String(ex))
                    } finally {
                      setNostrRelayBusy(false)
                    }
                  }}
                >
                  {t('nostr.relayInstallNow', { defaultValue: 'Install / start now' })}
                </button>
              </div>
            </div>
            <label style={{ display: 'block', marginTop: 16 }}>
              {t('nostr.relayUrl', { defaultValue: 'Local relay URL' })}
              <input
                value={draft.nostrRelayUrl}
                onChange={(e) => patch({ nostrRelayUrl: e.target.value })}
                placeholder="ws://127.0.0.1:7777"
                autoComplete="off"
                spellCheck={false}
              />
            </label>
            <p className="muted" style={{ fontSize: '0.85rem' }}>
              {t('nostr.relayHint', {
                defaultValue:
                  'Default ws://127.0.0.1:7777 (loopback). Level 1+ auto-installs the native relay under var/nostr/. Editable later under System → Integrations.',
              })}
            </p>
            <label style={{ display: 'block', marginTop: 8 }}>
              {t('nostr.operatorNpub', {
                defaultValue: 'Public login id (optional paste)',
              })}
              <input
                value={draft.nostrOperatorNpub}
                onChange={(e) => patch({ nostrOperatorNpub: e.target.value })}
                placeholder="npub1… (never nsec)"
                autoComplete="off"
                spellCheck={false}
              />
            </label>
            <p className="setup-tip">
              {t('nostr.extensionGuide', {
                defaultValue:
                  'To use Alby on the login page: install Alby → finish setup → sign in with password → Security → Link browser extension → approve in Alby. Then “Sign in with browser extension” works. Skip is fine (Level 1).',
              })}
            </p>
          </section>
        )}

        {STEP_IDS[step] === 'template' && (
          <section className="setup-card">
            <h1>{t('template.title')}</h1>
            <p>{t('template.blurb')}</p>
            <p className="muted" style={{ fontSize: '0.9rem' }}>
              {t('template.ladderNote', {
                defaultValue:
                  'Bronze is open for selection. Silver and Gold appear for orientation until those packs ship.',
              })}
            </p>
            <div className="setup-tier-grid">
              {(tiers.length
                ? tiers.filter((tier) => {
                    const c = (tier.code || '').toUpperCase()
                    return c === 'BRONZE' || c === 'SILVER' || c === 'GOLD'
                  })
                : [
                    {
                      code: 'BRONZE',
                      label: 'Bronze',
                      blurb: t('template.bronzeBlurb', {
                        defaultValue: 'Team pack — recommended start',
                      }),
                      openForMetalSelection: true,
                    },
                    {
                      code: 'SILVER',
                      label: 'Silver',
                      blurb: t('template.silverBlurb', {
                        defaultValue:
                          'Growing company — Advanced sales/finance, Governance, Stakeholder, optional email/Telegram (off by default).',
                      }),
                      openForMetalSelection: true,
                    },
                    {
                      code: 'GOLD',
                      label: 'Gold',
                      blurb: t('template.goldBlurb', {
                        defaultValue:
                          'Alpha — a development preview, not for general availability. Produced, installed, and serviced bills of materials.',
                      }),
                      openForMetalSelection: true,
                    },
                  ]
              ).map((tier) => {
                // Prefer openForMetalSelection; accept legacy choosable from older API builds
                const openForMetalSelection =
                  tier.openForMetalSelection === true ||
                  (tier.openForMetalSelection == null && tier.choosable === true)
                // Preview flag still unlocks the Silver card for UI rehearsal if the API lags
                const code = String(tier.code || '').toUpperCase()
                const previewUnlock = previewSilverWizard() && code === 'SILVER'
                const locked = !openForMetalSelection && !previewUnlock
                const blurb =
                  code === 'SILVER'
                    ? t('template.silverBlurb', {
                        defaultValue:
                          tier.blurb ||
                          'Growing company — Advanced sales/finance, Governance, Stakeholder, optional email/Telegram (off by default).',
                      })
                    : code === 'GOLD'
                      ? t('template.goldBlurb', {
                          defaultValue:
                            tier.blurb ||
                            'Alpha — a development preview, not for general availability. Produced, installed, and serviced bills of materials.',
                        })
                      : code === 'BRONZE'
                        ? t('template.bronzeBlurb', {
                            defaultValue: tier.blurb || 'Team pack — recommended start',
                          })
                        : tier.blurb
                return (
                  <button
                    key={tier.code}
                    type="button"
                    disabled={locked}
                    title={
                      locked
                        ? t('template.notAvailable', {
                            defaultValue: 'Not open for selection',
                          })
                        : undefined
                    }
                    className={`setup-tier ${draft.templateTier === tier.code ? 'is-selected' : ''} ${locked ? 'is-locked' : ''}`}
                    onClick={() => {
                      if (locked) return
                      patch({ templateTier: tier.code, enabledFamilies: null, enabledDesks: null })
                    }}
                  >
                    <strong>
                      {tier.label}
                      {locked ? (
                        <span className="badge badge-muted" style={{ marginLeft: 8, fontWeight: 600 }}>
                          {t('template.comingSoon', { defaultValue: 'Not open' })}
                        </span>
                      ) : previewUnlock && !openForMetalSelection ? (
                        <span className="badge badge-muted" style={{ marginLeft: 8, fontWeight: 600 }}>
                          {t('template.previewOnly', { defaultValue: 'Preview only' })}
                        </span>
                      ) : null}
                    </strong>
                    <span>{blurb}</span>
                    {locked && code === 'SILVER' && (
                      <span className="setup-tier-honesty">
                        {t('template.silverLockedHint', {
                          defaultValue: 'Not open for selection.',
                        })}
                      </span>
                    )}
                  </button>
                )
              })}
            </div>
          </section>
        )}

        {STEP_IDS[step] === 'families' && (
          <section className="setup-card">
            <h1>{t('families.title', { defaultValue: 'Desks' })}</h1>
            <p>
              {t('families.deskBlurb', {
                defaultValue:
                  'The desks below stay on. Clear an optional desk to hide it from every user. Records stay stored and come back if you turn the desk on again here or in Settings.',
              })}
            </p>
            <h2 className="section-label">{t('families.always', { defaultValue: 'Always included' })}</h2>
            {spineFor(draft.templateTier).map((code) => (
              <DeskChoice key={code} code={code} locked />
            ))}
            <h2 className="section-label">{t('families.optional', { defaultValue: 'Optional desks' })}</h2>
            {optionalFor(draft.templateTier).map((code) => (
              <DeskChoice
                key={code}
                code={code}
                checked={chosenDesks.includes(code)}
                onChange={(next) => {
                  const spine = spineFor(draft.templateTier)
                  const optional = optionalFor(draft.templateTier).filter((item) =>
                    item === code ? next : chosenDesks.includes(item),
                  )
                  patch({ enabledDesks: [...spine, ...optional] })
                }}
              />
            ))}
            {showSilverOptions && (
              <div className="setup-silver-options">
                <h2 className="section-label">
                  {t('silverOptions.title', { defaultValue: 'Silver pack options' })}
                </h2>
                {!isSilverPack && (
                  <p className="setup-tip">
                    {t('silverOptions.previewNote', {
                      defaultValue:
                        'Preview only — Silver is not open for metal selection yet. Finish still applies Bronze unless Silver is open.',
                    })}
                  </p>
                )}
                <p className="muted" style={{ fontSize: '0.9rem' }}>
                  {t('silverOptions.depthBlurb', {
                    defaultValue:
                      'Sales and Finance run at Advanced depth on Silver (pack-mandatory). Not toggled back to Basics here.',
                  })}
                </p>
                <div className="setup-depth-badges">
                  <span className="setup-depth-badge">
                    <strong>{t('silverOptions.sales', { defaultValue: 'Sales' })}</strong>
                    <span className="badge badge-ok">{pluginDepth.sales || 'ADVANCED'}</span>
                  </span>
                  <span className="setup-depth-badge">
                    <strong>{t('silverOptions.finance', { defaultValue: 'Finance' })}</strong>
                    <span className="badge badge-ok">{pluginDepth.finance || 'ADVANCED'}</span>
                  </span>
                </div>
                <p className="muted" style={{ fontSize: '0.9rem', marginTop: '0.85rem' }}>
                  {t('silverOptions.messagingBlurb', {
                    defaultValue:
                      'Optional outbound messaging. Leave off until you add credentials under System → Integrations.',
                  })}
                </p>
                <label className="setup-check">
                  <input
                    type="checkbox"
                    checked={!!messaging.emailEnabled}
                    onChange={(e) => patchMessaging('emailEnabled', e.target.checked)}
                  />
                  {t('silverOptions.emailEnabled', {
                    defaultValue: 'Enable outbound email (configure later)',
                  })}
                </label>
                <label className="setup-check">
                  <input
                    type="checkbox"
                    checked={!!messaging.telegramEnabled}
                    onChange={(e) => patchMessaging('telegramEnabled', e.target.checked)}
                  />
                  {t('silverOptions.telegramEnabled', {
                    defaultValue: 'Enable Telegram notifies (configure later)',
                  })}
                </label>
              </div>
            )}
            <label className="setup-check">
              <input
                type="checkbox"
                checked={draft.seedDemo !== false}
                onChange={(e) => patch({ seedDemo: e.target.checked })}
              />
              {t('families.seedDemo', {
                defaultValue:
                  'Create demo companies (Orange Steak House, Heard & Cook Architects, 21 Toys Co. — separate from your live company)',
              })}
            </label>
            <label className="setup-check">
              <input
                type="checkbox"
                checked={!!draft.hermesAgentAi}
                onChange={(e) => patch({ hermesAgentAi: e.target.checked })}
              />
              Hermes Agent AI is used
            </label>
            {draft.hermesAgentAi ? (
              <div className="muted" style={{ fontSize: '0.9rem', marginTop: '0.5rem' }}>
                <p>
                  Install Hermes on this machine, or on another machine that can reach this steakOS.
                  Finish setup to receive a one-time prompt. Paste that prompt into Hermes. It creates
                  a bot named BBQbot unless you rename it, asks which channel to use, and stores the
                  chat token.
                </p>
                <p>After steakOS is up:</p>
                <ol>
                  <li>Say hello to the bot on the channel you chose.</li>
                  <li>Ask something only steakOS knows, such as how many customers are open.</li>
                  <li>Open the chat window and send a line. The same bot answers there.</li>
                </ol>
              </div>
            ) : null}
            <label className="setup-check">
              <input
                type="checkbox"
                checked={!!draft.seedKnowledgeTaxonomy}
                onChange={(e) => patch({ seedKnowledgeTaxonomy: e.target.checked })}
              />
              {t('families.seedTaxonomy', {
                defaultValue: 'Seed the knowledge taxonomy from these menus',
              })}
            </label>
            {draft.seedKnowledgeTaxonomy ? (
              <p className="setup-tip">
                {t('families.seedTaxonomyHint', {
                  count: countTaxonomyNodes(knowledgeTaxonomyTree({
                    tier: draft.templateTier,
                    desks: chosenDesks,
                    hermesAgentAi: !!draft.hermesAgentAi,
                    t,
                  })),
                  defaultValue:
                    'Finish will add {{count}} taxonomy terms under Knowledge, one for each menu item in this configuration. An existing taxonomy is left unchanged.',
                })}
              </p>
            ) : null}
            {needsHrPrivacyAck && (
              <div className="setup-privacy-box" style={{ marginTop: '1.25rem', padding: '0.85rem', border: '1px solid var(--border, #ccc)', borderRadius: 8 }}>
                <h2 style={{ fontSize: '1rem', marginTop: 0 }}>
                  {t('privacy.title', { defaultValue: 'People data & privacy' })}
                </h2>
                <p className="muted" style={{ fontSize: '0.9rem' }}>
                  {t('privacy.body', {
                    defaultValue:
                      'This pack includes people (HR) data. You (the operator) are the controller for personal data on this instance. steakOS does not hold your keys and does not replace your legal duties.',
                  })}
                </p>
                <ul className="muted" style={{ fontSize: '0.85rem', marginBottom: '0.75rem' }}>
                  <li>
                    {t('privacy.point1', {
                      defaultValue: 'Limit admin accounts; do not share the default admin password.',
                    })}
                  </li>
                  <li>
                    {t('privacy.point2', {
                      defaultValue: 'Only store personal data you need for employment and operations.',
                    })}
                  </li>
                  <li>
                    {t('privacy.point3', {
                      defaultValue:
                        'See the operator privacy guide in the docs for export, access, and backups.',
                    })}
                  </li>
                </ul>
                <p className="muted" style={{ fontSize: '0.85rem' }}>
                  <a href="/help/gdpr-configure.html" target="_blank" rel="noreferrer">
                    {t('privacy.guideLink', {
                      defaultValue: 'Configure steakOS for privacy (guide)',
                    })}
                  </a>
                  {' · '}
                  <a href="/help/operator-trust-runbook.html" target="_blank" rel="noreferrer">
                    {t('privacy.runbookLink', { defaultValue: 'Operator trust runbook' })}
                  </a>
                </p>
                <label className="setup-check" style={{ marginTop: '0.5rem' }}>
                  <input
                    type="checkbox"
                    checked={hrPrivacyChecked}
                    onChange={(e) => setHrPrivacyChecked(e.target.checked)}
                  />
                  {t('privacy.ackLabel', {
                    defaultValue:
                      'I understand I am the controller for people data on this instance and will configure access and retention responsibly.',
                  })}
                </label>
                {hrPrivacyAlreadyAcked && (
                  <p className="setup-tip" style={{ marginBottom: 0 }}>
                    {t('privacy.alreadyAcked', {
                      defaultValue:
                        'A previous acknowledgement exists on this tenant; please confirm again for this setup.',
                    })}
                  </p>
                )}
              </div>
            )}
          </section>
        )}

        {STEP_IDS[step] === 'books' && (
          <section className="setup-card">
            <h1>{t('books.title', { defaultValue: 'Finance books' })}</h1>
            <p>
              {t('books.blurb', {
                defaultValue:
                  'When money moves, steakOS posts matching ledger entries. Choose cash (recommended for most small businesses) or accrual. You can change this later under Finance → Posting rules (Admin).',
              })}
            </p>
            <label className="setup-field">
              {t('books.accountingMode', { defaultValue: 'Accounting mode' })}
              <select
                value={draft.accountingMode || 'CASH'}
                onChange={(e) => patch({ accountingMode: e.target.value })}
              >
                <option value="CASH">
                  {t('books.modeCash', {
                    defaultValue: 'Cash (recommended) — books update when paid',
                  })}
                </option>
                <option value="ACCRUAL">
                  {t('books.modeAccrual', {
                    defaultValue:
                      'Accrual — books update on invoice issue / payable open, and again when paid',
                  })}
                </option>
              </select>
            </label>
            <p className="setup-tip">
              {(draft.accountingMode || 'CASH') === 'ACCRUAL'
                ? t('books.accrualHint', {
                    defaultValue:
                      'Accrual posts AR/AP when you issue an invoice or open a payable, then clears them on payment (no double revenue/expense).',
                  })
                : t('books.cashHint', {
                    defaultValue:
                      'Cash posts revenue/expense when the customer pays or you pay a vendor. Payroll recognize + pay still use two journals.',
                  })}
            </p>
            <label className="setup-check">
              <input
                type="checkbox"
                checked={!!draft.seedCoa}
                onChange={(e) => patch({ seedCoa: e.target.checked })}
              />
              {t('books.seedCoa', {
                defaultValue: 'Seed chart of accounts + posting rules (recommended)',
              })}
            </label>
          </section>
        )}

        {STEP_IDS[step] === 'adminAccount' && (
          <section className="setup-card">
            <h1>{t('adminAccount.title', { defaultValue: 'Admin username and password' })}</h1>
            <p>
              {t('adminAccount.body', {
                defaultValue:
                  'This login runs the system: users, settings, and security. Choose the username and a strong password. The next step connects an authenticator app.',
              })}
            </p>
            <label className="setup-field">
              {t('adminAccount.username', { defaultValue: 'Admin username' })}
              <input
                value={draft.adminUsername}
                autoComplete="username"
                onChange={(e) => patch({ adminUsername: e.target.value })}
              />
            </label>
            <label className="setup-field">
              {t('adminAccount.password', { defaultValue: 'Admin password' })}
              <input
                type="password"
                autoComplete="new-password"
                value={draft.adminPassword}
                onChange={(e) => patch({ adminPassword: e.target.value })}
                placeholder={RULES_HINT}
              />
            </label>
            <p className="setup-tip" style={{ fontSize: '0.85rem' }}>
              {t('adminAccount.passwordRules', {
                defaultValue: 'Passwords must be {{rules}}.',
                rules: RULES_HINT,
              })}
            </p>
          </section>
        )}

        {STEP_IDS[step] === 'adminTotp' && (
          <section className="setup-card">
            <h1>{t('adminTotp.title', { defaultValue: 'Admin authenticator' })}</h1>
            <p>
              {t('adminTotp.why', {
                defaultValue:
                  'A password by itself is a weak door. Attackers try stolen and common passwords automatically, and that guessing is cheap. A second step — a short code from an app on your phone — stops a stolen password from opening steakOS. The extra pause is annoying. It is also one of the few checks that still works after a password leaks.',
              })}
            </p>
            {accountsMsg && <p className="setup-tip">{accountsMsg}</p>}
            <AuthAppGuide
              title={t('adminTotp.guideTitle', {
                defaultValue: 'Install an authenticator app, then connect this Admin login',
              })}
            />
            {!adminTotpOk && !adminEnrol && (
              <button
                type="button"
                className="btn btn-primary"
                disabled={busy}
                onClick={() => {
                  beginAdminTotp().catch((e) => setError(e.message || String(e)))
                }}
              >
                {busy
                  ? t('adminTotp.working', { defaultValue: 'Working…' })
                  : t('adminTotp.start', { defaultValue: 'Show the Admin QR code' })}
              </button>
            )}
            {adminEnrol && (
              <form onSubmit={confirmAdminTotp} className="form-grid" style={{ marginTop: 12 }}>
                <p>
                  <strong>{t('adminTotp.scan', { defaultValue: 'Scan this QR' })}</strong>{' '}
                  {t('adminTotp.scanOrKey', { defaultValue: '(or type the key into your app):' })}
                </p>
                {adminEnrol.qrDataUrl ? (
                  <img
                    src={adminEnrol.qrDataUrl}
                    alt={t('adminTotp.qrAlt', { defaultValue: 'Admin authenticator QR' })}
                    width={180}
                    height={180}
                    style={{ background: '#fff', padding: 8 }}
                  />
                ) : (
                  <p className="setup-tip">
                    {t('adminTotp.qrMissing', { defaultValue: 'QR image missing — use the manual key below.' })}
                  </p>
                )}
                <p className="mono" style={{ wordBreak: 'break-all', fontSize: 12 }}>
                  {adminEnrol.secret}
                </p>
                <label>
                  {t('adminTotp.code', { defaultValue: 'Code from the app' })}
                  <input
                    value={adminCode}
                    onChange={(e) => setAdminCode(e.target.value)}
                    required
                    autoComplete="one-time-code"
                    inputMode="numeric"
                  />
                </label>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  {t('adminTotp.confirm', { defaultValue: 'Confirm Admin' })}
                </button>
              </form>
            )}
            {adminRecovery && (
              <div style={{ marginTop: 8 }}>
                <strong>{t('adminTotp.recovery', { defaultValue: 'Admin recovery codes (save offline)' })}</strong>
                <ul className="mono">
                  {adminRecovery.map((c) => (
                    <li key={c}>{c}</li>
                  ))}
                </ul>
              </div>
            )}
            {adminTotpOk && !adminEnrol && (
              <p className="setup-tip">
                {t('adminTotp.done', { defaultValue: 'Admin authenticator is on. Continue to the CEO login.' })}
              </p>
            )}
          </section>
        )}

        {STEP_IDS[step] === 'ceoAccount' && (
          <section className="setup-card">
            <h1>{t('ceoAccount.title', { defaultValue: 'CEO username and password' })}</h1>
            <p>
              {t('ceoAccount.body', {
                defaultValue:
                  'The CEO login is for the person who runs the company. It is a different username and password from Admin.',
              })}
            </p>
            <label className="setup-field">
              {t('ceoAccount.username', { defaultValue: 'CEO username' })}
              <input
                value={draft.ceoUsername}
                autoComplete="username"
                onChange={(e) => patch({ ceoUsername: e.target.value })}
              />
            </label>
            <label className="setup-field">
              {t('ceoAccount.password', { defaultValue: 'CEO password' })}
              <input
                type="password"
                autoComplete="new-password"
                value={draft.ceoPassword}
                onChange={(e) => patch({ ceoPassword: e.target.value })}
                placeholder={RULES_HINT}
              />
            </label>
            <label className="setup-field">
              {t('ceoAccount.displayName', { defaultValue: 'CEO display name' })}
              <input
                value={draft.ceoDisplayName}
                onChange={(e) => patch({ ceoDisplayName: e.target.value })}
              />
            </label>
          </section>
        )}

        {STEP_IDS[step] === 'ceoTotp' && (
          <section className="setup-card">
            <h1>{t('ceoTotp.title', { defaultValue: 'CEO authenticator' })}</h1>
            <p>
              {t('ceoTotp.body', {
                defaultValue:
                  'Open the same authenticator app and add a second account for the CEO. Scan the code, then type the 6-digit code the app shows.',
              })}
            </p>
            <p className="setup-tip">
              {t('ceoTotp.moreUsers', {
                defaultValue:
                  'After steakOS is running, add more people from Users in the app menu. Each person gets their own username. Turn on an authenticator for them under Security.',
              })}
            </p>
            {accountsMsg && <p className="setup-tip">{accountsMsg}</p>}
            {!ceoTotpOk && !ceoEnrol && (
              <button type="button" className="btn btn-primary" disabled={busy} onClick={beginCeoTotp}>
                {busy
                  ? t('ceoTotp.working', { defaultValue: 'Working…' })
                  : t('ceoTotp.start', { defaultValue: 'Show the CEO QR code' })}
              </button>
            )}
            {ceoEnrol && (
              <form onSubmit={confirmCeoTotp} className="form-grid" style={{ marginTop: 12 }}>
                {ceoEnrol.qrDataUrl && (
                  <img
                    src={ceoEnrol.qrDataUrl}
                    alt={t('ceoTotp.qrAlt', { defaultValue: 'CEO authenticator QR' })}
                    width={180}
                    height={180}
                    style={{ background: '#fff', padding: 8 }}
                  />
                )}
                <p className="mono" style={{ wordBreak: 'break-all', fontSize: 12 }}>
                  {ceoEnrol.secret}
                </p>
                <label>
                  {t('ceoTotp.code', { defaultValue: 'Code from the app' })}
                  <input
                    value={ceoCode}
                    onChange={(e) => setCeoCode(e.target.value)}
                    required
                    autoComplete="one-time-code"
                    inputMode="numeric"
                  />
                </label>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  {t('ceoTotp.confirm', { defaultValue: 'Confirm CEO' })}
                </button>
              </form>
            )}
            {ceoRecovery && (
              <div style={{ marginTop: 8 }}>
                <strong>{t('ceoTotp.recovery', { defaultValue: 'CEO recovery codes (save offline)' })}</strong>
                <ul className="mono">
                  {ceoRecovery.map((c) => (
                    <li key={c}>{c}</li>
                  ))}
                </ul>
              </div>
            )}
            {ceoTotpOk && !ceoEnrol && (
              <p className="setup-tip">
                {t('ceoTotp.done', { defaultValue: 'CEO authenticator is on. Continue to review.' })}
              </p>
            )}
          </section>
        )}

        {STEP_IDS[step] === 'summary' && (
          <section className="setup-card">
            <h1>{t('review.title')}</h1>
            <dl className="setup-summary">
              <dt>{t('company.title')}</dt>
              <dd>{draft.companyName || '—'}</dd>
              {(draft.website || draft.mainEmail) && (
                <>
                  <dt>{t('company.website', { defaultValue: 'Website' })}</dt>
                  <dd>{draft.website || '—'}</dd>
                  <dt>{t('company.mainEmail', { defaultValue: 'Main email' })}</dt>
                  <dd>{draft.mainEmail || '—'}</dd>
                </>
              )}
              <dt>{t('template.title')}</dt>
              <dd>{draft.templateTier}</dd>
              <dt>{t('site.title')}</dt>
              <dd>{draft.siteName}</dd>
              <dt>{t('company.primaryRail')}</dt>
              <dd>
                {draft.primaryValueRail || draft.functionalCurrency || '—'}
                {draft.primaryValueRail === 'BTC'
                  ? ` · ${draft.bitcoinDisplayUnit || 'SATS'} · tips ${draft.displayFiat || 'EUR'}`
                  : ''}
              </dd>
              <dt>{t('bitcoin.title', { defaultValue: 'Bitcoin receive' })}</dt>
              <dd>
                {draft.btcIntegrationLevel === 'BTCPAY'
                  ? 'Level 3 — BTCPay Server (experimental)'
                  : draft.btcIntegrationLevel === 'SINGLE_ADDRESS'
                    ? 'Level 2 — Single address'
                    : 'Level 1 — Not now'}
              </dd>
              <dt>{t('nostr.title', { defaultValue: 'Nostr' })}</dt>
              <dd>
                {draft.nostrIntegrationLevel === 'LOGIN_AUDIT_NOTIFY'
                  ? t('nostr.level2Title', { defaultValue: 'Level 3 — Login + audit + notify' })
                  : draft.nostrIntegrationLevel === 'LOGIN_AUDIT'
                    ? t('nostr.level1Title', { defaultValue: 'Level 2 — Login + private audit' })
                    : t('nostr.level0Title', { defaultValue: 'Level 1 — Not now' })}
                {draft.nostrRelayUrl ? ` · ${draft.nostrRelayUrl}` : ''}
              </dd>
              <dt>{t('families.title')}</dt>
              <dd>{familiesForTier.join(', ')}</dd>
              {showSilverOptions && (
                <>
                  <dt>{t('silverOptions.depthLabel', { defaultValue: 'Plugin depth' })}</dt>
                  <dd>
                    {t('silverOptions.sales', { defaultValue: 'Sales' })}:{' '}
                    {pluginDepth.sales || 'ADVANCED'} ·{' '}
                    {t('silverOptions.finance', { defaultValue: 'Finance' })}:{' '}
                    {pluginDepth.finance || 'ADVANCED'}
                  </dd>
                  <dt>{t('silverOptions.messagingLabel', { defaultValue: 'Messaging' })}</dt>
                  <dd>
                    {t('silverOptions.emailShort', { defaultValue: 'Email' })}:{' '}
                    {messaging.emailEnabled
                      ? t('yes', { ns: 'common' })
                      : t('no', { ns: 'common' })}{' '}
                    · {t('silverOptions.telegramShort', { defaultValue: 'Telegram' })}:{' '}
                    {messaging.telegramEnabled
                      ? t('yes', { ns: 'common' })
                      : t('no', { ns: 'common' })}
                  </dd>
                </>
              )}
              <dt>Hermes Agent AI is used</dt>
              <dd>{draft.hermesAgentAi ? t('yes', { ns: 'common' }) : t('no', { ns: 'common' })}</dd>
              <dt>{t('families.seedTaxonomyShort', { defaultValue: 'Knowledge taxonomy' })}</dt>
              <dd>
                {draft.seedKnowledgeTaxonomy
                  ? t('families.seedTaxonomySummary', {
                      count: countTaxonomyNodes(knowledgeTaxonomyTree({
                        tier: draft.templateTier,
                        desks: chosenDesks,
                        hermesAgentAi: !!draft.hermesAgentAi,
                        t,
                      })),
                      defaultValue: '{{count}} terms from the menus in this configuration',
                    })
                  : t('no', { ns: 'common' })}
              </dd>
              <dt>{t('books.title', { defaultValue: 'Finance books' })}</dt>
              <dd>
                {(draft.accountingMode || 'CASH') === 'ACCRUAL'
                  ? t('books.modeAccrualShort', { defaultValue: 'Accrual' })
                  : t('books.modeCashShort', { defaultValue: 'Cash' })}
                {' · COA '}
                {draft.seedCoa ? t('yes', { ns: 'common' }) : t('no', { ns: 'common' })}
              </dd>
              {draft.hermesAgentAi ? (
                <>
                  <dt>Hermes test</dt>
                  <dd>
                    After steakOS is up: say hello on the channel, ask how many customers are open,
                    then send a line in the chat window.
                  </dd>
                </>
              ) : null}
              <dt>Accounts</dt>
              <dd>
                {draft.adminUsername || 'admin'}
                {adminTotpOk ? '' : ' · authenticator not finished'}
                {' · '}
                {draft.ceoUsername || 'ceo'}
                {ceoTotpOk ? '' : ' · authenticator not finished'}
              </dd>
              {needsHrPrivacyAck && (
                <>
                  <dt>{t('privacy.summaryLabel', { defaultValue: 'HR privacy ack' })}</dt>
                  <dd>
                    {hrPrivacyChecked
                      ? t('yes', { ns: 'common' })
                      : t('no', { ns: 'common' })}
                  </dd>
                </>
              )}
            </dl>
            {needsHrPrivacyAck && (
              <div
                className="setup-privacy-box"
                style={{
                  marginTop: '1.25rem',
                  padding: '0.85rem',
                  border: '1px solid var(--border, #ccc)',
                  borderRadius: 8,
                }}
              >
                <h2 style={{ fontSize: '1rem', marginTop: 0 }}>
                  {t('privacy.title', { defaultValue: 'People data & privacy' })}
                </h2>
                <label className="setup-check" style={{ marginTop: '0.25rem' }}>
                  <input
                    type="checkbox"
                    checked={hrPrivacyChecked}
                    onChange={(e) => setHrPrivacyChecked(e.target.checked)}
                  />
                  {t('privacy.ackLabel', {
                    defaultValue:
                      'I understand I am the controller for people data on this instance and will configure access and retention responsibly.',
                  })}
                </label>
                {!hrPrivacyChecked && (
                  <p className="setup-tip" style={{ color: 'var(--danger, #b00020)', marginBottom: 0 }}>
                    {t('privacy.required', {
                      defaultValue:
                        'Acknowledge privacy duties before enabling people (HR) data on this instance.',
                    })}
                  </p>
                )}
              </div>
            )}
            {check && !check.ok && (
              <p className="setup-tip">
                {t('review.lastCheck', { issues: check.issues?.map((i) => i.message).join('; ') })}
              </p>
            )}
            <p className="setup-tip">{t('review.tip')}</p>
            {(!adminTotpOk || !ceoTotpOk) && (
              <p className="setup-tip" style={{ color: 'var(--danger, #b00020)' }}>
                {t('review.totpMissing', {
                  defaultValue: 'Go back and finish the Admin or CEO authenticator step before Finish.',
                })}
              </p>
            )}
          </section>
        )}
      </main>

      <footer className="setup-footer">
        <button type="button" className="btn btn-ghost" disabled={step === 0 || busy} onClick={goBack}>
          {t('nav.back')}
        </button>
        {step < STEP_IDS.length - 1 ? (
          <button
            type="button"
            className="btn btn-primary"
            disabled={
              busy ||
              (step === 1 && !draft.companyName?.trim()) ||
              (STEP_IDS[step] === 'adminAccount' &&
                (!adminLoginName() || !!validatePassword(draft.adminPassword))) ||
              (STEP_IDS[step] === 'adminTotp' && !adminTotpOk) ||
              (STEP_IDS[step] === 'ceoAccount' &&
                (!(draft.ceoUsername || '').trim() ||
                  (draft.ceoUsername || '').trim().toLowerCase() === adminLoginName() ||
                  !!validatePassword(draft.ceoPassword))) ||
              (STEP_IDS[step] === 'ceoTotp' && !ceoTotpOk) ||
              (STEP_IDS[step] === 'bitcoin' &&
                draft.btcIntegrationLevel === 'SINGLE_ADDRESS' &&
                !draft.btcReceiveAddress?.trim()) ||
              (STEP_IDS[step] === 'bitcoin' &&
                draft.btcIntegrationLevel === 'BTCPAY' &&
                (!draft.btcpayBaseUrl?.trim() ||
                  !draft.btcpayStoreId?.trim() ||
                  !draft.btcpayApiKey?.trim())) ||
              (STEP_IDS[step] === 'nostr' &&
                (() => {
                  const v = (draft.nostrOperatorNpub || '').trim().toLowerCase()
                  return v.startsWith('nsec') || v.includes('nsec1')
                })())
            }
            onClick={goNext}
          >
            {t('nav.next')}
          </button>
        ) : (
          <button
            type="button"
            className="btn btn-primary"
            disabled={busy || (needsHrPrivacyAck && !hrPrivacyChecked)}
            onClick={() => {
              finish().catch((e) => setError(e.message || String(e)))
            }}
          >
            {busy ? t('actions.working', { ns: 'common' }) : t('nav.finish')}
          </button>
        )}
      </footer>
    </div>
  )
}

/** D7 identity detect — extension + linked npub hint (no nsec). */
function NostrIdentityPanel({ draft, patch, t, onDetectLinked }) {
  const [hint, setHint] = useState(null)
  const [ext, setExt] = useState(null)

  useEffect(() => {
    try {
      setExt(typeof window !== 'undefined' && window.nostr?.getPublicKey ? 'yes' : 'no')
    } catch {
      setExt('no')
    }
  }, [])

  return (
    <div className="card" style={{ marginTop: 8, padding: 12 }}>
      <p style={{ marginTop: 0, fontSize: 14 }}>
        {t('nostr.detectTitle', { defaultValue: 'Identity detect' })}
      </p>
      <ul style={{ fontSize: 14, marginBottom: 8 }}>
        <li>
          {t('nostr.extLabel', { defaultValue: 'Browser extension (NIP-07)' })}:{' '}
          <strong>
            {ext === 'yes'
              ? t('nostr.extYes', { defaultValue: 'detected' })
              : t('nostr.extNo', { defaultValue: 'not detected' })}
          </strong>
        </li>
        {hint?.linkedNpubMasked && (
          <li>
            {t('nostr.linkedLabel', { defaultValue: 'Already linked on account' })}:{' '}
            <span className="mono">{hint.linkedNpubMasked}</span>
          </li>
        )}
      </ul>
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        <button
          type="button"
          className="btn btn-ghost"
          onClick={async () => {
            const h = await onDetectLinked?.()
            setHint(h)
          }}
        >
          {t('nostr.refreshLinked', { defaultValue: 'Refresh linked id' })}
        </button>
        {ext === 'yes' && (
          <button
            type="button"
            className="btn btn-ghost"
            onClick={async () => {
              try {
                const pk = await window.nostr.getPublicKey()
                if (pk) patch({ nostrOperatorNpub: pk })
              } catch {
                /* user rejected */
              }
            }}
          >
            {t('nostr.useExtension', { defaultValue: 'Use extension public key' })}
          </button>
        )}
      </div>
      {draft.nostrOperatorNpub?.toLowerCase?.().startsWith('nsec') && (
        <p className="setup-tip" style={{ color: 'var(--danger, #b00020)' }}>
          {t('nostr.nsecRejected', {
            defaultValue: 'Never paste a secret key (nsec). Public npub only.',
          })}
        </p>
      )}
    </div>
  )
}
