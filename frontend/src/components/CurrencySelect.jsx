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
import { currenciesApi } from '../api/client'

/**
 * Currency dropdown from company in-use list (OI-CUR01 D2).
 * Label: `EUR — Euro`. Orphan current value stays selectable (legacy readable).
 */
export default function CurrencySelect({
  name = 'currencyCode',
  value = '',
  onChange,
  disabled = false,
  required = false,
  id,
  allowEmpty = false,
  emptyLabel,
}) {
  const { t } = useTranslation('common')
  const [items, setItems] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    let cancelled = false
    setLoading(true)
    currenciesApi
      .inUse()
      .then((r) => {
        if (cancelled) return
        const rows = (r.items || []).slice().sort((a, b) =>
          (a.code || '').localeCompare(b.code || ''),
        )
        setItems(rows)
        setError(null)
      })
      .catch((e) => {
        if (!cancelled) setError(e.message || String(e))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  // The closed list shows the first currency while the form value is still blank.
  // Write that code into the form so save does not send an empty currencyCode.
  useEffect(() => {
    if (allowEmpty || loading || value) return
    const preferred = items.find((c) => c.code === 'EUR') || items[0]
    if (!preferred?.code) return
    onChange({ target: { name, value: preferred.code, type: 'select-one' } })
  }, [allowEmpty, items, loading, name, onChange, value])

  const known = new Set(items.map((c) => c.code).filter(Boolean))
  const orphan = value && !known.has(value) ? value : null

  return (
    <>
      <select
        id={id || name}
        name={name}
        value={value || ''}
        disabled={disabled || loading}
        required={required}
        onChange={onChange}
        style={{ width: '100%' }}
      >
        {allowEmpty && (
          <option value="">
            {loading
              ? t('actions.loading')
              : emptyLabel || t('wb.optional', { defaultValue: '— optional —' })}
          </option>
        )}
        {orphan && (
          <option value={orphan}>
            {orphan} ({t('wb.custom', { defaultValue: 'current' })})
          </option>
        )}
        {items.map((c) => {
          const name = t(`currencies.names.${c.code}`, {
            defaultValue: c.name || c.code,
          })
          return (
            <option key={c.code} value={c.code}>
              {`${c.code} — ${name}`}
            </option>
          )
        })}
      </select>
      {error && (
        <span className="muted" style={{ fontSize: '0.75rem', color: '#b91c1c' }}>
          {error}
        </span>
      )}
    </>
  )
}
