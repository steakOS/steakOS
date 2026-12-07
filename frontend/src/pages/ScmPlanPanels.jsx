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

function usePlanView() {
  const navigate = useNavigate()
  return useRecordView({
    onEdit: (pkg, resource, row) => {
      if (row?.id != null) navigate(`/domains/${pkg}/${resource}/${row.id}`)
    },
  })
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

export function ShopFloorPlanPanels() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = usePlanView()
  const gold = useGoldFlag()
  const [demandOpen, setDemandOpen] = useState(false)
  const [scheduleOpen, setScheduleOpen] = useState(false)
  const opts = { openView, pageSize: 100 }
  const demandReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'DemandPlan',
    enabled: gold,
    empty: t('scm.emptyDemand', { defaultValue: 'No demand plans yet.' }),
    secondaryOf: (row) => [row.period, row.demandNote].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('scm.demand', { defaultValue: 'Demand' }),
    onCreated: () => setDemandOpen(false),
  })
  const scheduleReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'MasterSchedule',
    enabled: gold,
    empty: t('scm.emptySchedules', { defaultValue: 'No master schedules yet.' }),
    secondaryOf: (row) => [row.period, row.itemNote].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('scm.made', { defaultValue: 'What is made' }),
    onCreated: () => setScheduleOpen(false),
  })
  if (!gold) return null
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('scm.demandPlans', { defaultValue: 'Demand and materials' })} open={demandOpen} onToggle={() => setDemandOpen((v) => !v)} reg={demandReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('scm.masterSchedules', { defaultValue: 'Master production schedule' })} open={scheduleOpen} onToggle={() => setScheduleOpen((v) => !v)} reg={scheduleReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}

export function BuyersPlanPanels() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = usePlanView()
  const gold = useGoldFlag()
  const [distOpen, setDistOpen] = useState(false)
  const [warehouseOpen, setWarehouseOpen] = useState(false)
  const [mileOpen, setMileOpen] = useState(false)
  const opts = { openView, pageSize: 100 }
  const distReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'DistributionPlan',
    enabled: gold,
    empty: t('scm.emptyDistribution', { defaultValue: 'No distribution plans yet.' }),
    secondaryOf: (row) => row.period || '—',
    secondaryLabel: t('scm.period', { defaultValue: 'Period' }),
    onCreated: () => setDistOpen(false),
  })
  const warehousesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'WarehouseSite',
    enabled: gold,
    empty: t('scm.emptyWarehouses', { defaultValue: 'No warehouses yet.' }),
    secondaryOf: (row) => [row.site, row.coordinatesWith].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('scm.coordinates', { defaultValue: 'Coordinates with' }),
    onCreated: () => setWarehouseOpen(false),
  })
  const milesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'LastMileShipment',
    enabled: gold,
    empty: t('scm.emptyLastMile', { defaultValue: 'No last-mile shipments yet.' }),
    secondaryOf: (row) => row.destination || '—',
    secondaryLabel: t('scm.destination', { defaultValue: 'Destination' }),
    onCreated: () => setMileOpen(false),
  })
  if (!gold) return null
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('scm.distribution', { defaultValue: 'Distribution planning' })} open={distOpen} onToggle={() => setDistOpen((v) => !v)} reg={distReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('scm.warehouses', { defaultValue: 'Warehouses' })} open={warehouseOpen} onToggle={() => setWarehouseOpen((v) => !v)} reg={warehousesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('scm.lastMile', { defaultValue: 'Last mile' })} open={mileOpen} onToggle={() => setMileOpen((v) => !v)} reg={milesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}
