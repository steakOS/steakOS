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

export function ShopFloorRoutePanels() {
  const { t } = useTranslation(['desks', 'common'])
  const navigate = useNavigate()
  const { viewModal, openView } = useRecordView({
    onEdit: (pkg, resource, row) => {
      if (row?.id != null) navigate(`/domains/${pkg}/${resource}/${row.id}`)
    },
  })
  const [gold, setGold] = useState(false)
  const [routeOpen, setRouteOpen] = useState(false)
  const [stepOpen, setStepOpen] = useState(false)
  const [reportOpen, setReportOpen] = useState(false)
  useEffect(() => {
    let cancelled = false
    meApi.get().then((me) => {
      if (!cancelled) setGold(isGoldMetal(me?.templateTier))
    }).catch(() => {
      if (!cancelled) setGold(false)
    })
    return () => { cancelled = true }
  }, [])
  const opts = { openView, pageSize: 100 }
  const routesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'ProductionRoute',
    enabled: gold,
    empty: t('scm.emptyRoutes', { defaultValue: 'No routings yet.' }),
    secondaryOf: (row) => row.productNote || '—',
    secondaryLabel: t('scm.product', { defaultValue: 'Product' }),
    onCreated: () => setRouteOpen(false),
  })
  const stepsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'RouteStep',
    enabled: gold,
    empty: t('scm.emptySteps', { defaultValue: 'No steps yet.' }),
    sortField: 'id',
    primaryOf: (row) => (row.sequenceNo != null ? String(row.sequenceNo) : '—'),
    primaryLabel: t('scm.sequence', { defaultValue: 'Sequence' }),
    secondaryOf: (row) => row.workCenter || '—',
    secondaryLabel: t('scm.workCenter', { defaultValue: 'Work center' }),
    onCreated: () => setStepOpen(false),
  })
  const reportsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'MesReport',
    enabled: gold,
    empty: t('scm.emptyReports', { defaultValue: 'No MES reports yet.' }),
    sortField: 'id',
    primaryOf: (row) => row.reportState || '—',
    primaryLabel: t('scm.reportState', { defaultValue: 'State' }),
    secondaryOf: (row) => row.note || '—',
    secondaryLabel: t('scm.note', { defaultValue: 'Note' }),
    onCreated: () => setReportOpen(false),
  })
  if (!gold) return null
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock title={t('scm.routings', { defaultValue: 'Routings' })} open={routeOpen} onToggle={() => setRouteOpen((v) => !v)} reg={routesReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('scm.steps', { defaultValue: 'Steps' })} open={stepOpen} onToggle={() => setStepOpen((v) => !v)} reg={stepsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
      <GoldListBlock title={t('scm.mesReports', { defaultValue: 'MES reports' })} open={reportOpen} onToggle={() => setReportOpen((v) => !v)} reg={reportsReg} newLabel={newLabel} cancelLabel={cancelLabel} />
    </>
  )
}
