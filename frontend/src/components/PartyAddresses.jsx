// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { domainsApi, salesApi, scmApi } from '../api/client'

const GOLD_KEYS = [
  'street2', 'street3', 'street4', 'street5', 'street6',
  'building', 'room', 'lot', 'locality', 'region', 'county',
  'latitude', 'longitude',
]

export function emptyAddressDraft() {
  return {
    street: '',
    streetNo: '',
    postalCode: '',
    city: '',
    countryCode: '',
    roleBilling: false,
    roleDelivery: false,
    roleRegistered: false,
    street2: '',
    street3: '',
    street4: '',
    street5: '',
    street6: '',
    building: '',
    room: '',
    lot: '',
    locality: '',
    region: '',
    county: '',
    latitude: '',
    longitude: '',
  }
}

export function addressHasContent(draft) {
  if (!draft) return false
  return [draft.street, draft.streetNo, draft.postalCode, draft.city, draft.countryCode]
    .some((value) => String(value || '').trim())
}

export function addressBody(draft, gold) {
  const body = {
    street: draft.street,
    streetNo: draft.streetNo || null,
    postalCode: draft.postalCode || null,
    city: draft.city,
    countryCode: draft.countryCode,
    roleBilling: !!draft.roleBilling,
    roleDelivery: !!draft.roleDelivery,
    roleRegistered: !!draft.roleRegistered,
  }
  if (gold) {
    GOLD_KEYS.forEach((key) => {
      const raw = draft[key]
      body[key] = raw === '' || raw == null ? null : raw
    })
  }
  return body
}

function apiFor(kind) {
  return kind === 'VENDOR' ? scmApi.vendors : salesApi.customers
}

function RoleChecks({ draft, onChange, disabled }) {
  const { t } = useTranslation('common')
  const roles = [
    ['roleBilling', t('addresses.billing', { defaultValue: 'Billing' })],
    ['roleDelivery', t('addresses.delivery', { defaultValue: 'Delivery' })],
    ['roleRegistered', t('addresses.registered', { defaultValue: 'Registered office' })],
  ]
  return (
    <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
      {roles.map(([key, label]) => (
        <label key={key} className="checkbox-label">
          <input
            type="checkbox"
            checked={!!draft[key]}
            disabled={disabled}
            onChange={(e) => onChange({ ...draft, [key]: e.target.checked })}
          />
          {label}
        </label>
      ))}
    </div>
  )
}

export function AddressFields({ draft, onChange, gold, disabled, countries }) {
  const { t } = useTranslation('common')
  const set = (key) => (e) => onChange({ ...draft, [key]: e.target.value })
  return (
    <>
      <RoleChecks draft={draft} onChange={onChange} disabled={disabled} />
      <div className="form-row-2">
        <label>
          {t('addresses.street', { defaultValue: 'Street' })}
          <input value={draft.street || ''} onChange={set('street')} disabled={disabled} />
        </label>
        <label>
          {t('addresses.number', { defaultValue: 'No.' })}
          <input value={draft.streetNo || ''} onChange={set('streetNo')} disabled={disabled} />
        </label>
      </div>
      <div className="form-row-2">
        <label>
          {t('addresses.postal', { defaultValue: 'Postal code' })}
          <input value={draft.postalCode || ''} onChange={set('postalCode')} disabled={disabled} />
        </label>
        <label>
          {t('addresses.city', { defaultValue: 'City' })}
          <input value={draft.city || ''} onChange={set('city')} disabled={disabled} />
        </label>
      </div>
      <label>
        {t('addresses.country', { defaultValue: 'Country' })}
        <select value={draft.countryCode || ''} onChange={set('countryCode')} disabled={disabled}>
          <option value="">—</option>
          {countries.map((c) => (
            <option key={c.code} value={c.code}>
              {c.code} — {c.name}
            </option>
          ))}
        </select>
      </label>
      {gold ? (
        <>
          {[2, 3, 4, 5, 6].map((n) => (
            <label key={n}>
              {t('addresses.streetLine', { defaultValue: 'Street line {{n}}', n })}
              <input value={draft[`street${n}`] || ''} onChange={set(`street${n}`)} disabled={disabled} />
            </label>
          ))}
          <div className="form-row-2">
            <label>
              {t('addresses.building', { defaultValue: 'Building' })}
              <input value={draft.building || ''} onChange={set('building')} disabled={disabled} />
            </label>
            <label>
              {t('addresses.room', { defaultValue: 'Room' })}
              <input value={draft.room || ''} onChange={set('room')} disabled={disabled} />
            </label>
          </div>
          <div className="form-row-2">
            <label>
              {t('addresses.latitude', { defaultValue: 'Latitude' })}
              <input value={draft.latitude || ''} onChange={set('latitude')} disabled={disabled} />
            </label>
            <label>
              {t('addresses.longitude', { defaultValue: 'Longitude' })}
              <input value={draft.longitude || ''} onChange={set('longitude')} disabled={disabled} />
            </label>
          </div>
        </>
      ) : null}
    </>
  )
}

