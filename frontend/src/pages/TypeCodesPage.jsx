// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { useTranslation } from 'react-i18next'
import { catalogApi } from '../api/client'

/** Company type codes, grouped by the dropdown they feed. */
export default function TypeCodesPage() {
  const { t } = useTranslation('common')
  const [families, setFamilies] = useState([])
  const [error, setError] = useState(null)
  const [drafts, setDrafts] = useState({})

  const load = () => {
    catalogApi
      .catalog()
      .then((res) => setFamilies(Array.isArray(res?.families) ? res.families : []))
      .catch((e) => setError(e.message || String(e)))
  }

  useEffect(() => {
    load()
  }, [])

  const onAdd = async (family, event) => {
    event.preventDefault()
    const draft = drafts[family] || {}
    setError(null)
    try {
      await catalogApi.add({ family, code: draft.code, name: draft.name })
      setDrafts((prev) => ({ ...prev, [family]: { code: '', name: '' } }))
      load()
    } catch (e) {
      setError(e.message || String(e))
    }
  }

  const onToggle = async (row) => {
    setError(null)
    try {
      await catalogApi.setEnabled(row.id, !row.enabled)
      load()
    } catch (e) {
      setError(e.message || String(e))
    }
  }

  const onDelete = async (row) => {
    setError(null)
    try {
      await catalogApi.remove(row.id)
      load()
    } catch (e) {
      setError(e.message || String(e))
    }
  }

  return (
    <div>
      <p className="muted">
        <Link to="/system/catalogs">{t('pages.catalogs.title', { defaultValue: 'Admin catalogs' })}</Link>
      </p>
      <h1 className="page-title">{t('typeCodes.title', { defaultValue: 'Type codes' })}</h1>
      <p className="page-sub">
        {t('typeCodes.subtitle', {
          defaultValue:
            'These codes fill the Gold kind lists. Turn one off to hide it from new records. Delete it only when no record still uses it.',
        })}
      </p>
      {error ? <div className="banner-error">{error}</div> : null}
      {families.map((family) => (
        <section key={family.id} className="card" style={{ marginTop: 12 }}>
          <h2>{family.label}</h2>
          <table className="data">
            <tbody>
              {(family.codes || []).map((row) => (
                <tr key={row.id}>
                  <td className="mono">{row.code}</td>
                  <td>{row.name}</td>
                  <td>
                    <button type="button" className="btn" onClick={() => onToggle(row)}>
                      {row.enabled
                        ? t('typeCodes.hide', { defaultValue: 'Hide' })
                        : t('typeCodes.show', { defaultValue: 'Show' })}
                    </button>
                    <button type="button" className="btn" onClick={() => onDelete(row)}>
                      {t('actions.delete', { defaultValue: 'Delete' })}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <form className="form-row-2" onSubmit={(event) => onAdd(family.id, event)} style={{ marginTop: 8 }}>
            <input
              placeholder={t('typeCodes.code', { defaultValue: 'CODE' })}
              value={drafts[family.id]?.code || ''}
              onChange={(e) =>
                setDrafts((prev) => ({ ...prev, [family.id]: { ...prev[family.id], code: e.target.value } }))
              }
            />
            <input
              placeholder={t('typeCodes.name', { defaultValue: 'Name' })}
              value={drafts[family.id]?.name || ''}
              onChange={(e) =>
                setDrafts((prev) => ({ ...prev, [family.id]: { ...prev[family.id], name: e.target.value } }))
              }
            />
            <button type="submit" className="btn">
              {t('typeCodes.add', { defaultValue: 'Add code' })}
            </button>
          </form>
        </section>
      ))}
    </div>
  )
}
