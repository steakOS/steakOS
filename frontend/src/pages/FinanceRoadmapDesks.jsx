// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { loadJson } from '../api/client'

function DeskFrame({ title, hint, children }) {
  return (
    <div className="page">
      <header className="page-head">
        <h1>{title}</h1>
      </header>
      <p className="muted">{hint}</p>
      {children}
    </div>
  )
}

function AddForm({ fields, onSubmit }) {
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
      {fields.map((f) => (
        <input
          key={f.name}
          aria-label={f.label}
          placeholder={f.label}
          value={values[f.name] || ''}
          onChange={(e) => setValues((v) => ({ ...v, [f.name]: e.target.value }))}
        />
      ))}
      <button type="submit" className="btn btn-primary">Add</button>
      {err ? <span className="banner-warn">{err}</span> : null}
    </form>
  )
}

export function FixedAssetsDesk() {
  const { t } = useTranslation('common')
  const [assets, setAssets] = useState([])
  const [runs, setRuns] = useState([])
  const load = () => {
    loadJson('/api/finance/fixed-assets').then(setAssets).catch(() => {})
    loadJson('/api/finance/depreciation-runs').then(setRuns).catch(() => {})
  }
  useEffect(load, [])
  const nameOf = (id) => assets.find((a) => String(a.id) === String(id))?.name || id
  return (
    <DeskFrame
      title={t('features.fixedAssetsDesk', { defaultValue: 'Fixed assets' })}
      hint="Name the asset, then record a depreciation run for a period. This does not calculate depreciation."
    >
      <h2>Assets</h2>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'cost', label: 'Cost' }, { name: 'usefulLifeMonths', label: 'Life in months' }]}
        onSubmit={async (values) => { await loadJson('/api/finance/fixed-assets', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {assets.map((a) => <li key={a.id}>{a.name}{a.cost != null ? ` · ${a.cost}` : ''}{a.usefulLifeMonths ? ` · ${a.usefulLifeMonths} months` : ''}</li>)}
      </ul>
      <h2>Depreciation runs</h2>
      <AddForm
        fields={[{ name: 'fixedAssetId', label: 'Asset id' }, { name: 'period', label: 'Period' }, { name: 'amount', label: 'Amount' }]}
        onSubmit={async (values) => { await loadJson('/api/finance/depreciation-runs', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {runs.map((r) => <li key={r.id}>{nameOf(r.fixedAssetId)} · {r.period} · {r.amount}</li>)}
      </ul>
    </DeskFrame>
  )
}

export function TaxDesk() {
  const { t } = useTranslation('common')
  const [rows, setRows] = useState([])
  const load = () => loadJson('/api/finance/tax-filings').then(setRows).catch(() => {})
  useEffect(load, [])
  return (
    <DeskFrame
      title={t('features.taxDesk', { defaultValue: 'Tax' })}
      hint="A filing for a period. Draft or filed. This does not calculate tax. VAT stays on Finance."
    >
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'period', label: 'Period' }, { name: 'filingState', label: 'DRAFT or FILED' }, { name: 'note', label: 'Note' }]}
        onSubmit={async (values) => { await loadJson('/api/finance/tax-filings', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {rows.map((r) => <li key={r.id}>{r.name} · {r.period} · {r.filingState}{r.note ? ` · ${r.note}` : ''}</li>)}
      </ul>
    </DeskFrame>
  )
}

export function TreasuryHedgePanel() {
  const [rows, setRows] = useState([])
  const load = () => loadJson('/api/finance/hedges').then(setRows).catch(() => {})
  useEffect(load, [])
  return (
    <section style={{ margin: '0.5rem 0 1rem' }}>
      <h2>Hedge treasury</h2>
      <p className="muted">A hedge note next to the treasury accounts. Not a trading book.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'instrument', label: 'Instrument' }, { name: 'notional', label: 'Notional' }, { name: 'note', label: 'Note' }]}
        onSubmit={async (values) => { await loadJson('/api/finance/hedges', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {rows.map((r) => <li key={r.id}>{r.name}{r.instrument ? ` · ${r.instrument}` : ''}{r.notional ? ` · ${r.notional}` : ''}</li>)}
      </ul>
    </section>
  )
}
