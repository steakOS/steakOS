// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { catalogApi } from '../api/client'

/** Dropdown of the company's type codes for one family. */
export default function TypeCodeSelect({
  family,
  name,
  value,
  onChange,
  disabled = false,
  required = false,
}) {
  const [items, setItems] = useState([])

  useEffect(() => {
    let cancelled = false
    catalogApi
      .typeCodes(family)
      .then((res) => {
        if (!cancelled) setItems(Array.isArray(res?.items) ? res.items : [])
      })
      .catch(() => {
        if (!cancelled) setItems([])
      })
    return () => {
      cancelled = true
    }
  }, [family])

  useEffect(() => {
    if (!required || value || !items[0]?.code) return
    onChange({ target: { name, value: items[0].code, type: 'select-one' } })
  }, [items, name, onChange, required, value])

  const known = items.some((row) => row.code === value)
  return (
    <select
      name={name}
      value={value ?? ''}
      disabled={disabled}
      required={required}
      onChange={onChange}
    >
      {!required && <option value="">—</option>}
      {value && !known ? <option value={value}>{value}</option> : null}
      {items.map((row) => (
        <option key={row.code} value={row.code}>
          {row.name || row.code}
        </option>
      ))}
    </select>
  )
}
