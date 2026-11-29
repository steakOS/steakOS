// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { loadJson } from '../api/client'
import AddForm from '../components/GoldAddForm'

export function ShopFloorRoutePanels() {
  const [gold, setGold] = useState(false)
  const [routes, setRoutes] = useState([])
  const [steps, setSteps] = useState([])
  const [reports, setReports] = useState([])
  useEffect(() => {
    fetch('/api/health', { credentials: 'include' })
      .then((r) => r.json())
      .then((d) => setGold(d.tier === 'GOLD'))
      .catch(() => setGold(false))
  }, [])
  const load = () => {
    loadJson('/api/scm/routings').then(setRoutes).catch(() => {})
    loadJson('/api/scm/route-steps').then(setSteps).catch(() => {})
    loadJson('/api/scm/mes/reports').then(setReports).catch(() => {})
  }
  useEffect(() => { if (gold) load() }, [gold])
  if (!gold) return null
  const routeName = (id) => routes.find((r) => String(r.id) === String(id))?.name || id
  return (
    <section style={{ marginBottom: '1rem' }}>
      <h2>Routing</h2>
      <p className="muted">The ordered steps to make something. This does not schedule a machine. APQC calls this executing the line schedule.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Routing name' }, { name: 'productNote', label: 'Product' }]}
        existing={routes}
        onSubmit={async (values) => { await loadJson('/api/scm/routings', { method: 'POST', body: values }); load() }}
      />
      <AddForm
        fields={[{ name: 'routeId', label: 'Routing', options: routes.map((r) => ({ value: r.id, label: r.name })) }, { name: 'sequenceNo', label: 'Sequence' }, { name: 'workCenter', label: 'Work center' }, { name: 'instruction', label: 'Instruction' }]}
        onSubmit={async (values) => { await loadJson('/api/scm/route-steps', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {routes.map((r) => <li key={r.id}>{r.name}{r.productNote ? ` · ${r.productNote}` : ''}</li>)}
        {steps.map((s) => <li key={`s${s.id}`}>{routeName(s.routeId)} · {s.sequenceNo} · {s.workCenter || '—'}{s.instruction ? ` · ${s.instruction}` : ''}</li>)}
      </ul>
      <h2>MES report</h2>
      <p className="muted">A shop-floor system can post the same row to /api/scm/mes/reports. This is not an APQC process and it does not run the plant.</p>
      <AddForm
        fields={[{ name: 'routeStepId', label: 'Step', options: steps.map((s) => ({ value: s.id, label: `${routeName(s.routeId)} · ${s.sequenceNo}` })) }, { name: 'reportState', label: 'STARTED or DONE' }, { name: 'note', label: 'Note' }]}
        onSubmit={async (values) => { await loadJson('/api/scm/mes/reports', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {reports.map((r) => <li key={r.id}>Step {r.routeStepId} · {r.reportState}{r.note ? ` · ${r.note}` : ''}</li>)}
      </ul>
    </section>
  )
}
