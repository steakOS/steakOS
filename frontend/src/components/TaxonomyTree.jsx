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

import { useCallback, useEffect, useMemo, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { ChevronDown, ChevronRight, Eye, Pencil, Trash2 } from 'lucide-react'
import { domainsApi } from '../api/client'
import { withReturnTo } from '../config/domainRegistry'
import { branchIds, buildTaxonomyTree } from './taxonomyTreeModel'

const PAGE = 100

function rowsOf(res) {
  if (Array.isArray(res?.items)) return res.items
  if (Array.isArray(res)) return res
  return []
}

async function loadAllTerms() {
  const all = []
  let offset = 0
  let total = Infinity
  while (offset < total && offset < 5000) {
    const res = await domainsApi.list('capability', 'TaxonomyTerm', {
      max: PAGE,
      offset,
      sort: 'id',
      order: 'asc',
    })
    const items = rowsOf(res)
    all.push(...items)
    total = Number(res?.total ?? all.length)
    if (!items.length) break
    offset += items.length
  }
  return all
}

function TreeNodes({ nodes, openIds, onToggle, onOpen, onEdit, onDelete, root = false }) {
  const { t } = useTranslation('common')
  const expandLabel = t('capability.expand', { ns: 'desks', defaultValue: 'Expand' })
  const collapseLabel = t('capability.collapse', { ns: 'desks', defaultValue: 'Collapse' })
  return (
    <ul className={root ? 'tax-tree' : undefined} role="group">
      {nodes.map((node) => {
        const id = String(node.row.id)
        const hasKids = node.children.length > 0
        const open = hasKids && openIds.has(id)
        const name = node.row.name || '—'
        return (
          <li key={id} role="treeitem" aria-expanded={hasKids ? open : undefined}>
            <div className="tax-row">
              {hasKids ? (
                <button
                  type="button"
                  className="tax-twist"
                  aria-label={open ? collapseLabel : expandLabel}
                  onClick={() => onToggle(id)}
                >
                  {open ? <ChevronDown size={12} /> : <ChevronRight size={12} />}
                </button>
              ) : (
                <span className="tax-twist is-leaf" aria-hidden="true" />
              )}
              <button
                type="button"
                className="tax-name"
                title={node.row.systemOfRecord || name}
                onClick={() => onOpen(node.row)}
              >
                {name}
              </button>
              <span className="tax-acts">
                <button type="button" className="tax-act" title={t('view.open')} aria-label={t('view.open')} onClick={() => onOpen(node.row)}>
                  <Eye size={12} />
                </button>
                <button type="button" className="tax-act" title={t('actions.edit')} aria-label={t('actions.edit')} onClick={() => onEdit(node.row)}>
                  <Pencil size={12} />
                </button>
                <button type="button" className="tax-act" title={t('actions.delete')} aria-label={t('actions.delete')} onClick={() => onDelete(node.row)}>
                  <Trash2 size={12} />
                </button>
              </span>
            </div>
            {open ? (
              <TreeNodes
                nodes={node.children}
                openIds={openIds}
                onToggle={onToggle}
                onOpen={onOpen}
                onEdit={onEdit}
                onDelete={onDelete}
              />
            ) : null}
          </li>
        )
      })}
    </ul>
  )
}

export default function TaxonomyTree({ openView, reloadToken = 0 }) {
  const { t } = useTranslation(['desks', 'common'])
  const navigate = useNavigate()
  const location = useLocation()
  const [rows, setRows] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [openIds, setOpenIds] = useState(() => new Set())

  useEffect(() => {
    let cancel = false
    setLoading(true)
    loadAllTerms()
      .then((items) => {
        if (!cancel) {
          setRows(items)
          setError(null)
        }
      })
      .catch((e) => {
        if (!cancel) setError(e.message || String(e))
      })
      .finally(() => {
        if (!cancel) setLoading(false)
      })
    return () => {
      cancel = true
    }
  }, [reloadToken])

  const tree = useMemo(() => buildTaxonomyTree(rows), [rows])

  const onToggle = useCallback((id) => {
    setOpenIds((prev) => {
      const next = new Set(prev)
      if (next.has(id)) next.delete(id)
      else next.add(id)
      return next
    })
  }, [])

  const expandAll = useCallback(() => {
    setOpenIds(new Set(branchIds(tree)))
  }, [tree])

  const collapseAll = useCallback(() => {
    setOpenIds(new Set())
  }, [])

  const onEdit = useCallback(
    (row) => {
      if (row?.id === null || row?.id === undefined) return
      const origin = `${location.pathname}${location.search || ''}`
      navigate(withReturnTo(`/domains/capability/TaxonomyTerm/${row.id}`, origin))
    },
    [location.pathname, location.search, navigate],
  )

  const onDelete = useCallback(
    async (row) => {
      const label = row?.name || t('view.untitled', { ns: 'common', defaultValue: 'this record' })
      if (!window.confirm(t('actions.confirmDelete', { ns: 'common', label }))) return
      try {
        await domainsApi.remove('capability', 'TaxonomyTerm', row.id)
        setRows((prev) => prev.filter((item) => String(item.id) !== String(row.id)))
        setOpenIds((prev) => {
          const next = new Set(prev)
          next.delete(String(row.id))
          return next
        })
      } catch (e) {
        setError(e.message || String(e))
      }
    },
    [t],
  )

  if (loading) {
    return <p className="tax-note">{t('actions.loading', { ns: 'common', defaultValue: 'Loading…' })}</p>
  }
  if (!tree.length && !error) {
    return (
      <p className="tax-note">
        {t('capability.emptyTerms', { defaultValue: 'No taxonomy terms yet.' })}
      </p>
    )
  }
  return (
    <div className="tax-tree-wrap">
      {error ? <p className="banner-error">{error}</p> : null}
      <div className="tax-tools">
        <button type="button" className="tax-tool" onClick={expandAll}>
          {t('capability.expandAll', { defaultValue: 'Expand all' })}
        </button>
        <button type="button" className="tax-tool" onClick={collapseAll}>
          {t('capability.collapseAll', { defaultValue: 'Collapse all' })}
        </button>
      </div>
      <div role="tree">
        <TreeNodes
          root
          nodes={tree}
          openIds={openIds}
          onToggle={onToggle}
          onOpen={(row) => openView?.('capability', 'TaxonomyTerm', row)}
          onEdit={onEdit}
          onDelete={onDelete}
        />
      </div>
    </div>
  )
}
