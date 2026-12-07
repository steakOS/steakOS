// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Plus } from 'lucide-react'
import { useGoldDomainRegister } from '../components/GoldDeskDomainRegister'
import useRecordView from '../hooks/useRecordView'
import DeskShell from '../components/desk/DeskShell'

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

function useFinanceRecordView() {
  const navigate = useNavigate()
  return useRecordView({
    onEdit: (pkg, resource, row) => {
      if (row?.id != null) navigate(`/domains/${pkg}/${resource}/${row.id}`)
    },
  })
}

export function FixedAssetsDesk() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useFinanceRecordView()
  const [error, setError] = useState(null)
  const [info, setInfo] = useState(null)
  const [assetOpen, setAssetOpen] = useState(false)
  const [runOpen, setRunOpen] = useState(false)
  const opts = {
    openView,
    onError: (message) => setError(message),
    onInfo: (message) => setInfo(message),
    pageSize: 100,
  }
  const assetsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'finance',
    resource: 'FixedAsset',
    enabled: true,
    empty: t('finance.emptyAssets', { defaultValue: 'No assets yet.' }),
    secondaryOf: (row) => [row.cost, row.usefulLifeMonths ? `${row.usefulLifeMonths}` : null].filter((v) => v != null && v !== '').join(' · ') || '—',
    secondaryLabel: t('finance.assetCost', { defaultValue: 'Cost' }),
    onCreated: () => setAssetOpen(false),
  })
  const runsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'finance',
    resource: 'DepreciationRun',
    enabled: true,
    empty: t('finance.emptyRuns', { defaultValue: 'No depreciation runs yet.' }),
    sortField: 'id',
    primaryOf: (row) => row.period || '—',
    primaryLabel: t('finance.period', { defaultValue: 'Period' }),
    secondaryOf: (row) => (row.amount != null ? String(row.amount) : '—'),
    secondaryLabel: t('finance.amount', { defaultValue: 'Amount' }),
    onCreated: () => setRunOpen(false),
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
        title={t('features.fixedAssetsDesk', { ns: 'common', defaultValue: 'Fixed assets' })}
        helpContext={{ desk: 'fixedassets' }}
        list={(
          <>
            <GoldListBlock
              title={t('finance.assets', { defaultValue: 'Assets' })}
              open={assetOpen}
              onToggle={() => setAssetOpen((v) => !v)}
              reg={assetsReg}
              newLabel={newLabel}
              cancelLabel={cancelLabel}
            />
            <GoldListBlock
              title={t('finance.depreciationRuns', { defaultValue: 'Depreciation runs' })}
              open={runOpen}
              onToggle={() => setRunOpen((v) => !v)}
              reg={runsReg}
              newLabel={newLabel}
              cancelLabel={cancelLabel}
            />
          </>
        )}
      />
    </>
  )
}

export function TaxDesk() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useFinanceRecordView()
  const [error, setError] = useState(null)
  const [info, setInfo] = useState(null)
  const [open, setOpen] = useState(false)
  const filingsReg = useGoldDomainRegister({
    pkg: 'finance',
    resource: 'TaxFiling',
    enabled: true,
    empty: t('finance.emptyFilings', { defaultValue: 'No filings yet.' }),
    secondaryOf: (row) => [row.period, row.filingState].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('finance.filingState', { defaultValue: 'State' }),
    openView,
    onError: (message) => setError(message),
    onInfo: (message) => setInfo(message),
    onCreated: () => setOpen(false),
    pageSize: 100,
  })
  return (
    <>
      {error ? <div className="banner-error">{error}</div> : null}
      {info ? <div className="banner-info">{info}</div> : null}
      {viewModal}
      <DeskShell
        layout="single"
        title={t('features.taxDesk', { ns: 'common', defaultValue: 'Tax' })}
        helpContext={{ desk: 'tax' }}
        newExpanded={open}
        onToggleNew={() => setOpen((v) => !v)}
        newLabel={t('finance.newFiling', { defaultValue: 'New filing' })}
        newPanel={filingsReg.createPanel}
        list={filingsReg.list}
      />
    </>
  )
}

export function TreasuryHedgePanel() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useFinanceRecordView()
  const [open, setOpen] = useState(false)
  const hedgesReg = useGoldDomainRegister({
    pkg: 'finance',
    resource: 'TreasuryHedge',
    enabled: true,
    empty: t('finance.emptyHedges', { defaultValue: 'No hedges yet.' }),
    secondaryOf: (row) => [row.instrument, row.notional].filter(Boolean).join(' · ') || '—',
    secondaryLabel: t('finance.notional', { defaultValue: 'Notional' }),
    openView,
    onCreated: () => setOpen(false),
    pageSize: 100,
  })
  return (
    <>
      {viewModal}
      <GoldListBlock
        title={t('finance.hedges', { defaultValue: 'Hedges' })}
        open={open}
        onToggle={() => setOpen((v) => !v)}
        reg={hedgesReg}
        newLabel={t('actions.new', { ns: 'common', defaultValue: 'New' })}
        cancelLabel={t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })}
      />
    </>
  )
}