function roleLabel(row, t) {
  const parts = []
  if (row.roleBilling) parts.push(t('addresses.billing', { defaultValue: 'Billing' }))
  if (row.roleDelivery) parts.push(t('addresses.delivery', { defaultValue: 'Delivery' }))
  if (row.roleRegistered) parts.push(t('addresses.registered', { defaultValue: 'Registered office' }))
  return parts.join(' · ')
}

export default function PartyAddresses({ kind, partyId, gold = false }) {
  const { t } = useTranslation('common')
  const [rows, setRows] = useState([])
  const [countries, setCountries] = useState([])
  const [draft, setDraft] = useState(() => emptyAddressDraft())
  const [open, setOpen] = useState(false)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  const load = () => {
    if (!partyId) return Promise.resolve()
    return apiFor(kind)
      .addresses(partyId)
      .then((res) => setRows(Array.isArray(res?.items) ? res.items : []))
      .catch((e) => setError(e.message || String(e)))
  }

  useEffect(() => {
    domainsApi
      .list('helper', 'Countries')
      .then((data) => setCountries(data.items || []))
      .catch(() => setCountries([]))
  }, [])

  useEffect(() => {
    load()
  }, [kind, partyId])

  const onAdd = async (e) => {
    e.preventDefault()
    setError(null)
    setBusy(true)
    try {
      await apiFor(kind).addAddress(partyId, addressBody(draft, gold))
      setDraft(emptyAddressDraft())
      setOpen(false)
      await load()
    } catch (err) {
      setError(err.message || String(err))
    } finally {
      setBusy(false)
    }
  }

  return (
    <section style={{ marginTop: '1rem' }}>
      <h3 className="section-label" style={{ marginTop: 0 }}>
        {t('addresses.title', { defaultValue: 'Addresses' })}
      </h3>
      {error ? <div className="banner-error">{error}</div> : null}
      {rows.length === 0 ? (
        <p className="muted">{t('addresses.empty', { defaultValue: 'No addresses yet.' })}</p>
      ) : (
        <ul className="inv-list">
          {rows.map((row) => (
            <li key={row.id}>
              <span>{row.line || row.name}</span>
              {roleLabel(row, t) ? <span className="muted"> · {roleLabel(row, t)}</span> : null}
            </li>
          ))}
        </ul>
      )}
      {open ? (
        <form className="form-grid" onSubmit={onAdd}>
          <AddressFields draft={draft} onChange={setDraft} gold={gold} disabled={busy} countries={countries} />
          <div className="toolbar">
            <button type="submit" className="btn btn-primary" disabled={busy}>
              {t('addresses.add', { defaultValue: 'Add address' })}
            </button>
            <button type="button" className="btn" onClick={() => setOpen(false)} disabled={busy}>
              {t('actions.cancel', { defaultValue: 'Cancel' })}
            </button>
          </div>
        </form>
      ) : (
        <button type="button" className="btn" onClick={() => setOpen(true)}>
          {t('addresses.add', { defaultValue: 'Add address' })}
        </button>
      )}
    </section>
  )
}
