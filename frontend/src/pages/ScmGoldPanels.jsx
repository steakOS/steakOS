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
import DeskShell from '../components/desk/DeskShell'

const IBOM_LIST = { bomStage: 'IBOM' }
const IBOM_DEFAULTS = { bomStage: 'IBOM', bomStatus: 'ACTIVE', structureLevel: 1 }
const IBOM_HIDDEN = ['bomStage', 'bomStatus', 'structureLevel', 'description']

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

function useScmRecordView() {
  const navigate = useNavigate()
  return useRecordView({
    onEdit: (pkg, resource, row) => {
      if (row?.id != null) navigate(`/domains/${pkg}/${resource}/${row.id}`)
    },
  })
}

export function DeliveryGoldPanels() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useScmRecordView()
  const [gold, setGold] = useState(false)
  const [runOpen, setRunOpen] = useState(false)
  const [dispatchOpen, setDispatchOpen] = useState(false)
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
  const runsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'delivery',
    resource: 'DeliveryRun',
    enabled: gold,
    empty: t('delivery.emptyRuns', { defaultValue: 'No delivery runs yet.' }),
    secondaryOf: (row) => [row.runState, row.reference].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('delivery.runState', { defaultValue: 'State' }),
    onCreated: () => setRunOpen(false),
  })
  const dispatchesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'delivery',
    resource: 'ResourceDispatch',
    enabled: gold,
    empty: t('delivery.emptyDispatches', { defaultValue: 'No dispatches yet.' }),
    secondaryOf: (row) => row.resources || '—',
    secondaryLabel: t('delivery.resources', { defaultValue: 'Resources' }),
    onCreated: () => setDispatchOpen(false),
  })
  if (!gold) return null
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {viewModal}
      <GoldListBlock
        title={t('delivery.runs', { defaultValue: 'Delivery runs' })}
        open={runOpen}
        onToggle={() => setRunOpen((v) => !v)}
        reg={runsReg}
        newLabel={newLabel}
        cancelLabel={cancelLabel}
      />
      <GoldListBlock
        title={t('delivery.dispatches', { defaultValue: 'Dispatches' })}
        open={dispatchOpen}
        onToggle={() => setDispatchOpen((v) => !v)}
        reg={dispatchesReg}
        newLabel={newLabel}
        cancelLabel={cancelLabel}
      />
    </>
  )
}

export default function AdvancedScmDesk() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useScmRecordView()
  const [error, setError] = useState(null)
  const [info, setInfo] = useState(null)
  const [creditOpen, setCreditOpen] = useState(false)
  const [installedOpen, setInstalledOpen] = useState(false)
  const [ibomOpen, setIbomOpen] = useState(false)
  const opts = {
    openView,
    onError: (message) => setError(message),
    onInfo: (message) => setInfo(message),
    pageSize: 100,
  }
  const creditsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'SlaCredit',
    enabled: true,
    empty: t('scm.emptyCredits', { defaultValue: 'No SLA credits yet.' }),
    secondaryOf: (row) => [row.tier, row.creditAmount].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('scm.credit', { defaultValue: 'Credit' }),
    onCreated: () => setCreditOpen(false),
  })
  const installedReg = useGoldDomainRegister({
    ...opts,
    pkg: 'supplychain',
    resource: 'InstalledConfiguration',
    enabled: true,
    empty: t('scm.emptyInstalled', { defaultValue: 'No installed configurations yet.' }),
    secondaryOf: (row) => row.site || '—',
    secondaryLabel: t('scm.site', { defaultValue: 'Site' }),
    onCreated: () => setInstalledOpen(false),
  })
  const ibomReg = useGoldDomainRegister({
    ...opts,
    pkg: 'production',
    resource: 'BillOfMaterials',
    enabled: true,
    empty: t('scm.emptyIboms', { defaultValue: 'No installed bills yet.' }),
    secondaryOf: (row) => [row.bomStage, row.structureLevel != null ? `level ${row.structureLevel}` : null].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('scm.stage', { defaultValue: 'Stage' }),
    listParams: IBOM_LIST,
    hiddenFields: IBOM_HIDDEN,
    defaults: IBOM_DEFAULTS,
    onCreated: () => setIbomOpen(false),
  })
  const newLabel = t('actions.new', { ns: 'common', defaultValue: 'New' })
  const cancelLabel = t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })
  return (
    <>
      {error ? <div className="banner-error">{error}</div> : null}
      {info ? <div className="banner-info">{info}</div> : null}
      {viewModal}
      <DeskShell
        layout="single"
        title={t('features.advancedScmDesk', { ns: 'common', defaultValue: 'Advanced SCM' })}
        helpContext={{ desk: 'scm' }}
        list={(
          <>
            <GoldListBlock
              title={t('scm.credits', { defaultValue: 'SLA credits' })}
              open={creditOpen}
              onToggle={() => setCreditOpen((v) => !v)}
              reg={creditsReg}
              newLabel={newLabel}
              cancelLabel={cancelLabel}
            />
            <GoldListBlock
              title={t('scm.installed', { defaultValue: 'Installed configuration' })}
              open={installedOpen}
              onToggle={() => setInstalledOpen((v) => !v)}
              reg={installedReg}
              newLabel={newLabel}
              cancelLabel={cancelLabel}
            />
            <GoldListBlock
              title={t('scm.iboms', { defaultValue: 'Installed bills' })}
              open={ibomOpen}
              onToggle={() => setIbomOpen((v) => !v)}
              reg={ibomReg}
              newLabel={newLabel}
              cancelLabel={cancelLabel}
            />
          </>
        )}
      />
    </>
  )
}
