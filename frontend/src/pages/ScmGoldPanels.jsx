// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { loadJson } from '../api/client'
import AddForm from '../components/GoldAddForm'

export function DeliveryGoldPanels() {
  const [gold, setGold] = useState(false)
  const [runs, setRuns] = useState([])
  const [dispatches, setDispatches] = useState([])
  useEffect(() => {
    fetch('/api/health', { credentials: 'include' })
      .then((r) => r.json())
      .then((d) => setGold(d.tier === 'GOLD'))
      .catch(() => setGold(false))
  }, [])
  const load = () => {
    loadJson('/api/delivery/runs').then(setRuns).catch(() => {})
    loadJson('/api/delivery/dispatches').then(setDispatches).catch(() => {})
  }
  useEffect(() => { if (gold) load() }, [gold])
  if (!gold) return null
  return (
    <section style={{ marginBottom: '1rem' }}>
      <h2>Running the delivery system</h2>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'reference', label: 'Reference' }, { name: 'runState', label: 'RUNNING or STOPPED' }]}
        onSubmit={async (values) => { await loadJson('/api/delivery/runs', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {runs.map((r) => <li key={r.id}>{r.name} · {r.runState}{r.reference ? ` · ${r.reference}` : ''}</li>)}
      </ul>
      <h2>Multi-resource dispatch</h2>
      <p className="muted">Name every resource on one dispatch, separated by commas.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'resources', label: 'Resources' }]}
        onSubmit={async (values) => { await loadJson('/api/delivery/dispatches', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {dispatches.map((r) => <li key={r.id}>{r.name} · {r.resources}</li>)}
      </ul>
    </section>
  )
}

export default function AdvancedScmDesk() {
  const [credits, setCredits] = useState([])
  const [installed, setInstalled] = useState([])
  const [iboms, setIboms] = useState([])
  const [catalogue, setCatalogue] = useState([])
  const load = () => {
    loadJson('/api/scm/sla-credits').then(setCredits).catch(() => {})
    loadJson('/api/scm/installed').then(setInstalled).catch(() => {})
    loadJson('/api/scm/iboms').then(setIboms).catch(() => {})
    loadJson('/api/catalogue/items').then((body) => {
      setCatalogue(Array.isArray(body) ? body : (body?.items || body?.content || []))
    }).catch(() => {})
  }
  useEffect(load, [])
  return (
    <div className="page">
      <header className="page-head"><h1>Advanced SCM</h1></header>
      <h2>SLA credits</h2>
      <p className="muted">A credit note for a tier. It does not post to the ledger.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'tier', label: 'Tier' }, { name: 'creditAmount', label: 'Credit' }, { name: 'note', label: 'Note' }]}
        onSubmit={async (values) => { await loadJson('/api/scm/sla-credits', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {credits.map((r) => <li key={r.id}>{r.name}{r.tier ? ` · ${r.tier}` : ''}{r.creditAmount ? ` · ${r.creditAmount}` : ''}</li>)}
      </ul>
      <h2>Installed configuration</h2>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'site', label: 'Site' }, { name: 'note', label: 'Note' }, { name: 'bomId', label: 'Installed bill', options: iboms.map((b) => ({ value: b.id, label: b.name })) }]}
        existing={installed}
        onSubmit={async (values) => { await loadJson('/api/scm/installed', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {installed.map((r) => <li key={r.id}>{r.name}{r.site ? ` · ${r.site}` : ''}{r.bomId ? ` · iBOM ${r.bomId}` : ''}</li>)}
      </ul>
      <h2>Installed bill (iBOM)</h2>
      <p className="muted">Starts an installed bill on the existing bill of materials. Pick the catalogue item by name. Level stays within the 12-level rule.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'catalogueItemId', label: 'Catalogue item', options: catalogue.map((c) => ({ value: c.id, label: c.name })) }]}
        existing={iboms}
        onSubmit={async (values) => { await loadJson('/api/scm/iboms', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {iboms.map((r) => <li key={r.id}>{r.name} · {r.bomStage} · level {r.structureLevel}</li>)}
      </ul>
    </div>
  )
}
