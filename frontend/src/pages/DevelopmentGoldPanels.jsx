// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { loadJson } from '../api/client'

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
      style={{ display: 'flex', gap: 8, flexWrap: 'wrap', margin: '0.5rem 0' }}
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

const PATHS = [
  '/api/development/stage-gates',
  '/api/development/ip-records',
  '/api/development/test-markets',
  '/api/development/warranty-policies',
  '/api/development/recall-policies',
  '/api/development/design-authorities',
]

export function DevelopmentGoldPanels() {
  const [gold, setGold] = useState(false)
  const [data, setData] = useState({})
  useEffect(() => {
    fetch('/api/health', { credentials: 'include' })
      .then((r) => r.json())
      .then((d) => setGold(d.tier === 'GOLD'))
      .catch(() => setGold(false))
  }, [])
  const load = () => {
    Promise.all(PATHS.map((p) => loadJson(p).catch(() => []))).then((lists) => {
      const next = {}
      PATHS.forEach((p, i) => { next[p] = lists[i] })
      setData(next)
    })
  }
  useEffect(() => { if (gold) load() }, [gold])
  if (!gold) return null
  const list = (path) => data[path] || []
  const post = (path) => async (values) => { await loadJson(path, { method: 'POST', body: values }); load() }
  return (
    <section style={{ marginBottom: '1rem' }}>
      <h2>Stage gates</h2>
      <p className="muted">Gate is IDEA, LAUNCH, or RETIRE. Status is OPEN or PASSED. The site note is text. A gate does not retire a catalogue item.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'gate', label: 'IDEA, LAUNCH, or RETIRE' }, { name: 'siteNote', label: 'Site' }, { name: 'gateStatus', label: 'OPEN or PASSED' }]}
        onSubmit={post('/api/development/stage-gates')}
      />
      <ul className="inv-list">
        {list('/api/development/stage-gates').map((r) => <li key={r.id}>{r.gate} · {r.name} · {r.gateStatus}</li>)}
      </ul>
      <h2>IP and regulatory records</h2>
      <p className="muted">Kind is PATENT, COPYRIGHT, or REGULATORY. This does not file.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'recordKind', label: 'Kind' }, { name: 'citation', label: 'Citation' }, { name: 'reviewNote', label: 'Review' }]}
        onSubmit={post('/api/development/ip-records')}
      />
      <ul className="inv-list">
        {list('/api/development/ip-records').map((r) => <li key={r.id}>{r.recordKind} · {r.name}</li>)}
      </ul>
      <h2>Test market</h2>
      <p className="muted">A plan and a result you type. This does not run a trial.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'planNote', label: 'Plan' }, { name: 'resultNote', label: 'Result' }]}
        onSubmit={post('/api/development/test-markets')}
      />
      <ul className="inv-list">
        {list('/api/development/test-markets').map((r) => <li key={r.id}>{r.name}</li>)}
      </ul>
      <h2>Warranty and recall policy</h2>
      <p className="muted">These are the definitions. A warranty claim and a recall stay on After-sales.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Warranty policy' }, { name: 'termsNote', label: 'Terms' }]}
        onSubmit={post('/api/development/warranty-policies')}
      />
      <AddForm
        fields={[{ name: 'name', label: 'Recall policy' }, { name: 'strategyNote', label: 'Strategy' }]}
        onSubmit={post('/api/development/recall-policies')}
      />
      <ul className="inv-list">
        {list('/api/development/warranty-policies').map((r) => <li key={`w${r.id}`}>Warranty · {r.name}</li>)}
        {list('/api/development/recall-policies').map((r) => <li key={`r${r.id}`}>Recall · {r.name}</li>)}
      </ul>
      <h2>Design authority</h2>
      <p className="muted">Stage is ENGINEERING, QUOTE, SELL, PROCURE, MAKE, DELIVER, or SERVICE. This does not change the bill of materials stage.</p>
      <AddForm
        fields={[{ name: 'stageName', label: 'Stage' }, { name: 'holder', label: 'Holder' }, { name: 'handoffNote', label: 'Hand-off' }]}
        onSubmit={post('/api/development/design-authorities')}
      />
      <ul className="inv-list">
        {list('/api/development/design-authorities').map((r) => <li key={r.id}>{r.stageName} · {r.holder}</li>)}
      </ul>
    </section>
  )
}
