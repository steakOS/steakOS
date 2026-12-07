// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Plus } from 'lucide-react'
import { domainsApi, meApi } from '../api/client'
import { isGoldMetal } from '../utils/silverSurfaces'
import { useGoldDomainRegister } from '../components/GoldDeskDomainRegister'
import useRecordView from '../hooks/useRecordView'

function GoldListBlock({ title, open, onToggle, reg, newLabel, cancelLabel }) {
  return (
    <section style={{ marginBottom: '1.25rem' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
        <h2 className="section-label" style={{ margin: 0 }}>{title}</h2>
        {onToggle ? (
          <button type="button" className="btn" onClick={onToggle}>
            <Plus size={14} /> {open ? cancelLabel : newLabel}
          </button>
        ) : null}
      </div>
      {open && reg ? <div style={{ marginTop: '0.75rem' }}>{reg.createPanel}</div> : null}
      {reg ? reg.list : null}
    </section>
  )
}

function useGoldFlag() {
  const [gold, setGold] = useState(false)
  useEffect(() => {
    let cancelled = false
    meApi.get().then((me) => {
      if (!cancelled) setGold(isGoldMetal(me?.templateTier))
    }).catch(() => {
      if (!cancelled) setGold(false)
    })
    return () => { cancelled = true }
  }, [])
  return gold
}

function useDeskView() {
  const navigate = useNavigate()
  return useRecordView({
    onEdit: (pkg, resource, row) => {
      if (row?.id != null) navigate(`/domains/${pkg}/${resource}/${row.id}`)
    },
  })
}

function KpiOpenList({ openView }) {
  const { t } = useTranslation(['desks', 'common'])
  const [rows, setRows] = useState([])
  const [loading, setLoading] = useState(true)
  useEffect(() => {
    let cancelled = false
    domainsApi.list('capability', 'KpiDefinition', { max: 100, sort: 'name', order: 'asc' })
      .then((res) => {
        if (cancelled) return
        const items = Array.isArray(res?.items) ? res.items : (Array.isArray(res) ? res : [])
        setRows(items)
      })
      .catch(() => {
        if (!cancelled) setRows([])
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => { cancelled = true }
  }, [])
  return (
    <section style={{ marginBottom: '1.25rem' }}>
      <h2 className="section-label" style={{ margin: 0 }}>
        {t('capability.kpisOpen', { defaultValue: 'KPIs' })}
      </h2>
      <p className="muted">
        {t('capability.kpisOpenHint', { defaultValue: 'Open a KPI. Add and edit KPIs and readings on Standards.' })}
      </p>
      {loading ? <p className="muted">{t('actions.loading', { ns: 'common', defaultValue: 'Loading…' })}</p> : null}
      {!loading && rows.length === 0 ? (
        <p className="muted">{t('capability.emptyKpis', { defaultValue: 'No KPIs yet.' })}</p>
      ) : (
        <ul className="inv-list">
          {rows.map((row) => (
            <li key={row.id}>
              <button type="button" className="btn btn-ghost" onClick={() => openView('capability', 'KpiDefinition', row)}>
                {row.name || '—'}
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}

function ProcessGold() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useDeskView()
  const [measureOpen, setMeasureOpen] = useState(false)
  const [improvementOpen, setImprovementOpen] = useState(false)
  const opts = { openView, pageSize: 100, defaults: { status: 'ACTIVE' } }
  const measuresReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'ProcessMeasure',
    enabled: true,
    empty: t('capability.emptyMeasures', { defaultValue: 'No process measures yet.' }),
    sortField: 'processName',
    nameField: 'measureName',
    primaryOf: (row) => row.processName || '—',
    primaryLabel: t('capability.processName', { defaultValue: 'Process' }),
    secondaryOf: (row) => [row.measureName, row.measureValue].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('capability.measureName', { defaultValue: 'Measure' }),
    onCreated: () => setMeasureOpen(false),
  })
  const improvementsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'ProcessImprovement',
    enabled: true,
    empty: t('capability.emptyImprovements', { defaultValue: 'No process improvements yet.' }),
    secondaryOf: (row) => row.processName || '—',
    secondaryLabel: t('capability.processName', { defaultValue: 'Process' }),
    onCreated: () => setImprovementOpen(false),
  })
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('capability.measures', { defaultValue: 'Process measures' })} open={measureOpen} onToggle={() => setMeasureOpen((v) => !v)} reg={measuresReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('capability.improvements', { defaultValue: 'Process improvements' })} open={improvementOpen} onToggle={() => setImprovementOpen((v) => !v)} reg={improvementsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}

function StandardsGold() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useDeskView()
  const [kpiOpen, setKpiOpen] = useState(false)
  const [readingOpen, setReadingOpen] = useState(false)
  const opts = { openView, pageSize: 100, defaults: { status: 'ACTIVE' } }
  const kpisReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'KpiDefinition',
    enabled: true,
    empty: t('capability.emptyKpis', { defaultValue: 'No KPIs yet.' }),
    secondaryOf: (row) => [row.target, row.unit].filter(Boolean).join(' ') || '—',
    secondaryLabel: t('capability.target', { defaultValue: 'Target' }),
    onCreated: () => setKpiOpen(false),
  })
  const readingsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'KpiReading',
    enabled: true,
    empty: t('capability.emptyReadings', { defaultValue: 'No KPI readings yet.' }),
    sortField: 'id',
    nameField: 'period',
    primaryOf: (row) => row.period || '—',
    primaryLabel: t('capability.period', { defaultValue: 'Period' }),
    secondaryOf: (row) => row.readingValue || '—',
    secondaryLabel: t('capability.readingValue', { defaultValue: 'Value' }),
    onCreated: () => setReadingOpen(false),
  })
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('capability.kpis', { defaultValue: 'KPIs' })} open={kpiOpen} onToggle={() => setKpiOpen((v) => !v)} reg={kpisReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('capability.readings', { defaultValue: 'KPI readings' })} open={readingOpen} onToggle={() => setReadingOpen((v) => !v)} reg={readingsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}

