// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Plus } from 'lucide-react'
import { meApi } from '../api/client'
import { isGoldMetal } from '../utils/silverSurfaces'
import { useGoldDomainRegister } from '../components/GoldDeskDomainRegister'
import useRecordView from '../hooks/useRecordView'

function GoldListBlock({ title, open, onToggle, reg, newLabel, cancelLabel }) {
  return (
    <section style={{ marginBottom: '1.25rem' }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
        <h2 className="section-label" style={{ margin: 0 }}>{title}</h2>
        <button type="button" className="btn" onClick={onToggle}>
          <Plus size={14} /> {open ? cancelLabel : newLabel}
        </button>
      </div>
      {open ? <div style={{ marginTop: '0.75rem' }}>{reg.createPanel}</div> : null}
      {reg.list}
    </section>
  )
}

function joined(row, fields) {
  const parts = fields.map((key) => row?.[key]).filter((value) => value != null && String(value).trim() !== '')
  return parts.length ? parts.join(' · ') : '—'
}

export function StrategyGoldPanels() {
  const { t } = useTranslation(['desks', 'common'])
  const navigate = useNavigate()
  const { viewModal, openView } = useRecordView({
    onEdit: (pkg, resource, row) => {
      if (row?.id != null) navigate(`/domains/${pkg}/${resource}/${row.id}`)
    },
  })
  const [gold, setGold] = useState(false)
  const [factorOpen, setFactorOpen] = useState(false)
  const [assessmentOpen, setAssessmentOpen] = useState(false)
  const [restructureOpen, setRestructureOpen] = useState(false)
  const [initiativeOpen, setInitiativeOpen] = useState(false)
  const [unitOpen, setUnitOpen] = useState(false)
  const [experienceOpen, setExperienceOpen] = useState(false)
  const [messageOpen, setMessageOpen] = useState(false)
  const [modelOpen, setModelOpen] = useState(false)
  useEffect(() => {
    let cancelled = false
    meApi.get().then((me) => {
      if (!cancelled) setGold(isGoldMetal(me?.templateTier))
    }).catch(() => {
      if (!cancelled) setGold(false)
    })
    return () => { cancelled = true }
  }, [])
  const opts = { openView, pageSize: 100, defaults: { status: 'ACTIVE' } }
  const factorsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'strategy',
    resource: 'StrategicFactor',
    enabled: gold,
    empty: t('strategy.emptyFactors', { defaultValue: 'No external factors yet.' }),
    secondaryOf: (row) => joined(row, ['factorType', 'score']),
    secondaryLabel: t('strategy.factorType', { defaultValue: 'Type' }),
    onCreated: () => setFactorOpen(false),
  })
  const assessmentsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'strategy',
    resource: 'InternalAssessment',
    enabled: gold,
    empty: t('strategy.emptyAssessments', { defaultValue: 'No internal assessments yet.' }),
    secondaryOf: (row) => row.assessmentKind || '—',
    secondaryLabel: t('strategy.assessmentKind', { defaultValue: 'Kind' }),
    onCreated: () => setAssessmentOpen(false),
  })
  const restructuresReg = useGoldDomainRegister({
    ...opts,
    pkg: 'strategy',
    resource: 'RestructureProject',
    enabled: gold,
    empty: t('strategy.emptyRestructures', { defaultValue: 'No restructuring notes yet.' }),
    secondaryOf: (row) => row.dealKind || '—',
    secondaryLabel: t('strategy.dealKind', { defaultValue: 'Kind' }),
    onCreated: () => setRestructureOpen(false),
  })
  const initiativesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'strategy',
    resource: 'StrategicInitiative',
    enabled: gold,
    empty: t('strategy.emptyInitiatives', { defaultValue: 'No initiatives yet.' }),
    secondaryOf: (row) => row.phase || '—',
    secondaryLabel: t('strategy.phase', { defaultValue: 'Phase' }),
    onCreated: () => setInitiativeOpen(false),
  })
  const unitsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'strategy',
    resource: 'UnitStrategy',
    enabled: gold,
    empty: t('strategy.emptyUnits', { defaultValue: 'No unit strategies yet.' }),
    sortField: 'unitName',
    nameField: 'unitName',
    primaryOf: (row) => row.unitName || '—',
    primaryLabel: t('strategy.unitName', { defaultValue: 'Unit' }),
    secondaryOf: (row) => row.strategyNote || '—',
    secondaryLabel: t('strategy.strategyNote', { defaultValue: 'Strategy' }),
    onCreated: () => setUnitOpen(false),
  })
  const experiencesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'strategy',
    resource: 'ExperienceStrategy',
    enabled: gold,
    empty: t('strategy.emptyExperiences', { defaultValue: 'No experience strategies yet.' }),
    secondaryOf: (row) => row.promiseNote || '—',
    secondaryLabel: t('strategy.promiseNote', { defaultValue: 'Promise' }),
    onCreated: () => setExperienceOpen(false),
  })
  const messagesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'strategy',
    resource: 'StrategyMessage',
    enabled: gold,
    empty: t('strategy.emptyMessages', { defaultValue: 'No messages yet.' }),
    sortField: 'id',
    nameField: 'messageNote',
    primaryOf: (row) => row.audience || '—',
    primaryLabel: t('strategy.audience', { defaultValue: 'Audience' }),
    secondaryOf: (row) => row.messageNote || '—',
    secondaryLabel: t('strategy.messageNote', { defaultValue: 'Message' }),
    onCreated: () => setMessageOpen(false),
  })
  const modelsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'strategy',
    resource: 'BusinessModel',
    enabled: gold,
    empty: t('strategy.emptyModels', { defaultValue: 'No business models yet.' }),
    secondaryOf: (row) => row.modelStatus || '—',
    secondaryLabel: t('strategy.modelStatus', { defaultValue: 'Status' }),
    onCreated: () => setModelOpen(false),
  })
  if (!gold) return null
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('strategy.factors', { defaultValue: 'External factors' })} open={factorOpen} onToggle={() => setFactorOpen((v) => !v)} reg={factorsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('strategy.assessments', { defaultValue: 'Internal assessments' })} open={assessmentOpen} onToggle={() => setAssessmentOpen((v) => !v)} reg={assessmentsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('strategy.restructures', { defaultValue: 'Restructuring' })} open={restructureOpen} onToggle={() => setRestructureOpen((v) => !v)} reg={restructuresReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('strategy.initiatives', { defaultValue: 'Initiatives' })} open={initiativeOpen} onToggle={() => setInitiativeOpen((v) => !v)} reg={initiativesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('strategy.units', { defaultValue: 'Unit strategies' })} open={unitOpen} onToggle={() => setUnitOpen((v) => !v)} reg={unitsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('strategy.experiences', { defaultValue: 'Experience strategies' })} open={experienceOpen} onToggle={() => setExperienceOpen((v) => !v)} reg={experiencesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('strategy.messages', { defaultValue: 'Messages' })} open={messageOpen} onToggle={() => setMessageOpen((v) => !v)} reg={messagesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('strategy.models', { defaultValue: 'Business models' })} open={modelOpen} onToggle={() => setModelOpen((v) => !v)} reg={modelsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}
