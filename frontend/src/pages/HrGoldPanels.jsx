// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { loadJson } from '../api/client'
import AddForm from '../components/GoldAddForm'

export function HrGoldPanels() {
  const [gold, setGold] = useState(false)
  const [courses, setCourses] = useState([])
  const [records, setRecords] = useState([])
  const [benefits, setBenefits] = useState([])
  const [measures, setMeasures] = useState([])
  useEffect(() => {
    fetch('/api/health', { credentials: 'include' })
      .then((r) => r.json())
      .then((d) => setGold(d.tier === 'GOLD'))
      .catch(() => setGold(false))
  }, [])
  const load = () => {
    loadJson('/api/hr/courses').then(setCourses).catch(() => {})
    loadJson('/api/hr/training-records').then(setRecords).catch(() => {})
    loadJson('/api/hr/benefits').then(setBenefits).catch(() => {})
    loadJson('/api/hr/workforce-measures').then(setMeasures).catch(() => {})
  }
  useEffect(() => { if (gold) load() }, [gold])
  if (!gold) return null
  const courseName = (id) => courses.find((c) => String(c.id) === String(id))?.name || id
  return (
    <section style={{ marginBottom: '1rem' }}>
      <h2>Training</h2>
      <p className="muted">Name a course, then record who completed it. This is not a learning system.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Course name' }]}
        existing={courses}
        onSubmit={async (values) => { await loadJson('/api/hr/courses', { method: 'POST', body: values }); load() }}
      />
      <AddForm
        fields={[{ name: 'courseId', label: 'Course', options: courses.map((c) => ({ value: c.id, label: c.name })) }, { name: 'personName', label: 'Person' }, { name: 'completed', label: 'YES or NO' }]}
        onSubmit={async (values) => { await loadJson('/api/hr/training-records', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {courses.map((c) => <li key={c.id}>{c.name}</li>)}
        {records.map((r) => <li key={`r${r.id}`}>{r.personName} · {courseName(r.courseId)} · {r.completed === 'YES' ? 'complete' : 'not complete'}</li>)}
      </ul>
      <h2>Benefits</h2>
      <p className="muted">FIAT or BITCOIN names the offer. Bitcoin does not send coins and does not post payroll.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Name' }, { name: 'payForm', label: 'FIAT or BITCOIN' }, { name: 'note', label: 'Note' }]}
        existing={benefits}
        onSubmit={async (values) => { await loadJson('/api/hr/benefits', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {benefits.map((r) => <li key={r.id}>{r.name} · {r.payForm}</li>)}
      </ul>
      <h2>Workforce analytics</h2>
      <p className="muted">One measure, a period, and a value you enter. Not a dashboard.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Measure' }, { name: 'period', label: 'Period' }, { name: 'measureValue', label: 'Value' }]}
        existing={measures}
        onSubmit={async (values) => { await loadJson('/api/hr/workforce-measures', { method: 'POST', body: values }); load() }}
      />
      <ul className="inv-list">
        {measures.map((r) => <li key={r.id}>{r.name}{r.period ? ` · ${r.period}` : ''}{r.measureValue ? ` · ${r.measureValue}` : ''}</li>)}
      </ul>
    </section>
  )
}
