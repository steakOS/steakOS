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

import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { setupApi } from '../api/client'

/**
 * Gold WhatsApp opt-in. The access token field is write-only — never filled from the server.
 */
export default function WhatsAppNotifyBlock({ messaging, onSaved }) {
  const { t } = useTranslation('common')
  const [enabled, setEnabled] = useState(!!messaging?.whatsappEnabled)
  const [phoneNumberId, setPhoneNumberId] = useState(messaging?.whatsappPhoneNumberId || '')
  const [accessToken, setAccessToken] = useState('')
  const [busy, setBusy] = useState(false)
  const [msg, setMsg] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    setEnabled(!!messaging?.whatsappEnabled)
    setPhoneNumberId(messaging?.whatsappPhoneNumberId || '')
    setAccessToken('')
  }, [messaging?.whatsappEnabled, messaging?.whatsappPhoneNumberId, messaging?.whatsappConfigured])

  const save = async () => {
    setBusy(true)
    setMsg(null)
    setError(null)
    try {
      const body = {
        whatsappEnabled: !!enabled,
        phoneNumberId: phoneNumberId.trim(),
      }
      if (accessToken.trim()) body.accessToken = accessToken.trim()
      const r = await setupApi.whatsapp(body)
      setAccessToken('')
      if (r?.status) onSaved?.(r.status)
      setMsg(t('pages.integrations.whatsappSaved', { defaultValue: 'WhatsApp settings saved.' }))
    } catch (e) {
      setError(e.message || String(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="card" style={{ marginTop: 16 }}>
      <h2>{t('pages.integrations.whatsappTitle', { defaultValue: 'WhatsApp' })}</h2>
      <p className="page-sub">
        {t('pages.integrations.whatsappHint', {
          defaultValue:
            'Opt-in for a Gold company. The access token is stored encrypted and is not shown again.',
        })}
      </p>
      <label className="setup-check">
        <input
          type="checkbox"
          checked={!!enabled}
          disabled={busy}
          onChange={(e) => setEnabled(e.target.checked)}
        />
        {t('pages.settings.whatsappEnabled', { defaultValue: 'Enable WhatsApp notifies' })}
      </label>
      <label style={{ display: 'block', marginTop: 8 }}>
        {t('pages.settings.whatsappAccessToken', { defaultValue: 'access token' })}
        <input
          type="password"
          value={accessToken}
          disabled={busy}
          autoComplete="new-password"
          spellCheck={false}
          onChange={(e) => setAccessToken(e.target.value)}
          placeholder={
            messaging?.whatsappConfigured
              ? t('pages.settings.whatsappTokenKept', {
                  defaultValue: 'Leave blank to keep the stored access token',
                })
              : ''
          }
          style={{ display: 'block', width: '100%', marginTop: 4 }}
        />
      </label>
      <label style={{ display: 'block', marginTop: 8 }}>
        {t('pages.settings.whatsappPhoneNumberId', { defaultValue: 'phone number id' })}
        <input
          value={phoneNumberId}
          disabled={busy}
          autoComplete="off"
          onChange={(e) => setPhoneNumberId(e.target.value)}
          style={{ display: 'block', width: '100%', marginTop: 4 }}
        />
      </label>
      <div style={{ marginTop: 12 }}>
        <button type="button" className="btn btn-primary" disabled={busy} onClick={save}>
          {busy ? t('actions.loading') : t('actions.save', { defaultValue: 'Save' })}
        </button>
      </div>
      {msg && (
        <p className="muted" style={{ marginTop: 8 }}>
          {msg}
        </p>
      )}
      {error && (
        <p className="error" style={{ marginTop: 8 }}>
          {error}
        </p>
      )}
    </div>
  )
}