function KnowledgeGold() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useDeskView()
  const [capOpen, setCapOpen] = useState(false)
  const [termOpen, setTermOpen] = useState(false)
  const opts = { openView, pageSize: 100, defaults: { status: 'ACTIVE' } }
  const capsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'KnowledgeCapability',
    enabled: true,
    empty: t('capability.emptyKnowledge', { defaultValue: 'No knowledge capabilities yet.' }),
    secondaryOf: (row) => row.strategyNote || '—',
    secondaryLabel: t('capability.strategyNote', { defaultValue: 'Strategy' }),
    onCreated: () => setCapOpen(false),
  })
  const termsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'TaxonomyTerm',
    enabled: true,
    empty: t('capability.emptyTerms', { defaultValue: 'No taxonomy terms yet.' }),
    secondaryOf: (row) => row.systemOfRecord || '—',
    secondaryLabel: t('capability.systemOfRecord', { defaultValue: 'System of record' }),
    onCreated: () => setTermOpen(false),
  })
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('capability.knowledgeCaps', { defaultValue: 'Knowledge capabilities' })} open={capOpen} onToggle={() => setCapOpen((v) => !v)} reg={capsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('capability.terms', { defaultValue: 'Taxonomy' })} open={termOpen} onToggle={() => setTermOpen((v) => !v)} reg={termsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}

function ChangesGold() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useDeskView()
  const [open, setOpen] = useState(false)
  const reg = useGoldDomainRegister({
    openView,
    pageSize: 100,
    defaults: { status: 'ACTIVE' },
    pkg: 'capability',
    resource: 'ChangeProgram',
    enabled: true,
    empty: t('capability.emptyChangePrograms', { defaultValue: 'No change programs yet.' }),
    secondaryOf: (row) => row.phase || '—',
    secondaryLabel: t('capability.phase', { defaultValue: 'Phase' }),
    onCreated: () => setOpen(false),
  })
  return (
    <>
      {viewModal}
      <GoldListBlock
        title={t('capability.changePrograms', { defaultValue: 'Change programs' })}
        open={open}
        onToggle={() => setOpen((v) => !v)}
        reg={reg}
        newLabel={t('actions.new', { ns: 'common', defaultValue: 'New' })}
        cancelLabel={t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })}
      />
    </>
  )
}

