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

import { useEffect, useId, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { DESK_LABEL } from '../config/deskCatalog'

/**
 * One desk row for the wizard and Settings.
 * The info control sits outside the checkbox label so opening it does not toggle the desk.
 */
export default function DeskChoice({ code, locked = false, checked = false, onChange }) {
  const { t } = useTranslation('setup')
  const name = t(`families.desk.${code}`, { defaultValue: DESK_LABEL[code] || code })

  return (
    <div className="desk-choice">
      {locked ? (
        <span className="desk-choice-name">
          {name}
          <span className="badge badge-muted">{t('families.locked', { defaultValue: 'Always on' })}</span>
        </span>
      ) : (
        <label className="setup-check">
          <input
            type="checkbox"
            checked={checked}
            onChange={(e) => onChange?.(e.target.checked)}
          />
          {name}
        </label>
      )}
      <DeskInfo code={code} name={name} />
    </div>
  )
}

function DeskInfo({ code, name }) {
  const { t } = useTranslation('setup')
  const [open, setOpen] = useState(false)
  const tipId = useId()
  const buttonRef = useRef(null)
  const closeRef = useRef(null)
  const goodFor = t(`families.deskInfo.${code}.goodFor`)
  const who = t(`families.deskInfo.${code}.who`)
  const about = t('families.deskInfo.about', { name, defaultValue: 'About {{name}}' })

  useEffect(() => {
    if (!open) return undefined
    closeRef.current?.focus()
    const onKey = (event) => {
      if (event.key === 'Escape') {
        event.preventDefault()
        setOpen(false)
        buttonRef.current?.focus()
      }
    }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [open])

  return (
    <>
      <button
        ref={buttonRef}
        type="button"
        className="desk-info"
        aria-describedby={tipId}
        aria-haspopup="dialog"
        aria-expanded={open}
        onClick={() => setOpen(true)}
      >
        {t('families.deskInfo.pill', { defaultValue: 'Info' })}
        <span className="desk-info-tip" id={tipId} role="tooltip">
          <strong>{t('families.deskInfo.goodForLabel', { defaultValue: 'Good for' })}.</strong> {goodFor}{' '}
          <strong>{t('families.deskInfo.whoLabel', { defaultValue: 'Who it is for' })}.</strong> {who}
        </span>
      </button>
      {open && (
        <div
          className="desk-info-overlay"
          role="presentation"
          onClick={(event) => {
            if (event.target === event.currentTarget) {
              setOpen(false)
              buttonRef.current?.focus()
            }
          }}
        >
          <div className="desk-info-dialog card" role="dialog" aria-modal="true" aria-label={about}>
            <div className="desk-info-dialog-head">
              <h2>{name}</h2>
              <button
                ref={closeRef}
                type="button"
                className="btn btn-ghost"
                onClick={() => {
                  setOpen(false)
                  buttonRef.current?.focus()
                }}
              >
                {t('families.deskInfo.close', { defaultValue: 'Close' })}
              </button>
            </div>
            <p>
              <strong>{t('families.deskInfo.goodForLabel', { defaultValue: 'Good for' })}.</strong> {goodFor}
            </p>
            <p>
              <strong>{t('families.deskInfo.whoLabel', { defaultValue: 'Who it is for' })}.</strong> {who}
            </p>
          </div>
        </div>
      )}
    </>
  )
}
