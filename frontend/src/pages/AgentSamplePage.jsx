// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { agentsApi, meApi } from '../api/client'
import { isGoldMetal } from '../utils/silverSurfaces'

/** One named sample specialist. Proposal text is local — no model, no catalogue. */
const SAMPLE_SPECIALIST = 'Quote clerk'

function buildProposal(note) {
  return `${SAMPLE_SPECIALIST} proposes to look at this:\n\n${note}`
}

function shownTime(value) {
  if (value == null || value === '') return '—'
  return String(value)
}

/**
 * Gold sample: discovery → local proposal → existing HITL approval → that record is the audit.
 */
export default function AgentSamplePage() {
  const { t } = useTranslation('common')
  const [gold, setGold] = useState(null)
  const [discovery, setDiscovery] = useState('')
  const [proposal, setProposal] = useState('')
  const [record, setRecord] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let cancelled = false
    meApi
      .get()
      .then((me) => {
        if (!cancelled) setGold(isGoldMetal(me?.templateTier))
      })
      .catch(() => {
        if (!cancelled) setGold(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  if (gold !== true) {
    return (
      <div className="page">
        <p className="muted">
          {gold === null
            ? t('pages.agentSample.loading', { defaultValue: 'Loading…' })
            : t('pages.agentSample.goldOnly', {
                defaultValue: 'This sample is for Gold companies only.',
              })}
        </p>
      </div>
    )
  }

  const note = discovery.trim()

  function discoveryRequired() {
    setError(
      t('pages.agentSample.discoveryRequired', {
        defaultValue: 'Write what you want looked at. An empty note cannot be submitted.',
      }),
    )
  }

  function prepare() {
    if (!note) {
      discoveryRequired()
      return
    }
    setError(null)
    setProposal(buildProposal(note))
  }

  async function submitProposal() {
    if (!note) {
      discoveryRequired()
      return
    }
    const text = buildProposal(note)
    if (proposal !== text) {
      setError(
        t('pages.agentSample.prepareFirst', {
          defaultValue: 'Prepare the proposal from this note before you submit.',
        }),
      )
      return
    }
    setBusy(true)
    setError(null)
    try {
      const created = await agentsApi.approvals.submit({
        name: SAMPLE_SPECIALIST,
        description: note,
        proposalJson: text,
        proposalRef: 'sample',
        riskLevel: 'LOW',
      })
      if (!created?.id) {
        setError(
          t('pages.agentSample.missingId', {
            defaultValue: 'The approval API did not return an id.',
          }),
        )
        return
      }
      setRecord(created)
    } catch (e) {
      setError(e?.message || String(e))
    } finally {
      setBusy(false)
    }
  }

  async function approveProposal() {
    if (!record?.id || record.decision !== 'PENDING') return
    setBusy(true)
    setError(null)
    try {
      const decided = await agentsApi.approvals.approve(record.id)
      if (decided) setRecord(decided)
    } catch (e) {
      setError(e?.message || String(e))
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page">
      <header className="page-header">
        <h1 className="page-title">
          {t('pages.agentSample.title', { defaultValue: 'Sample' })}
        </h1>
        <p className="page-sub">
          {t('pages.agentSample.lead', {
            defaultValue:
              'Discovery, then a proposal, then a person approves. The approval record is the audit.',
          })}
        </p>
      </header>

      {error ? <div className="banner-error">{error}</div> : null}

      <section className="card">
        <h2 className="section-label" style={{ marginTop: 0 }}>
          {t('pages.agentSample.discoveryTitle', { defaultValue: '1. Discovery' })}
        </h2>
        <form
          className="form-grid"
          onSubmit={(e) => {
            e.preventDefault()
            prepare()
          }}
        >
          <label>
            {t('pages.agentSample.discoveryLabel', {
              defaultValue: 'What should be looked at',
            })}
            <input
              type="text"
              value={discovery}
              maxLength={2000}
              onChange={(e) => setDiscovery(e.target.value)}
            />
          </label>
        </form>
      </section>

      <section className="card" style={{ marginTop: 16 }}>
        <h2 className="section-label" style={{ marginTop: 0 }}>
          {t('pages.agentSample.proposalTitle', { defaultValue: '2. Proposal' })}
        </h2>
        <button type="button" className="btn btn-primary" onClick={prepare} disabled={busy}>
          {t('pages.agentSample.prepare', { defaultValue: 'Prepare proposal' })}
        </button>
        {proposal ? (
          <p style={{ whiteSpace: 'pre-wrap' }}>{proposal}</p>
        ) : null}
      </section>

      <section className="card" style={{ marginTop: 16 }}>
        <h2 className="section-label" style={{ marginTop: 0 }}>
          {t('pages.agentSample.approvalTitle', { defaultValue: '3. Approval' })}
        </h2>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <button
            type="button"
            className="btn btn-primary"
            onClick={submitProposal}
            disabled={busy}
          >
            {t('pages.agentSample.submit', { defaultValue: 'Submit for approval' })}
          </button>
          <button
            type="button"
            className="btn btn-primary"
            onClick={approveProposal}
            disabled={busy || !record?.id || record.decision !== 'PENDING'}
          >
            {t('pages.agentSample.approve', { defaultValue: 'Approve' })}
          </button>
        </div>
        {record?.decision ? (
          <p>
            {t('pages.agentSample.decision', { defaultValue: 'Decision' })}: {record.decision}
          </p>
        ) : null}
      </section>

      <section className="card" style={{ marginTop: 16 }}>
        <h2 className="section-label" style={{ marginTop: 0 }}>
          {t('pages.agentSample.auditTitle', { defaultValue: '4. Audit' })}
        </h2>
        {record?.id ? (
          <>
            <p>
              {t('pages.agentSample.auditId', { defaultValue: 'Approval id' })}: {record.id}
            </p>
            <p>
              {t('pages.agentSample.decision', { defaultValue: 'Decision' })}: {record.decision}
            </p>
            <p>
              {t('pages.agentSample.auditTime', { defaultValue: 'Time' })}: {shownTime(record.decidedAt)}
            </p>
          </>
        ) : (
          <p className="muted">
            {t('pages.agentSample.auditEmpty', {
              defaultValue: 'The approval record is the audit. It appears after you submit.',
            })}
          </p>
        )}
      </section>
    </div>
  )
}
