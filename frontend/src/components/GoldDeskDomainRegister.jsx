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

import { useCallback, useEffect, useRef, useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { Eye, Pencil, Trash2 } from 'lucide-react'
import { domainsApi } from '../api/client'
import ResponsiveDataList from './ResponsiveDataList'
import ListPager from './ListPager'
import ListSortHeader from './ListSortHeader'
import RowActionSlots from './RowActionSlots'
import SchemaFormFields, {
  bodyFromSchemaForm,
  emptyFromSchema,
} from '../forms/SchemaFormFields'
import { withReturnTo } from '../config/domainRegistry'

const ROW_ACTION_CLASS = 'btn btn-ghost btn-danger'

function rowsFromListResponse(res) {
  if (Array.isArray(res?.items)) return res.items
  if (Array.isArray(res)) return res
  return []
}

function GoldDomainCreateForm({
  pkg,
  resource,
  onDirtyChange,
  onCreated,
  onError,
  existingNames = [],
  nameField = 'name',
  hiddenFields = [],
  defaults = {},
}) {
  const { t } = useTranslation('common')
  const [schema, setSchema] = useState(null)
  const [schemaError, setSchemaError] = useState(null)
  const [form, setForm] = useState({ name: '', description: '' })
  const [baseline, setBaseline] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)

  useEffect(() => {
    let cancelled = false
    domainsApi
      .schema(pkg, resource)
      .then((s) => {
        if (cancelled) return
        const empty = emptyFromSchema(s)
        setSchema(s)
        setForm(empty)
        setBaseline(JSON.stringify(empty))
        setSchemaError(null)
      })
      .catch((e) => {
        if (!cancelled) setSchemaError(e.message || String(e))
      })
    return () => {
      cancelled = true
    }
  }, [pkg, resource])

  useEffect(() => {
    if (!baseline) {
      onDirtyChange?.(false)
      return
    }
    onDirtyChange?.(JSON.stringify(form) !== baseline)
  }, [form, baseline, onDirtyChange])

  useEffect(() => () => onDirtyChange?.(false), [onDirtyChange])

  const onChange = (e) => {
    const { name, value, type, checked } = e.target
    setForm((f) => ({ ...f, [name]: type === 'checkbox' ? checked : value }))
  }

  const onSubmit = async (e) => {
    e.preventDefault()
    if (!schema || busy) return
    setError(null)
    setBusy(true)
    try {
      const created = await domainsApi.create(pkg, resource, {
        ...bodyFromSchemaForm(schema, form),
        ...defaults,
      })
      onCreated?.(created)
    } catch (err) {
      const message = err.message || String(err)
      setError(message)
      onError?.(message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <form className="form-grid" onSubmit={onSubmit}>
      {schemaError && (
        <p className="banner-error" style={{ margin: 0 }}>
          {schemaError}
        </p>
      )}
      {error && (
        <p className="banner-error" style={{ margin: 0 }}>
          {error}
        </p>
      )}
      {schema ? (
        <SchemaFormFields
          schema={{
            ...schema,
            fields: (schema.fields || []).filter((f) => !hiddenFields.includes(f.name)),
          }}
          form={form}
          onChange={onChange}
          disabled={busy}
        />
      ) : (
        <p className="muted">{t('actions.loading', { defaultValue: 'Loading…' })}</p>
      )}
      {(() => {
        const typed = String(form[nameField] || '').trim().toLowerCase()
        if (!typed) return null
        const reused = existingNames.some((n) => String(n || '').trim().toLowerCase() === typed)
        return reused ? (
          <p className="banner-warn" style={{ margin: 0 }}>
            {t('fields.nameReuseWarn', {
              defaultValue: 'A record with this name already exists. You can still save it.',
            })}
          </p>
        ) : null
      })()}
      <button type="submit" className="btn btn-primary" disabled={busy || !schema}>
        {t('actions.create', { defaultValue: 'Create' })}
      </button>
    </form>
  )
}

/**
 * Gold-only master list on an existing desk: domainsApi list, schema create
 * (same fields as DomainForm), view via the desk modal, edit via DomainForm.
 */
export function useGoldDomainRegister({
  pkg,
  resource,
  enabled,
  empty,
  showDelete = true,
  sortField = 'name',
  pageSize = 25,
  primaryOf,
  secondaryOf: secondaryOfProp,
  primaryLabel,
  secondaryLabel,
  nameField = 'name',
  listParams = {},
  hiddenFields = [],
  defaults = {},
  openView,
  selectedId = null,
  onSelect = null,
  onError,
  onInfo,
  onCreated,
}) {
  const { t } = useTranslation('common')
  const navigate = useNavigate()
  const location = useLocation()
  const [items, setItems] = useState([])
  const [page, setPage] = useState({ max: pageSize, offset: 0, total: 0 })
  const [sort, setSort] = useState(sortField)
  const [order, setOrder] = useState('asc')
  const [loading, setLoading] = useState(false)
  const [dirty, setDirty] = useState(false)
  const [formKey, setFormKey] = useState(0)
  const deepLink = useRef(null)
  const onErrorRef = useRef(onError)
  const onInfoRef = useRef(onInfo)
  const onCreatedRef = useRef(onCreated)
  const openViewRef = useRef(openView)
  onErrorRef.current = onError
  onInfoRef.current = onInfo
  onCreatedRef.current = onCreated
  openViewRef.current = openView
  const onDirtyChange = useCallback((next) => setDirty(!!next), [])

  const reload = useCallback(async () => {
    const res = await domainsApi.list(pkg, resource, {
      max: page.max,
      offset: page.offset,
      sort,
      order,
      ...listParams,
    })
    const list = rowsFromListResponse(res)
    setItems(list)
    setPage((pg) => ({
      ...pg,
      max: res?.max ?? pg.max,
      offset: res?.offset ?? pg.offset,
      total: res?.total ?? list.length,
    }))
    return list
  }, [pkg, resource, page.max, page.offset, sort, order, JSON.stringify(listParams || {})])

  useEffect(() => {
    if (!enabled) return undefined
    let cancelled = false
    setLoading(true)
    reload()
      .catch((e) => {
        if (!cancelled) onErrorRef.current?.(e.message || String(e))
      })
      .finally(() => {
        if (!cancelled) setLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [enabled, reload])

  useEffect(() => {
    if (!enabled || onSelect || !selectedId) return undefined
    if (deepLink.current === String(selectedId)) return undefined
    let cancelled = false
    domainsApi
      .get(pkg, resource, selectedId)
      .then((full) => {
        if (cancelled || !full) return
        openViewRef.current?.(pkg, resource, full)
        deepLink.current = String(selectedId)
      })
      .catch((e) => {
        if (!cancelled) onErrorRef.current?.(e.message || String(e))
      })
    return () => {
      cancelled = true
    }
  }, [enabled, onSelect, selectedId, pkg, resource])

  const onSortChange = useCallback(({ sort: s, order: o }) => {
    setSort(s || sortField)
    setOrder(o === 'desc' ? 'desc' : 'asc')
    setPage((pg) => ({ ...pg, offset: 0 }))
  }, [sortField])

  const onEdit = useCallback(
    (record) => {
      if (!record?.id && record?.id !== 0) return
      const origin = `${location.pathname}${location.search || ''}`
      navigate(withReturnTo(`/domains/${pkg}/${resource}/${record.id}`, origin))
    },
    [location.pathname, location.search, navigate, pkg, resource],
  )

  const onDelete = useCallback(
    async (record) => {
      const label =
        record?.[nameField] || record?.name || t('view.untitled', { defaultValue: 'this record' })
      if (!window.confirm(t('actions.confirmDelete', { label }))) return
      try {
        await domainsApi.remove(pkg, resource, record.id)
        onInfoRef.current?.(
          t('toast.namedDeleted', {
            name: label,
            defaultValue: `Deleted ${label}`,
          }),
        )
        await reload()
      } catch (err) {
        onErrorRef.current?.(err.message || String(err))
      }
    },
    [nameField, pkg, reload, resource, t],
  )

  const reset = useCallback(() => {
    setDirty(false)
    setFormKey((k) => k + 1)
  }, [])

  const handleCreated = useCallback(
    async (created) => {
      setDirty(false)
      setFormKey((k) => k + 1)
      onInfoRef.current?.(
        t('toast.namedCreated', {
          name: created?.[nameField] || created?.name || resource,
          defaultValue: `Created ${created?.[nameField] || created?.name || resource}`,
        }),
      )
      await reload()
      onCreatedRef.current?.(created)
    },
    [nameField, reload, resource, t],
  )

  const secondaryOf = secondaryOfProp || ((row) => {
    if (row?.description) return row.description
    if (row?.rail) return row.rail
    if (row?.status) return row.status
    return '—'
  })
  const primaryText = primaryOf || ((row) => row.name || '—')
  const nameHeader = primaryLabel || t('wb.name', { defaultValue: 'Name' })
  const detailHeader = secondaryLabel || t('wb.description', { defaultValue: 'Description' })

  const list = (
    <>
      {loading && <p className="muted">{t('actions.loading', { defaultValue: 'Loading…' })}</p>}
      <ResponsiveDataList
        items={items}
        empty={empty}
        loading={loading}
        selectedKey={onSelect ? selectedId : undefined}
        onSelect={(row) => {
          if (onSelect) onSelect(row)
          else openView?.(pkg, resource, row)
        }}
        fields={[
          { id: 'name', primary: true, render: (row) => primaryText(row) },
          { id: 'detail', secondary: true, render: (row) => secondaryOf(row) },
        ]}
        actions={(row) => (
          <RowActionSlots
            view={
              <button
                type="button"
                className={ROW_ACTION_CLASS}
                title={t('view.open')}
                aria-label={t('view.open')}
                onClick={(e) => {
                  e.stopPropagation()
                  openView?.(pkg, resource, row)
                }}
              >
                <Eye size={14} />
              </button>
            }
            edit={
              <button
                type="button"
                className={ROW_ACTION_CLASS}
                title={t('actions.edit')}
                aria-label={t('actions.edit')}
                onClick={(e) => {
                  e.stopPropagation()
                  onEdit(row)
                }}
              >
                <Pencil size={14} />
              </button>
            }
            delete={
              showDelete ? (
                <button
                  type="button"
                  className={ROW_ACTION_CLASS}
                  title={t('actions.delete')}
                  aria-label={t('actions.delete')}
                  onClick={(e) => {
                    e.stopPropagation()
                    onDelete(row)
                  }}
                >
                  <Trash2 size={14} />
                </button>
              ) : null
            }
          />
        )}
      >
        <div className="table-wrap">
          <table className="data">
            <thead>
              <tr>
                <ListSortHeader
                  field={sortField}
                  label={nameHeader}
                  sort={sort}
                  order={order}
                  defaultSort={sortField}
                  defaultOrder="asc"
                  onSortChange={onSortChange}
                />
                <th>{detailHeader}</th>
                <th>{t('wb.action', { defaultValue: 'Action' })}</th>
              </tr>
            </thead>
            <tbody>
              {!loading && items.length === 0 && (
                <tr>
                  <td colSpan={3} className="muted">
                    {empty}
                  </td>
                </tr>
              )}
              {items.map((row) => {
                const selected = onSelect && String(row.id) === String(selectedId ?? '')
                return (
                  <tr
                    key={row.id}
                    data-selected={selected ? 'true' : undefined}
                    className={selected ? 'row-selected' : 'row-click'}
                    onClick={() => {
                      if (onSelect) onSelect(row)
                      else openView?.(pkg, resource, row)
                    }}
                  >
                    <td>{primaryText(row)}</td>
                    <td className="muted">{secondaryOf(row)}</td>
                    <td style={{ whiteSpace: 'nowrap' }} onClick={(e) => e.stopPropagation()}>
                      <RowActionSlots
                        view={
                          <button
                            type="button"
                            className={ROW_ACTION_CLASS}
                            title={t('view.open')}
                            aria-label={t('view.open')}
                            onClick={() => openView?.(pkg, resource, row)}
                          >
                            <Eye size={14} />
                          </button>
                        }
                        edit={
                          <button
                            type="button"
                            className={ROW_ACTION_CLASS}
                            title={t('actions.edit')}
                            aria-label={t('actions.edit')}
                            onClick={() => onEdit(row)}
                          >
                            <Pencil size={14} />
                          </button>
                        }
                        delete={
                          showDelete ? (
                            <button
                              type="button"
                              className={ROW_ACTION_CLASS}
                              title={t('actions.delete')}
                              aria-label={t('actions.delete')}
                              onClick={() => onDelete(row)}
                            >
                              <Trash2 size={14} />
                            </button>
                          ) : null
                        }
                      />
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        </div>
      </ResponsiveDataList>
      <ListPager
        total={page.total}
        max={page.max}
        offset={page.offset}
        disabled={loading}
        onOffset={(o) => setPage((pg) => ({ ...pg, offset: o }))}
        onMax={(m) => setPage((pg) => ({ ...pg, max: m, offset: 0 }))}
      />
    </>
  )

  const createPanel = (
    <GoldDomainCreateForm
      key={formKey}
      pkg={pkg}
      resource={resource}
      onDirtyChange={onDirtyChange}
      onCreated={handleCreated}
      onError={onError}
      existingNames={items.map((row) => row[nameField]).filter(Boolean)}
      nameField={nameField}
      hiddenFields={hiddenFields}
      defaults={defaults}
    />
  )

  return {
    list,
    createPanel,
    dirty,
    reset,
    items,
    itemIds: items.map((row) => row.id),
    loading,
  }
}
