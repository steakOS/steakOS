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

import { useEffect } from 'react'
import { Plus, X } from 'lucide-react'
import { useTranslation } from 'react-i18next'

/**
 * Desk chrome (ADR-047 / ADR-050, V0.3.13).
 * The list is always one column. A selected record opens in a window.
 * `detailPresentation="stack"` puts a report (trial balance, budget overview)
 * under the list instead of in a window. `layout="split"` is ignored.
 */
export default function DeskShell({
  title,
  subtitle,
  beforeTabs,
  tabs,
  activeTab,
  onTabChange,
  newLabel,
  newExpanded = false,
  onToggleNew,
  newPanel,
  toolbar,
  list,
  hasSelection = false,
  emptyTitle: _emptyTitle,
  emptyBody: _emptyBody,
  detail,
  detailFooter,
  processSlot,
  helpContext,
  className = '',
  narrowSheetOpen: _narrowSheetOpen = false,
  onCloseSheet,
  /** Ignored. Side-by-side list|detail is a legacy layout as of V0.3.13. */
  layout: _layout = 'single',
  /** 'modal' opens detail in a window when a row is selected. 'stack' renders it under the list. */
  detailPresentation = 'modal',
}) {
  const { t } = useTranslation(['common', 'desks'])
  const stack = detailPresentation === 'stack'
  const showModal = !stack && Boolean(detail) && Boolean(hasSelection)
  const showStack = stack && Boolean(detail)

  const createLabel =
    newLabel ||
    t('desk.new', { ns: 'common', defaultValue: t('actions.new', { ns: 'common', defaultValue: 'New' }) })

  const helpAttrs = {}
  if (helpContext && typeof helpContext === 'object') {
    if (helpContext.desk) helpAttrs['data-help-desk'] = String(helpContext.desk)
    if (helpContext.tab) helpAttrs['data-help-tab'] = String(helpContext.tab)
    if (helpContext.resource) helpAttrs['data-help-resource'] = String(helpContext.resource)
    if (helpContext.objectId != null) helpAttrs['data-help-object-id'] = String(helpContext.objectId)
    if (helpContext.status) helpAttrs['data-help-status'] = String(helpContext.status)
    if (helpContext.processCode) helpAttrs['data-help-process'] = String(helpContext.processCode)
  }

  const showTabs = Array.isArray(tabs) && tabs.length > 0
  const showTabRow =
    showTabs || typeof onToggleNew === 'function' || Boolean(processSlot)

  useEffect(() => {
    if (!showModal) return undefined
    const onKey = (e) => {
      if (e.key === 'Escape') onCloseSheet?.()
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [showModal, onCloseSheet])

  return (
    <div className={`desk-shell-root ${className}`.trim()} {...helpAttrs}>
      {(title || subtitle || beforeTabs || showTabRow) && (
        <header className="desk-shell-header page-header" style={{ marginBottom: '1rem' }}>
          {title && <h1 className="page-title">{title}</h1>}
          {subtitle && <p className="page-sub">{subtitle}</p>}
          {beforeTabs}
          {showTabRow && (
            <div
              className="tab-row desk-tabs desk-shell-tabs toolbar-scroll"
              role={showTabs ? 'tablist' : undefined}
            >
              {processSlot ? (
                <div className="desk-shell-process-pill">{processSlot}</div>
              ) : null}
              {showTabs &&
                tabs.map((tabDef) => {
                  const Icon = tabDef.icon
                  const selected = activeTab === tabDef.id
                  return (
                    <button
                      key={tabDef.id}
                      type="button"
                      role="tab"
                      aria-selected={selected}
                      className={`btn ${selected ? 'btn-primary' : 'btn-ghost'}`}
                      onClick={() => onTabChange?.(tabDef.id)}
                    >
                      {Icon ? <Icon size={14} aria-hidden /> : null} {tabDef.label}
                    </button>
                  )
                })}
              {typeof onToggleNew === 'function' && !newExpanded && (
                <button
                  type="button"
                  className="btn btn-secondary desk-new-collapsed desk-new-in-tabs"
                  onClick={onToggleNew}
                >
                  <Plus size={14} aria-hidden /> {createLabel}
                </button>
              )}
            </div>
          )}
        </header>
      )}

      <div className="desk-shell desk-shell--single">
        <div className="desk-shell-col1">
          {typeof onToggleNew === 'function' && newExpanded && (
            <div className="desk-new-expanded card" id="desk-create">
              <div className="desk-new-expanded-bar">
                <h2 className="section-label" style={{ marginTop: 0, marginBottom: 0 }}>
                  {createLabel}
                </h2>
                <button
                  type="button"
                  className="btn btn-ghost"
                  onClick={onToggleNew}
                  aria-label={t('actions.cancel', { ns: 'common', defaultValue: 'Cancel' })}
                >
                  <X size={16} aria-hidden />
                </button>
              </div>
              {newPanel}
            </div>
          )}

          {toolbar && <div className="desk-shell-toolbar toolbar">{toolbar}</div>}

          <div className="desk-shell-list">{list}</div>

          {showStack && (
            <div className="desk-detail-stack">
              {detail}
              {detailFooter && <footer className="desk-detail-footer">{detailFooter}</footer>}
            </div>
          )}
        </div>
      </div>

      {showModal && (
        <div
          className="error-dialog-backdrop content-view-backdrop"
          role="presentation"
          onClick={() => onCloseSheet?.()}
        >
          <div
            className="content-view-dialog record-view-dialog desk-detail-modal"
            role="dialog"
            aria-modal="true"
            aria-label={t('desk.recordWindow', { ns: 'common', defaultValue: 'Record' })}
            onClick={(e) => e.stopPropagation()}
          >
            <header className="content-view-header record-view-top">
              <span className="record-view-crumb">
                {t('desk.recordWindow', { ns: 'common', defaultValue: 'Record' })}
              </span>
              <button
                type="button"
                className="btn btn-ghost"
                onClick={() => onCloseSheet?.()}
                aria-label={t('actions.close', { ns: 'common', defaultValue: 'Close' })}
              >
                <X size={16} aria-hidden />
              </button>
            </header>
            <div className="content-view-body desk-shell-detail">
              {detail}
              {detailFooter && <footer className="desk-detail-footer">{detailFooter}</footer>}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
