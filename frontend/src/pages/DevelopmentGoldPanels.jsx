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

export function DevelopmentGoldPanels() {
  const { t } = useTranslation(['desks', 'common'])
  const navigate = useNavigate()
  const { viewModal, openView } = useRecordView({
    onEdit: (pkg, resource, row) => {
      if (row?.id != null) navigate(`/domains/${pkg}/${resource}/${row.id}`)
    },
  })
  const [gold, setGold] = useState(false)
  const [gateOpen, setGateOpen] = useState(false)
  const [recordOpen, setRecordOpen] = useState(false)
  const [marketOpen, setMarketOpen] = useState(false)
  const [warrantyOpen, setWarrantyOpen] = useState(false)
  const [recallOpen, setRecallOpen] = useState(false)
  const [authorityOpen, setAuthorityOpen] = useState(false)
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
  const gatesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'development',
    resource: 'StageGate',
    enabled: gold,
    empty: t('development.emptyGates', { defaultValue: 'No stage gates yet.' }),
    secondaryOf: (row) => joined(row, ['gate', 'gateStatus']),
    secondaryLabel: t('development.gate', { defaultValue: 'Gate' }),
    onCreated: () => setGateOpen(false),
  })
  const recordsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'development',
    resource: 'IpRecord',
    enabled: gold,
    empty: t('development.emptyRecords', { defaultValue: 'No IP or regulatory records yet.' }),
    secondaryOf: (row) => row.recordKind || '—',
    secondaryLabel: t('development.recordKind', { defaultValue: 'Kind' }),
    onCreated: () => setRecordOpen(false),
  })
  const marketsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'development',
    resource: 'TestMarket',
    enabled: gold,
    empty: t('development.emptyMarkets', { defaultValue: 'No test markets yet.' }),
    secondaryOf: (row) => row.planNote || '—',
    secondaryLabel: t('development.planNote', { defaultValue: 'Plan' }),
    onCreated: () => setMarketOpen(false),
  })
  const warrantiesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'development',
    resource: 'WarrantyPolicy',
    enabled: gold,
    empty: t('development.emptyWarranties', { defaultValue: 'No warranty policies yet.' }),
    secondaryOf: (row) => row.termsNote || '—',
    secondaryLabel: t('development.termsNote', { defaultValue: 'Terms' }),
    onCreated: () => setWarrantyOpen(false),
  })
  const recallsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'development',
    resource: 'RecallPolicy',
    enabled: gold,
    empty: t('development.emptyRecalls', { defaultValue: 'No recall policies yet.' }),
    secondaryOf: (row) => row.strategyNote || '—',
    secondaryLabel: t('development.strategyNote', { defaultValue: 'Strategy' }),
    onCreated: () => setRecallOpen(false),
  })
  const authoritiesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'development',
    resource: 'DesignAuthority',
    enabled: gold,
    empty: t('development.emptyAuthorities', { defaultValue: 'No design authority rows yet.' }),
    sortField: 'stageName',
    nameField: 'stageName',
    primaryOf: (row) => row.stageName || '—',
    primaryLabel: t('development.stageName', { defaultValue: 'Stage' }),
    secondaryOf: (row) => row.holder || '—',
    secondaryLabel: t('development.holder', { defaultValue: 'Holder' }),
    onCreated: () => setAuthorityOpen(false),
  })
  if (!gold) return null
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('development.gates', { defaultValue: 'Stage gates' })} open={gateOpen} onToggle={() => setGateOpen((v) => !v)} reg={gatesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('development.records', { defaultValue: 'IP and regulatory records' })} open={recordOpen} onToggle={() => setRecordOpen((v) => !v)} reg={recordsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('development.markets', { defaultValue: 'Test markets' })} open={marketOpen} onToggle={() => setMarketOpen((v) => !v)} reg={marketsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('development.warranties', { defaultValue: 'Warranty policies' })} open={warrantyOpen} onToggle={() => setWarrantyOpen((v) => !v)} reg={warrantiesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('development.recalls', { defaultValue: 'Recall policies' })} open={recallOpen} onToggle={() => setRecallOpen((v) => !v)} reg={recallsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('development.authorities', { defaultValue: 'Design authority' })} open={authorityOpen} onToggle={() => setAuthorityOpen((v) => !v)} reg={authoritiesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}
