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
  '/api/strategy/factors',
  '/api/strategy/assessments',
  '/api/strategy/restructures',
  '/api/strategy/initiatives',
  '/api/strategy/unit-strategies',
  '/api/strategy/experience-strategies',
  '/api/strategy/strategy-messages',
  '/api/strategy/business-models',
]

export function StrategyGoldPanels() {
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
      <h2>Typed factors</h2>
      <p className="muted">Type is ECONOMIC, POLITICAL, TECHNOLOGY, DEMOGRAPHIC, SOCIAL, ECOLOGICAL, IP, or IP_ACQUISITION. The score is what you type. The unit name does not create a company.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Factor' }, { name: 'factorType', label: 'Type' }, { name: 'score', label: 'Score' }, { name: 'unitName', label: 'Unit' }]}
        onSubmit={post('/api/strategy/factors')}
      />
      <ul className="inv-list">
        {list('/api/strategy/factors').map((r) => <li key={r.id}>{r.factorType} · {r.name}{r.score ? ` · ${r.score}` : ''}{r.unitName ? ` · ${r.unitName}` : ''}</li>)}
      </ul>
      <h2>Internal assessment</h2>
      <p className="muted">Kind is ORGANIZATION, OPERATIONS, PROCESS_BASELINE, SYSTEMS, FINANCIAL, or COMPETENCY. A financial finding does not read the ledger.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'assessmentKind', label: 'Kind' }, { name: 'finding', label: 'Finding' }]}
        onSubmit={post('/api/strategy/assessments')}
      />
      <ul className="inv-list">
        {list('/api/strategy/assessments').map((r) => <li key={r.id}>{r.assessmentKind} · {r.name}</li>)}
      </ul>
      <h2>Restructuring</h2>
      <p className="muted">Kind is OPPORTUNITY, DUE_DILIGENCE, ACQUISITION, MERGER, DEMERGER, or DIVESTITURE. This note does not open a second company or a second set of books.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'dealKind', label: 'Kind' }, { name: 'impactNote', label: 'Impact' }]}
        onSubmit={post('/api/strategy/restructures')}
      />
      <ul className="inv-list">
        {list('/api/strategy/restructures').map((r) => <li key={r.id}>{r.dealKind} · {r.name}</li>)}
      </ul>
      <h2>Initiatives</h2>
      <p className="muted">Phase is SELECT, RANK, MEASURE, REVIEW, or REFINE. This does not start a project.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Initiative' }, { name: 'phase', label: 'Phase' }, { name: 'note', label: 'Note' }]}
        onSubmit={post('/api/strategy/initiatives')}
      />
      <ul className="inv-list">
        {list('/api/strategy/initiatives').map((r) => <li key={r.id}>{r.name} · {r.phase}</li>)}
      </ul>
      <h2>Unit and customer experience</h2>
      <p className="muted">A unit strategy, a customer promise, and a message. Audience is INTERNAL or EXTERNAL. The message is not sent.</p>
      <AddForm
        fields={[{ name: 'unitName', label: 'Unit' }, { name: 'strategyNote', label: 'Strategy' }, { name: 'competencyNote', label: 'Competency' }]}
        onSubmit={post('/api/strategy/unit-strategies')}
      />
      <AddForm
        fields={[{ name: 'name', label: 'Experience' }, { name: 'promiseNote', label: 'Promise' }]}
        onSubmit={post('/api/strategy/experience-strategies')}
      />
      <AddForm
        fields={[{ name: 'audience', label: 'INTERNAL or EXTERNAL' }, { name: 'messageNote', label: 'Message' }]}
        onSubmit={post('/api/strategy/strategy-messages')}
      />
      <ul className="inv-list">
        {list('/api/strategy/unit-strategies').map((r) => <li key={`u${r.id}`}>{r.unitName}</li>)}
        {list('/api/strategy/experience-strategies').map((r) => <li key={`e${r.id}`}>{r.name}</li>)}
        {list('/api/strategy/strategy-messages').map((r) => <li key={`m${r.id}`}>{r.audience} · {r.messageNote}</li>)}
      </ul>
      <h2>Business models</h2>
      <p className="muted">DRAFT or ACCEPTED. The governance note is the change control. This does not run a workflow.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Model' }, { name: 'variantNote', label: 'Variant' }, { name: 'governanceNote', label: 'Governance' }, { name: 'modelStatus', label: 'DRAFT or ACCEPTED' }]}
        onSubmit={post('/api/strategy/business-models')}
      />
      <ul className="inv-list">
        {list('/api/strategy/business-models').map((r) => <li key={r.id}>{r.name} · {r.modelStatus}</li>)}
      </ul>
    </section>
  )
}
