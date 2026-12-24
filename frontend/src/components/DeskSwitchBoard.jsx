// SPDX-License-Identifier: Apache-2.0
import { useCallback, useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { agentsApi } from '../api/client'

const CATALOG = [
  { desk: 'sales', family: 'sales.customer.kind', code: '', labelKey: 'agents.switches.sales' },
  { desk: 'finance', family: '', code: '', labelKey: 'agents.switches.finance' },
  { desk: 'delivery', family: '', code: '', labelKey: 'agents.switches.delivery' },
  { desk: 'buyers', family: '', code: '', labelKey: 'agents.switches.buyers' },
  { desk: 'production', family: '', code: '', labelKey: 'agents.switches.production' },
  { desk: 'aftersales', family: '', code: '', labelKey: 'agents.switches.aftersales' },
  { desk: 'quality', family: '', code: '', labelKey: 'agents.switches.quality' },
  { desk: 'strategy', family: '', code: '', labelKey: 'agents.switches.strategy' },
  { desk: 'stakeholders', family: '', code: '', labelKey: 'agents.switches.stakeholders' },
  { desk: 'analytics', family: '', code: '', labelKey: 'agents.switches.analytics' },
]

function keyOf(row) {
  return `${row.desk}|${row.family || ''}|${row.code || ''}`
}

/** Company switches for agent drafts. Off until a person turns one on. */
export default function DeskSwitchBoard() {
  const { t } = useTranslation('desks')
  const [rows, setRows] = useState([])
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(null)

  const load = useCallback(() => {
    agentsApi.agents
      .switches()
      .then((res) => setRows(Array.isArray(res?.items) ? res.items : []))
      .catch((e) => setError(e.message || String(e)))
  }, [])

  useEffect(() => {
    load()
  }, [load])

  const enabled = (item) => rows.some((row) => keyOf(row) === keyOf(item) && row.enabled)

  const toggle = (item) => {
    const next = !enabled(item)
    setBusy(keyOf(item))
    agentsApi.agents
      .setSwitch({ ...item, enabled: next })
      .then(() => load())
      .catch((e) => setError(e.message || String(e)))
      .finally(() => setBusy(null))
  }

  return (
    <section className="card" style={{ marginBottom: '1rem' }}>
      <h2>{t('agents.switches.title')}</h2>
      <p className="muted">{t('agents.switches.hint')}</p>
      {error && <p className="error">{error}</p>}
      <ul className="plain-list">
        {CATALOG.map((item) => (
          <li key={keyOf(item)} style={{ display: 'flex', justifyContent: 'space-between', gap: '1rem', padding: '0.35rem 0' }}>
            <span>{t(item.labelKey)}</span>
            <button
              type="button"
              className={`btn btn-toggle${enabled(item) ? ' is-on' : ''}`}
              aria-pressed={enabled(item)}
              disabled={busy === keyOf(item)}
              onClick={() => toggle(item)}
            >
              {enabled(item) ? t('agents.switches.on') : t('agents.switches.off')}
            </button>
          </li>
        ))}
      </ul>
    </section>
  )
}