function QualityGold() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useDeskView()
  const [systemOpen, setSystemOpen] = useState(false)
  const [controlOpen, setControlOpen] = useState(false)
  const [standardOpen, setStandardOpen] = useState(false)
  const [programOpen, setProgramOpen] = useState(false)
  const [capOpen, setCapOpen] = useState(false)
  const opts = { openView, pageSize: 100, defaults: { status: 'ACTIVE' } }
  const systemsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'QualitySystem',
    enabled: true,
    empty: t('capability.emptySystems', { defaultValue: 'No quality systems yet.' }),
    secondaryOf: (row) => row.requirementNote || '—',
    secondaryLabel: t('capability.requirementNote', { defaultValue: 'Requirement' }),
    onCreated: () => setSystemOpen(false),
  })
  const controlsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'QualityControl',
    enabled: true,
    empty: t('capability.emptyControls', { defaultValue: 'No quality controls yet.' }),
    sortField: 'id',
    nameField: 'method',
    primaryOf: (row) => row.method || '—',
    primaryLabel: t('capability.method', { defaultValue: 'Method' }),
    secondaryOf: (row) => row.sampleNote || '—',
    secondaryLabel: t('capability.sampleNote', { defaultValue: 'Sample note' }),
    onCreated: () => setControlOpen(false),
  })
  const standardsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'EhsStandard',
    enabled: true,
    empty: t('capability.emptyEhsStandards', { defaultValue: 'No EHS standards yet.' }),
    secondaryOf: (row) => row.citation || '—',
    secondaryLabel: t('capability.citation', { defaultValue: 'Citation' }),
    onCreated: () => setStandardOpen(false),
  })
  const programsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'EhsProgram',
    enabled: true,
    empty: t('capability.emptyEhsPrograms', { defaultValue: 'No EHS programs yet.' }),
    secondaryOf: (row) => row.programStatus || '—',
    secondaryLabel: t('capability.programStatus', { defaultValue: 'Status' }),
    onCreated: () => setProgramOpen(false),
  })
  const capsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'capability',
    resource: 'EhsCapability',
    enabled: true,
    empty: t('capability.emptyEhsCaps', { defaultValue: 'No EHS capabilities yet.' }),
    secondaryOf: (row) => row.note || '—',
    secondaryLabel: t('capability.note', { defaultValue: 'Note' }),
    onCreated: () => setCapOpen(false),
  })
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('capability.qualitySystems', { defaultValue: 'Quality systems' })} open={systemOpen} onToggle={() => setSystemOpen((v) => !v)} reg={systemsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('capability.qualityControls', { defaultValue: 'Quality controls' })} open={controlOpen} onToggle={() => setControlOpen((v) => !v)} reg={controlsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('capability.ehsStandards', { defaultValue: 'EHS standards' })} open={standardOpen} onToggle={() => setStandardOpen((v) => !v)} reg={standardsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('capability.ehsPrograms', { defaultValue: 'EHS programs' })} open={programOpen} onToggle={() => setProgramOpen((v) => !v)} reg={programsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('capability.ehsCaps', { defaultValue: 'EHS capabilities' })} open={capOpen} onToggle={() => setCapOpen((v) => !v)} reg={capsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}

function AnalyticsGold() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useDeskView()
  const { viewModal: kpiModal, openView: openKpi } = useRecordView({
    modalEdit: true,
    canModalEdit: () => false,
  })
  const [open, setOpen] = useState(false)
  const reg = useGoldDomainRegister({
    openView,
    pageSize: 100,
    defaults: { status: 'ACTIVE' },
    pkg: 'capability',
    resource: 'AnalyticsProject',
    enabled: true,
    empty: t('capability.emptyAnalytics', { defaultValue: 'No analytics projects yet.' }),
    secondaryOf: (row) => row.projectStatus || '—',
    secondaryLabel: t('capability.projectStatus', { defaultValue: 'Status' }),
    onCreated: () => setOpen(false),
  })
  return (
    <>
      {viewModal}
      {kpiModal}
      <KpiOpenList openView={openKpi} />
      <GoldListBlock
        title={t('capability.analyticsProjects', { defaultValue: 'Analytics projects' })}
        open={open}
        onToggle={() => setOpen((v) => !v)}
        reg={reg}
        newLabel={t('actions.new', { ns: 'common', defaultValue: 'New' })}
        cancelLabel={t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })}
      />
    </>
  )
}

export function CapabilityGoldPanels({ which }) {
  const gold = useGoldFlag()
  if (!gold) return null
  if (which === 'processes') return <ProcessGold />
  if (which === 'standards') return <StandardsGold />
  if (which === 'knowledge') return <KnowledgeGold />
  if (which === 'changes') return <ChangesGold />
  if (which === 'quality') return <QualityGold />
  if (which === 'analytics') return <AnalyticsGold />
  return null
}
