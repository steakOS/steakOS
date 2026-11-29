// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useState } from 'react'

function sameName(rows, key, value) {
  const want = String(value || '').trim().toLowerCase()
  if (!want) return false
  return (rows || []).some((row) => String(row?.[key] || '').trim().toLowerCase() === want)
}

/** Name fields and name lists. A reused name warns and still saves (ADR-071). */
export default function GoldAddForm({ fields, onSubmit, existing, nameKey = 'name' }) {
  const [values, setValues] = useState({})
  const [err, setErr] = useState('')
  const [warn, setWarn] = useState('')
  return (
    <form
      onSubmit={async (e) => {
        e.preventDefault()
        setErr('')
        const typed = String(values[nameKey] || '').trim()
        const reused = sameName(existing, nameKey, typed)
        const body = Object.fromEntries(Object.entries(values).filter(([, v]) => String(v).trim() !== ''))
        try {
          await onSubmit(body)
          setValues({})
          setWarn(reused ? `A record named "${typed}" already exists.` : '')
        } catch (ex) {
          setErr(ex.message || String(ex))
        }
      }}
      style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '0.5rem 0' }}
    >
      {fields.map((f) => (
        f.options ? (
          <select
            key={f.name}
            aria-label={f.label}
            value={values[f.name] || ''}
            onChange={(e) => setValues((v) => ({ ...v, [f.name]: e.target.value }))}
          >
            <option value="">{f.label}</option>
            {f.options.map((opt) => (
              <option key={opt.value} value={opt.value}>{opt.label}</option>
            ))}
          </select>
        ) : (
          <input
            key={f.name}
            aria-label={f.label}
            placeholder={f.label}
            value={values[f.name] || ''}
            onChange={(e) => setValues((v) => ({ ...v, [f.name]: e.target.value }))}
          />
        )
      ))}
      <button type="submit" className="btn btn-primary">Add</button>
      {warn ? <span className="banner-warn">{warn}</span> : null}
      {err ? <span className="banner-warn">{err}</span> : null}
    </form>
  )
}
