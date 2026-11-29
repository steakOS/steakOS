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

function useGoldList(path) {
  const [gold, setGold] = useState(false)
  const [rows, setRows] = useState([])
  useEffect(() => {
    fetch('/api/health', { credentials: 'include' })
      .then((r) => r.json())
      .then((d) => setGold(d.tier === 'GOLD'))
      .catch(() => setGold(false))
  }, [])
  const load = () => loadJson(path).then(setRows).catch(() => {})
  useEffect(() => { if (gold) load() }, [gold, path])
  return { gold, rows, load }
}

export function ShopFloorPlanPanels() {
  const demand = useGoldList('/api/scm/demand-plans')
  const schedule = useGoldList('/api/scm/master-schedules')
  if (!demand.gold) return null
  return (
    <section style={{ marginBottom: '1rem' }}>
      <h2>Demand and materials</h2>
      <p className="muted">Demand for a period and the materials that cover it. This does not run MRP.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'period', label: 'Period' }, { name: 'demandNote', label: 'Demand' }, { name: 'materialsNote', label: 'Materials' }]}
        onSubmit={async (values) => { await loadJson('/api/scm/demand-plans', { method: 'POST', body: values }); demand.load() }}
      />
      <ul className="inv-list">
        {demand.rows.map((r) => <li key={r.id}>{r.name}{r.period ? ` · ${r.period}` : ''}{r.demandNote ? ` · ${r.demandNote}` : ''}</li>)}
      </ul>
      <h2>Master production schedule</h2>
      <p className="muted">What will be made in the period. This does not schedule a machine.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'period', label: 'Period' }, { name: 'itemNote', label: 'What is made' }]}
        onSubmit={async (values) => { await loadJson('/api/scm/master-schedules', { method: 'POST', body: values }); schedule.load() }}
      />
      <ul className="inv-list">
        {schedule.rows.map((r) => <li key={r.id}>{r.name}{r.period ? ` · ${r.period}` : ''}{r.itemNote ? ` · ${r.itemNote}` : ''}</li>)}
      </ul>
    </section>
  )
}

export function BuyersPlanPanels() {
  const dist = useGoldList('/api/scm/distribution-plans')
  const warehouses = useGoldList('/api/scm/warehouses')
  const miles = useGoldList('/api/scm/last-mile')
  if (!dist.gold) return null
  return (
    <section style={{ marginBottom: '1rem' }}>
      <h2>Distribution planning</h2>
      <p className="muted">Where finished goods should sit. Not a constraints solver.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'period', label: 'Period' }, { name: 'note', label: 'Note' }]}
        onSubmit={async (values) => { await loadJson('/api/scm/distribution-plans', { method: 'POST', body: values }); dist.load() }}
      />
      <ul className="inv-list">
        {dist.rows.map((r) => <li key={r.id}>{r.name}{r.period ? ` · ${r.period}` : ''}</li>)}
      </ul>
      <h2>Warehouses</h2>
      <p className="muted">Name each warehouse. One of them may coordinate the others. This does not move stock.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'site', label: 'Site' }, { name: 'coordinatesWith', label: 'Coordinates with' }]}
        onSubmit={async (values) => { await loadJson('/api/scm/warehouses', { method: 'POST', body: values }); warehouses.load() }}
      />
      <ul className="inv-list">
        {warehouses.rows.map((r) => <li key={r.id}>{r.name}{r.site ? ` · ${r.site}` : ''}{r.coordinatesWith ? ` · coordinates with ${r.coordinatesWith}` : ''}</li>)}
      </ul>
      <h2>Last mile</h2>
      <p className="muted">The last hand-off. Not a carrier network.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'destination', label: 'Destination' }, { name: 'note', label: 'Note' }]}
        onSubmit={async (values) => { await loadJson('/api/scm/last-mile', { method: 'POST', body: values }); miles.load() }}
      />
      <ul className="inv-list">
        {miles.rows.map((r) => <li key={r.id}>{r.name}{r.destination ? ` · ${r.destination}` : ''}</li>)}
      </ul>
    </section>
  )
}
