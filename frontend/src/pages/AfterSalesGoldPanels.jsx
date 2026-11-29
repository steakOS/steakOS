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

export function AfterSalesGoldPanels() {
  const [gold, setGold] = useState(false)
  const [jobs, setJobs] = useState([])
  const [recalls, setRecalls] = useState([])
  const [queues, setQueues] = useState([])
  useEffect(() => {
    fetch('/api/health', { credentials: 'include' })
      .then((r) => r.json())
      .then((d) => setGold(d.tier === 'GOLD'))
      .catch(() => setGold(false))
  }, [])
  const load = () => {
    loadJson('/api/aftersales/field-jobs').then(setJobs).catch(() => {})
    loadJson('/api/aftersales/recalls').then(setRecalls).catch(() => {})
    loadJson('/api/aftersales/contact-queues').then(setQueues).catch(() => {})
  }
  useEffect(() => { if (gold) load() }, [gold])
  if (!gold) return null
  return (
    <section style={{ marginBottom: '1rem' }}>
      <h2>Field jobs</h2>
      <p className="muted">A visit to the product. Schedule it, mark it on site, or mark it done. This does not run a mobile workforce.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'site', label: 'Site' }, { name: 'whenNote', label: 'When' }, { name: 'jobState', label: 'SCHEDULED, ON_SITE, or DONE' }]}
        onSubmit={async (values) => { await loadJson('/api/aftersales/field-jobs', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {jobs.map((r) => <li key={r.id}>{r.name}{r.site ? ` · ${r.site}` : ''} · {r.jobState}</li>)}
      </ul>
      <h2>Recalls</h2>
      <p className="muted">Open a recall, note the hazard and the message, then close it. This does not file a regulatory report.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'productNote', label: 'Product' }, { name: 'hazardNote', label: 'Hazard' }, { name: 'recallState', label: 'INITIATED, COMMUNICATING, or CLOSED' }]}
        onSubmit={async (values) => { await loadJson('/api/aftersales/recalls', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {recalls.map((r) => <li key={r.id}>{r.name}{r.productNote ? ` · ${r.productNote}` : ''} · {r.recallState}</li>)}
      </ul>
      <h2>Contact queues</h2>
      <p className="muted">Contacts waiting for a person. Name the queue and the channel. This does not route the next call.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'channel', label: 'Channel' }, { name: 'waitingCount', label: 'Waiting' }]}
        onSubmit={async (values) => { await loadJson('/api/aftersales/contact-queues', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {queues.map((r) => <li key={r.id}>{r.name}{r.channel ? ` · ${r.channel}` : ''} · {r.waitingCount ?? 0} waiting</li>)}
      </ul>
    </section>
  )
}
