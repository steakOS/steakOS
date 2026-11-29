// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { loadJson } from '../api/client'
import AddForm from '../components/GoldAddForm'

export function DigitalGoldPanels({ which }) {
  const [gold, setGold] = useState(false)
  const [principles, setPrinciples] = useState([])
  const [decisions, setDecisions] = useState([])
  const [boards, setBoards] = useState([])
  const [boardDecisions, setBoardDecisions] = useState([])
  useEffect(() => {
    fetch('/api/health', { credentials: 'include' })
      .then((r) => r.json())
      .then((d) => setGold(d.tier === 'GOLD'))
      .catch(() => setGold(false))
  }, [])
  const load = () => {
    if (which === 'systems') {
      loadJson('/api/digital/architecture-principles').then(setPrinciples).catch(() => {})
      loadJson('/api/digital/architecture-decisions').then(setDecisions).catch(() => {})
    } else {
      loadJson('/api/digital/change-boards').then(setBoards).catch(() => {})
      loadJson('/api/digital/change-board-decisions').then(setBoardDecisions).catch(() => {})
    }
  }
  useEffect(() => { if (gold) load() }, [gold, which])
  if (!gold) return null
  const post = (path) => async (values) => { await loadJson(path, { method: 'POST', body: values }); load() }
  const principleName = (id) => principles.find((p) => String(p.id) === String(id))?.name || id
  const boardName = (id) => boards.find((b) => String(b.id) === String(id))?.name || id

  if (which === 'systems') {
    return (
      <section style={{ marginBottom: '1rem' }}>
        <h2>Enterprise architecture</h2>
        <p className="muted">Write a principle, then a decision with a roadmap note. PROPOSED or ACCEPTED. This does not draw the estate and it does not scan the network.</p>
        <AddForm
          fields={[{ name: 'name', label: 'Principle' }, { name: 'statement', label: 'Statement' }]}
          existing={principles}
          onSubmit={post('/api/digital/architecture-principles')}
        />
        <AddForm
          fields={[{ name: 'name', label: 'Decision' }, { name: 'principleId', label: 'Principle', options: principles.map((p) => ({ value: p.id, label: p.name })) }, { name: 'choice', label: 'Choice' }, { name: 'roadmapNote', label: 'Roadmap' }, { name: 'decisionStatus', label: 'PROPOSED or ACCEPTED' }]}
          existing={decisions}
          onSubmit={post('/api/digital/architecture-decisions')}
        />
        <ul className="inv-list">
          {principles.map((r) => <li key={`p${r.id}`}>{r.name}</li>)}
          {decisions.map((r) => <li key={`d${r.id}`}>{r.name} · {r.decisionStatus}{r.principleId ? ` · ${principleName(r.principleId)}` : ''}</li>)}
        </ul>
      </section>
    )
  }
  return (
    <section style={{ marginBottom: '1rem' }}>
      <h2>Change boards</h2>
      <p className="muted">Name the board, then record APPROVE, DEFER, or REJECT. The IT change status stays as it is.</p>
      <AddForm
        fields={[{ name: 'name', label: 'Board' }, { name: 'meetNote', label: 'When it meets' }]}
        existing={boards}
        onSubmit={post('/api/digital/change-boards')}
      />
      <AddForm
        fields={[{ name: 'boardId', label: 'Board', options: boards.map((b) => ({ value: b.id, label: b.name })) }, { name: 'outcome', label: 'APPROVE, DEFER, or REJECT' }, { name: 'note', label: 'Note' }]}
        onSubmit={post('/api/digital/change-board-decisions')}
      />
      <ul className="inv-list">
        {boards.map((r) => <li key={`b${r.id}`}>{r.name}</li>)}
        {boardDecisions.map((r) => <li key={`bd${r.id}`}>{boardName(r.boardId)} · {r.outcome}{r.changeId ? ` · change ${r.changeId}` : ''}</li>)}
      </ul>
    </section>
  )
}
