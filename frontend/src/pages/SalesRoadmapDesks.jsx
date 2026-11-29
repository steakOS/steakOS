// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { loadJson, salesApi } from '../api/client'

function DeskFrame({ title, children }) {
  return (
    <div className="page">
      <header className="page-head">
        <h1>{title}</h1>
      </header>
      {children}
    </div>
  )
}

function RowForm({ fields, onSubmit }) {
  const [values, setValues] = useState({})
  const [err, setErr] = useState('')
  return (
    <form
      onSubmit={async (e) => {
        e.preventDefault()
        setErr('')
        try {
          await onSubmit(values)
          setValues({})
        } catch (ex) {
          setErr(ex.message || String(ex))
        }
      }}
      style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '0.75rem 0' }}
    >
      {fields.map((f) =>
        f.options ? (
          <select
            key={f.name}
            aria-label={f.label}
            value={values[f.name] || f.options[0].value}
            onChange={(e) => setValues((v) => ({ ...v, [f.name]: e.target.value }))}
          >
            {f.options.map((o) => (
              <option key={o.value} value={o.value}>{o.label}</option>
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
        ),
      )}
      <button type="submit" className="btn btn-primary">Add</button>
      {err ? <span className="banner-warn">{err}</span> : null}
    </form>
  )
}

export function CustomersDesk() {
  const { t } = useTranslation('common')
  const [rows, setRows] = useState([])
  const [err, setErr] = useState('')

  const load = () => {
    salesApi.customers.list({ max: 500 }).then((d) => setRows(d.items || d || [])).catch((e) => setErr(e.message || String(e)))
  }
  useEffect(load, [])

  const nameOf = (id) => rows.find((r) => String(r.id) === String(id))?.name

  return (
    <DeskFrame title={t('features.customersDesk', { defaultValue: 'Customers' })}>
      <p className="muted">{t('features.customersDeskHint', { defaultValue: 'Account hierarchy. A customer may name a parent customer.' })}</p>
      {err ? <p className="banner-warn">{err}</p> : null}
      <ul className="inv-list">
        {rows.map((r) => (
          <li key={r.id} style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
            <strong>{r.name}</strong>
            <span className="muted">{r.parentCustomerId ? nameOf(r.parentCustomerId) || r.parentCustomerId : '—'}</span>
            <select
              aria-label={`Parent of ${r.name}`}
              value={r.parentCustomerId || ''}
              onChange={async (e) => {
                const parentCustomerId = e.target.value ? Number(e.target.value) : null
                await salesApi.customers.update(r.id, { parentCustomerId })
                load()
              }}
            >
              <option value="">No parent</option>
              {rows.filter((o) => o.id !== r.id).map((o) => (
                <option key={o.id} value={o.id}>{o.name}</option>
              ))}
            </select>
          </li>
        ))}
      </ul>
    </DeskFrame>
  )
}

function Collection({ title, hint, path, fields, line }) {
  const [rows, setRows] = useState([])
  const [err, setErr] = useState('')
  const load = () => loadJson(path).then(setRows).catch((e) => setErr(e.message || String(e)))
  useEffect(() => { load() }, [path])
  return (
    <section style={{ marginTop: '1.25rem' }}>
      <h2>{title}</h2>
      <p className="muted">{hint}</p>
      {err ? <p className="banner-warn">{err}</p> : null}
      <RowForm
        fields={fields}
        onSubmit={async (values) => {
          await loadJson(path, { method: 'POST', body: values })
          await load()
        }}
      />
      <ul className="inv-list">
        {rows.map((r) => <li key={r.id}>{line(r)}</li>)}
      </ul>
    </section>
  )
}

export function GoToMarketDesk() {
  const { t } = useTranslation('common')
  return (
    <DeskFrame title={t('features.gtmDesk', { defaultValue: 'go-to-Market' })}>
      <Collection
        title="Modes"
        hint="Field, digital, or outlet."
        path="/api/sales/channels"
        fields={[
          { name: 'name', label: 'Name' },
          { name: 'mode', label: 'Mode', options: [
            { value: 'FIELD', label: 'Field' },
            { value: 'DIGITAL', label: 'Digital' },
            { value: 'OUTLET', label: 'Outlet' },
          ] },
        ]}
        line={(r) => `${r.name} · ${r.mode}`}
      />
      <Collection
        title="Showroom"
        hint="A named storefront."
        path="/api/sales/storefronts"
        fields={[{ name: 'name', label: 'Name' }, { name: 'url', label: 'Address' }]}
        line={(r) => `${r.name}${r.url ? ` · ${r.url}` : ''}`}
      />
      <Collection
        title="Partners"
        hint="A named partner."
        path="/api/sales/partners"
        fields={[{ name: 'name', label: 'Name' }, { name: 'role', label: 'Role' }]}
        line={(r) => `${r.name}${r.role ? ` · ${r.role}` : ''}`}
      />
    </DeskFrame>
  )
}

export function CpqDesk() {
  const { t } = useTranslation('common')
  return (
    <DeskFrame title={t('features.cpqDesk', { defaultValue: 'CPQ' })}>
      <Collection
        title="Configure-price-quote"
        hint="A named configuration and a price note. Not a rules engine."
        path="/api/sales/cpq"
        fields={[
          { name: 'name', label: 'Name' },
          { name: 'choices', label: 'Choices' },
          { name: 'priceNote', label: 'Price note' },
        ]}
        line={(r) => `${r.name}${r.priceNote ? ` · ${r.priceNote}` : ''}${r.choices ? ` · ${r.choices}` : ''}`}
      />
    </DeskFrame>
  )
}
