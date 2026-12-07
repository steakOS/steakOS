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

function useSalesRecordView() {
  const navigate = useNavigate()
  return useRecordView({
    onEdit: (pkg, resource, row) => {
      if (row?.id != null) navigate(`/domains/${pkg}/${resource}/${row.id}`)
    },
  })
}

export function CustomersDesk() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useSalesRecordView()
  const [error, setError] = useState(null)
  const [info, setInfo] = useState(null)
  const [open, setOpen] = useState(false)
  const customersReg = useGoldDomainRegister({
    pkg: 'sales',
    resource: 'Customer',
    enabled: true,
    empty: t('sales.emptyCustomers', { defaultValue: 'No customers yet.' }),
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
        title={t('features.customersDesk', { ns: 'common', defaultValue: 'Customers' })}
        helpContext={{ desk: 'sales', resource: 'Customer' }}
        newExpanded={open}
        onToggleNew={() => setOpen((v) => !v)}
        newLabel={t('sales.newCustomer', { defaultValue: 'New customer' })}
        newPanel={customersReg.createPanel}
        list={customersReg.list}
      />
    </>
  )
}

export function GoToMarketDesk() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useSalesRecordView()
  const [error, setError] = useState(null)
  const [info, setInfo] = useState(null)
  const [modeOpen, setModeOpen] = useState(false)
  const [showroomOpen, setShowroomOpen] = useState(false)
  const [partnerOpen, setPartnerOpen] = useState(false)
  const opts = {
    openView,
    onError: (message) => setError(message),
    onInfo: (message) => setInfo(message),
    pageSize: 100,
  }
  const modesReg = useGoldDomainRegister({
    ...opts,
    pkg: 'sales',
    resource: 'SalesChannel',
    enabled: true,
    empty: t('sales.emptyModes', { defaultValue: 'No modes yet.' }),
    secondaryOf: (row) => row.mode || '—',
    secondaryLabel: t('sales.mode', { defaultValue: 'Mode' }),
    onCreated: () => setModeOpen(false),
  })
  const showroomsReg = useGoldDomainRegister({
    ...opts,
    pkg: 'sales',
    resource: 'Storefront',
    enabled: true,
    empty: t('sales.emptyShowrooms', { defaultValue: 'No showrooms yet.' }),
    secondaryOf: (row) => row.url || '—',
    secondaryLabel: t('sales.address', { defaultValue: 'Address' }),
    onCreated: () => setShowroomOpen(false),
  })
  const partnersReg = useGoldDomainRegister({
    ...opts,
    pkg: 'sales',
    resource: 'SalesPartner',
    enabled: true,
    empty: t('sales.emptyPartners', { defaultValue: 'No partners yet.' }),
    secondaryOf: (row) => row.role || '—',
    secondaryLabel: t('sales.role', { defaultValue: 'Role' }),
    onCreated: () => setPartnerOpen(false),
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
        title={t('features.gtmDesk', { ns: 'common', defaultValue: 'go-to-Market' })}
        helpContext={{ desk: 'gtm' }}
        list={(
          <>
            <GoldListBlock
              title={t('sales.modes', { defaultValue: 'Modes' })}
              open={modeOpen}
              onToggle={() => setModeOpen((v) => !v)}
              reg={modesReg}
              newLabel={newLabel}
              cancelLabel={cancelLabel}
            />
            <GoldListBlock
              title={t('sales.showrooms', { defaultValue: 'Showrooms' })}
              open={showroomOpen}
              onToggle={() => setShowroomOpen((v) => !v)}
              reg={showroomsReg}
              newLabel={newLabel}
              cancelLabel={cancelLabel}
            />
            <GoldListBlock
              title={t('sales.partners', { defaultValue: 'Partners' })}
              open={partnerOpen}
              onToggle={() => setPartnerOpen((v) => !v)}
              reg={partnersReg}
              newLabel={newLabel}
              cancelLabel={cancelLabel}
            />
          </>
        )}
      />
    </>
  )
}

export function CpqDesk() {
  const { t } = useTranslation(['desks', 'common'])
  const { viewModal, openView } = useSalesRecordView()
  const [error, setError] = useState(null)
  const [info, setInfo] = useState(null)
  const [open, setOpen] = useState(false)
  const cpqReg = useGoldDomainRegister({
    pkg: 'sales',
    resource: 'CpqConfiguration',
    enabled: true,
    empty: t('sales.emptyCpq', { defaultValue: 'No configurations yet.' }),
    secondaryOf: (row) => row.priceNote || '—',
    secondaryLabel: t('sales.priceNote', { defaultValue: 'Price note' }),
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
        title={t('features.cpqDesk', { ns: 'common', defaultValue: 'CPQ' })}
        helpContext={{ desk: 'cpq' }}
        newExpanded={open}
        onToggleNew={() => setOpen((v) => !v)}
        newLabel={t('sales.newCpq', { defaultValue: 'New configuration' })}
        newPanel={cpqReg.createPanel}
        list={cpqReg.list}
      />
    </>
  )
}
