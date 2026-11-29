// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { loadJson } from '../api/client'
import AddForm from '../components/GoldAddForm'

function Rows({ rows }) {
  if (!rows.length) return null
  return (
    <ul className="inv-list">
      {rows.map((text, i) => <li key={i}>{text}</li>)}
    </ul>
  )
}

const LOAD = {
  processes: ['/api/capability/process-measures', '/api/capability/process-improvements'],
  standards: ['/api/capability/kpis', '/api/capability/kpi-readings'],
  knowledge: ['/api/capability/knowledge-capabilities', '/api/capability/taxonomy'],
  changes: ['/api/capability/change-programs'],
  quality: [
    '/api/capability/quality-systems',
    '/api/capability/quality-controls',
    '/api/capability/ehs-standards',
    '/api/capability/ehs-programs',
    '/api/capability/ehs-capabilities',
  ],
  analytics: ['/api/capability/kpis', '/api/capability/kpi-readings', '/api/capability/analytics-projects'],
}

export function CapabilityGoldPanels({ which }) {
  const [gold, setGold] = useState(false)
  const [data, setData] = useState({})
  useEffect(() => {
    fetch('/api/health', { credentials: 'include' })
      .then((r) => r.json())
      .then((d) => setGold(d.tier === 'GOLD'))
      .catch(() => setGold(false))
  }, [])
  const load = () => {
    const paths = LOAD[which] || []
    Promise.all(paths.map((p) => loadJson(p).catch(() => []))).then((lists) => {
      const next = {}
      paths.forEach((p, i) => { next[p] = lists[i] })
      setData(next)
    })
  }
  useEffect(() => { if (gold) load() }, [gold, which])
  if (!gold) return null
  const list = (path) => data[path] || []
  const post = (path) => async (values) => { await loadJson(path, { method: 'POST', body: values }); load() }
  const kpiName = (id) => list('/api/capability/kpis').find((k) => String(k.id) === String(id))?.name || id
  const systemName = (id) => list('/api/capability/quality-systems').find((k) => String(k.id) === String(id))?.name || id
  const programName = (id) => list('/api/capability/ehs-programs').find((k) => String(k.id) === String(id))?.name || id
  const termName = (id) => list('/api/capability/taxonomy').find((k) => String(k.id) === String(id))?.name || id

  if (which === 'processes') {
    return (
      <section style={{ marginBottom: '1rem' }}>
        <h2>Process measurement</h2>
        <p className="muted">Type a measure and an improvement next to the map. This list is the view. It does not draw a chart and it does not calculate.</p>
        <AddForm
          fields={[{ name: 'processName', label: 'Process' }, { name: 'measureName', label: 'Measure' }, { name: 'measureValue', label: 'Value' }, { name: 'period', label: 'Period' }]}
          onSubmit={post('/api/capability/process-measures')}
        />
        <AddForm
          fields={[{ name: 'name', label: 'Improvement' }, { name: 'processName', label: 'Process' }, { name: 'actionNote', label: 'Action' }]}
          onSubmit={post('/api/capability/process-improvements')}
        />
        <Rows rows={[
          ...list('/api/capability/process-measures').map((r) => `${r.processName} · ${r.measureName}${r.measureValue ? ` · ${r.measureValue}` : ''}${r.period ? ` · ${r.period}` : ''}`),
          ...list('/api/capability/process-improvements').map((r) => `Improvement ${r.name}${r.processName ? ` · ${r.processName}` : ''}`),
        ]} />
      </section>
    )
  }
  if (which === 'standards' || which === 'analytics') {
    return (
      <section style={{ marginBottom: '1rem' }}>
        <h2>KPI fabric</h2>
        <p className="muted">Name a KPI and type a reading. The same list is on Standards and on Analytics. It does not use the live catalogue tiles.</p>
        <AddForm
          fields={[{ name: 'name', label: 'KPI' }, { name: 'processNote', label: 'Process' }, { name: 'target', label: 'Target' }, { name: 'unit', label: 'Unit' }, { name: 'benchmarkNote', label: 'Benchmark' }]}
          existing={list('/api/capability/kpis')}
          onSubmit={post('/api/capability/kpis')}
        />
        <AddForm
          fields={[{ name: 'kpiId', label: 'KPI', options: list('/api/capability/kpis').map((k) => ({ value: k.id, label: k.name })) }, { name: 'period', label: 'Period' }, { name: 'readingValue', label: 'Value' }]}
          onSubmit={post('/api/capability/kpi-readings')}
        />
        <Rows rows={[
          ...list('/api/capability/kpis').map((r) => `${r.name}${r.target ? ` · target ${r.target}` : ''}${r.unit ? ` ${r.unit}` : ''}`),
          ...list('/api/capability/kpi-readings').map((r) => `${kpiName(r.kpiId)}${r.period ? ` · ${r.period}` : ''}${r.readingValue ? ` · ${r.readingValue}` : ''}`),
        ]} />
        {which === 'analytics' ? (
          <>
            <h2>Analytics projects</h2>
            <p className="muted">A hypothesis, a model note, and a report note. DRAFT or REPORTED. This does not run a model.</p>
            <AddForm
              fields={[{ name: 'name', label: 'Project' }, { name: 'hypothesis', label: 'Hypothesis' }, { name: 'modelNote', label: 'Model note' }, { name: 'reportNote', label: 'Report note' }, { name: 'projectStatus', label: 'DRAFT or REPORTED' }]}
              onSubmit={post('/api/capability/analytics-projects')}
            />
            <Rows rows={list('/api/capability/analytics-projects').map((r) => `${r.name} · ${r.projectStatus}`)} />
          </>
        ) : null}
      </section>
    )
  }
  if (which === 'knowledge') {
    return (
      <section style={{ marginBottom: '1rem' }}>
        <h2>Knowledge management</h2>
        <p className="muted">A strategy and a gap. Knowledge areas stay as they are. This is not a content store.</p>
        <AddForm
          fields={[{ name: 'name', label: 'Name' }, { name: 'strategyNote', label: 'Strategy' }, { name: 'gapNote', label: 'Gap' }]}
          onSubmit={post('/api/capability/knowledge-capabilities')}
        />
        <h2>Enterprise taxonomy</h2>
        <p className="muted">A term, an optional parent id, and the system of record. Content rails stay as they are.</p>
        <AddForm
          fields={[{ name: 'name', label: 'Term' }, { name: 'parentId', label: 'Parent', options: list('/api/capability/taxonomy').map((t) => ({ value: t.id, label: t.name })) }, { name: 'systemOfRecord', label: 'System of record' }]}
          existing={list('/api/capability/taxonomy')}
          onSubmit={post('/api/capability/taxonomy')}
        />
        <Rows rows={[
          ...list('/api/capability/knowledge-capabilities').map((r) => r.name),
          ...list('/api/capability/taxonomy').map((r) => `${r.name}${r.parentId ? ` · under ${termName(r.parentId)}` : ''}${r.systemOfRecord ? ` · ${r.systemOfRecord}` : ''}`),
        ]} />
      </section>
    )
  }
  if (which === 'changes') {
    return (
      <section style={{ marginBottom: '1rem' }}>
        <h2>Change programs</h2>
        <p className="muted">Phase is PLAN, DESIGN, IMPLEMENT, or SUSTAIN. Org changes stay as they are. This does not edit a process.</p>
        <AddForm
          fields={[{ name: 'name', label: 'Program' }, { name: 'phase', label: 'Phase' }, { name: 'currentNote', label: 'Current' }, { name: 'futureNote', label: 'Future' }]}
          onSubmit={post('/api/capability/change-programs')}
        />
        <Rows rows={list('/api/capability/change-programs').map((r) => `${r.name} · ${r.phase}`)} />
      </section>
    )
  }
  if (which === 'quality') {
    return (
      <section style={{ marginBottom: '1rem' }}>
        <h2>Enterprise quality system</h2>
        <p className="muted">Name the system and a control method. Quality items stay as they are. A control does not inspect a lot.</p>
        <AddForm
          fields={[{ name: 'name', label: 'System' }, { name: 'requirementNote', label: 'Requirement' }]}
          existing={list('/api/capability/quality-systems')}
          onSubmit={post('/api/capability/quality-systems')}
        />
        <AddForm
          fields={[{ name: 'systemId', label: 'System', options: list('/api/capability/quality-systems').map((s) => ({ value: s.id, label: s.name })) }, { name: 'method', label: 'Method' }, { name: 'sampleNote', label: 'Sample note' }]}
          onSubmit={post('/api/capability/quality-controls')}
        />
        <h2>Environment, health, and safety</h2>
        <p className="muted">A standard, a program, and a capability. DRAFT or ACTIVE. This is not a regulatory filing and not a training course.</p>
        <AddForm
          fields={[{ name: 'name', label: 'Standard' }, { name: 'citation', label: 'Citation' }]}
          onSubmit={post('/api/capability/ehs-standards')}
        />
        <AddForm
          fields={[{ name: 'name', label: 'Program' }, { name: 'standardId', label: 'Standard', options: list('/api/capability/ehs-standards').map((s) => ({ value: s.id, label: s.name })) }, { name: 'programStatus', label: 'DRAFT or ACTIVE' }, { name: 'aimNote', label: 'Aim' }]}
          existing={list('/api/capability/ehs-programs')}
          onSubmit={post('/api/capability/ehs-programs')}
        />
        <AddForm
          fields={[{ name: 'name', label: 'Capability' }, { name: 'programId', label: 'Program', options: list('/api/capability/ehs-programs').map((p) => ({ value: p.id, label: p.name })) }, { name: 'note', label: 'Note' }]}
          existing={list('/api/capability/ehs-capabilities')}
          onSubmit={post('/api/capability/ehs-capabilities')}
        />
        <Rows rows={[
          ...list('/api/capability/quality-systems').map((r) => r.name),
          ...list('/api/capability/quality-controls').map((r) => `${systemName(r.systemId)} · ${r.method}`),
          ...list('/api/capability/ehs-standards').map((r) => `${r.name}${r.citation ? ` · ${r.citation}` : ''}`),
          ...list('/api/capability/ehs-programs').map((r) => `${r.name} · ${r.programStatus}`),
          ...list('/api/capability/ehs-capabilities').map((r) => `${r.name} · ${programName(r.programId)}`),
        ]} />
      </section>
    )
  }
  return null
}
