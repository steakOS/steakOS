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

import { useEffect, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import {
  COUNTRIES,
  countryByCode,
  countryForLocaleCode,
  readStoredCountryCode,
  writeStoredCountryCode,
} from '../config/countries'
import i18n, { languageFromLocale, normalizeLocaleCode, writeStoredLocale } from '../i18n'

/** Five-point star in the flag viewBox. */
function star(cx, cy, outer, inner) {
  const pts = []
  for (let i = 0; i < 10; i += 1) {
    const r = i % 2 === 0 ? outer : inner
    const a = -Math.PI / 2 + i * (Math.PI / 5)
    pts.push(`${(cx + Math.cos(a) * r).toFixed(2)},${(cy + Math.sin(a) * r).toFixed(2)}`)
  }
  return pts.join(' ')
}

const FLAG = {
  width: 22,
  height: 15,
  viewBox: '0 0 24 16',
  'aria-hidden': true,
  focusable: 'false',
  className: 'country-flag',
  overflow: 'hidden',
}

/** Inline stripes / circles so flags render where emoji fonts are missing. */
function Flag({ code }) {
  switch (code) {
    case 'DE':
      return (
        <svg {...FLAG}>
          <rect width="24" height="5.333" fill="#000" />
          <rect y="5.333" width="24" height="5.334" fill="#DD0000" />
          <rect y="10.667" width="24" height="5.333" fill="#FFCE00" />
        </svg>
      )
    case 'AT':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#ED2939" />
          <rect y="5.333" width="24" height="5.334" fill="#fff" />
        </svg>
      )
    case 'CH':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#DA291C" />
          <rect x="10.2" y="3.2" width="3.6" height="9.6" fill="#fff" />
          <rect x="7.2" y="6.2" width="9.6" height="3.6" fill="#fff" />
        </svg>
      )
    case 'US':
      return (
        <svg {...FLAG}>
          {Array.from({ length: 7 }, (_, i) => (
            <rect
              key={i}
              y={(16 / 7) * i}
              width="24"
              height={16 / 7 + 0.08}
              fill={i % 2 ? '#fff' : '#B22234'}
            />
          ))}
          <rect width="10" height={(16 / 7) * 4} fill="#3C3B6E" />
        </svg>
      )
    case 'GB':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#012169" />
          <path d="M0,0 L24,16 M24,0 L0,16" stroke="#fff" strokeWidth="3.2" />
          <path d="M0,0 L24,16 M24,0 L0,16" stroke="#C8102E" strokeWidth="1.5" />
          <path d="M12,0 V16 M0,8 H24" stroke="#fff" strokeWidth="5.2" />
          <path d="M12,0 V16 M0,8 H24" stroke="#C8102E" strokeWidth="3" />
        </svg>
      )
    case 'CA':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#fff" />
          <rect width="6" height="16" fill="#FF0000" />
          <rect x="18" width="6" height="16" fill="#FF0000" />
          <circle cx="12" cy="8" r="2.4" fill="#FF0000" />
        </svg>
      )
    case 'AU':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#012169" />
          <path d="M0,0 L12,8 M12,0 L0,8" stroke="#fff" strokeWidth="1.6" />
          <path d="M6,0 V8 M0,4 H12" stroke="#fff" strokeWidth="2.6" />
          <path d="M6,0 V8 M0,4 H12" stroke="#C8102E" strokeWidth="1.3" />
          <circle cx="5.2" cy="12.2" r="1.15" fill="#fff" />
          <circle cx="17.2" cy="3.3" r="0.7" fill="#fff" />
          <circle cx="19.6" cy="6.4" r="0.7" fill="#fff" />
          <circle cx="18.7" cy="10.2" r="0.7" fill="#fff" />
          <circle cx="16.2" cy="12.5" r="0.55" fill="#fff" />
          <circle cx="20.8" cy="12.2" r="0.7" fill="#fff" />
        </svg>
      )
    case 'NZ':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#012169" />
          <path d="M0,0 L10,6.5 M10,0 L0,6.5" stroke="#fff" strokeWidth="1.4" />
          <path d="M5,0 V6.5 M0,3.25 H10" stroke="#fff" strokeWidth="2.2" />
          <path d="M5,0 V6.5 M0,3.25 H10" stroke="#C8102E" strokeWidth="1.1" />
          <circle cx="16" cy="4.2" r="1.15" fill="#fff" />
          <circle cx="16" cy="4.2" r="0.7" fill="#C8102E" />
          <circle cx="19.4" cy="7.2" r="1.15" fill="#fff" />
          <circle cx="19.4" cy="7.2" r="0.7" fill="#C8102E" />
          <circle cx="17.2" cy="11.2" r="1.15" fill="#fff" />
          <circle cx="17.2" cy="11.2" r="0.7" fill="#C8102E" />
          <circle cx="20.6" cy="12.6" r="0.85" fill="#fff" />
          <circle cx="20.6" cy="12.6" r="0.5" fill="#C8102E" />
        </svg>
      )
    case 'IE':
      return (
        <svg {...FLAG}>
          <rect width="8" height="16" fill="#169B62" />
          <rect x="8" width="8" height="16" fill="#fff" />
          <rect x="16" width="8" height="16" fill="#FF883E" />
        </svg>
      )
    case 'NG':
      return (
        <svg {...FLAG}>
          <rect width="8" height="16" fill="#008751" />
          <rect x="8" width="8" height="16" fill="#fff" />
          <rect x="16" width="8" height="16" fill="#008751" />
        </svg>
      )
    case 'SG':
      return (
        <svg {...FLAG}>
          <rect width="24" height="8" fill="#EF3340" />
          <rect y="8" width="24" height="8" fill="#fff" />
          <circle cx="5.3" cy="4" r="2.15" fill="#fff" />
          <circle cx="6.25" cy="4" r="1.7" fill="#EF3340" />
        </svg>
      )
    case 'ES':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#AA151B" />
          <rect y="4" width="24" height="8" fill="#F1BF00" />
        </svg>
      )
    case 'MX':
      return (
        <svg {...FLAG}>
          <rect width="8" height="16" fill="#006847" />
          <rect x="8" width="8" height="16" fill="#fff" />
          <rect x="16" width="8" height="16" fill="#CE1126" />
          <circle cx="12" cy="8" r="1.5" fill="#8C6A2F" />
        </svg>
      )
    case 'AR':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#74ACDF" />
          <rect y="5.333" width="24" height="5.334" fill="#fff" />
          <circle cx="12" cy="8" r="1.6" fill="#F6B40E" />
        </svg>
      )
    case 'CO':
      return (
        <svg {...FLAG}>
          <rect width="24" height="8" fill="#FCD116" />
          <rect y="8" width="24" height="4" fill="#003893" />
          <rect y="12" width="24" height="4" fill="#CE1126" />
        </svg>
      )
    case 'CL':
      return (
        <svg {...FLAG}>
          <rect width="24" height="8" fill="#fff" />
          <rect y="8" width="24" height="8" fill="#D52B1E" />
          <rect width="8" height="8" fill="#0039A6" />
          <polygon points={star(4, 4, 2.05, 0.85)} fill="#fff" />
        </svg>
      )
    case 'SV':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#0F47AF" />
          <rect y="5.2" width="24" height="5.6" fill="#fff" />
          <circle cx="12" cy="8" r="1.7" fill="#F7C31A" />
        </svg>
      )
    case 'BR':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#009B3A" />
          <polygon points="12,1.4 21.5,8 12,14.6 2.5,8" fill="#FEDD00" />
          <circle cx="12" cy="8" r="3.1" fill="#002776" />
        </svg>
      )
    case 'PT':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#FF0000" />
          <rect width="9.6" height="16" fill="#006600" />
          <circle cx="9.6" cy="8" r="2.5" fill="#FFCC00" />
        </svg>
      )
    case 'IN':
      return (
        <svg {...FLAG}>
          <rect width="24" height="5.333" fill="#FF9933" />
          <rect y="5.333" width="24" height="5.334" fill="#fff" />
          <rect y="10.667" width="24" height="5.333" fill="#138808" />
          <circle cx="12" cy="8" r="1.7" fill="none" stroke="#000080" strokeWidth="0.5" />
        </svg>
      )
    case 'VN':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#DA251D" />
          <polygon points={star(12, 8, 4, 1.65)} fill="#FFCD00" />
        </svg>
      )
    case 'JP':
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#fff" />
          <circle cx="12" cy="8" r="4.2" fill="#BC002D" />
        </svg>
      )
    default:
      return (
        <svg {...FLAG}>
          <rect width="24" height="16" fill="#e7e5e4" />
        </svg>
      )
  }
}

/**
 * Top-bar country flag. A stored locale is not rewritten until a flag is chosen.
 * With no steakos.ui.country entry, the flag is derived from the current locale
 * (else the United States).
 */
export default function CountryFlagSwitch({ localeCode, onLocaleChange }) {
  const { t } = useTranslation('common')
  const rootRef = useRef(null)
  const [open, setOpen] = useState(false)
  const [chosenCode, setChosenCode] = useState(() => readStoredCountryCode())

  const selected =
    countryByCode(chosenCode) ||
    countryForLocaleCode(normalizeLocaleCode(localeCode)) ||
    countryByCode('US')

  const nameOf = (row) =>
    t(`countryNames.${row.countryCode}`, { defaultValue: row.name })

  useEffect(() => {
    if (!open) return undefined
    const onDoc = (e) => {
      if (rootRef.current && !rootRef.current.contains(e.target)) setOpen(false)
    }
    const onKey = (e) => {
      if (e.key !== 'Escape') return
      e.stopPropagation()
      setOpen(false)
    }
    document.addEventListener('mousedown', onDoc)
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('mousedown', onDoc)
      document.removeEventListener('keydown', onKey)
    }
  }, [open])

  const choose = async (row) => {
    writeStoredCountryCode(row.countryCode)
    setChosenCode(row.countryCode)
    setOpen(false)
    // Country choice sets the language only. It must not change company currency.
    writeStoredLocale(row.localeCode)
    const lang = languageFromLocale(row.localeCode)
    document.documentElement.lang = lang
    await i18n.changeLanguage(lang)
    if (onLocaleChange) await onLocaleChange(row.localeCode)
  }

  const selectedName = nameOf(selected)

  return (
    <div className="list-export-menu country-flag-switch" ref={rootRef}>
      <button
        type="button"
        className="btn btn-ghost"
        aria-label={selectedName}
        title={selectedName}
        aria-haspopup="menu"
        aria-expanded={open}
        onClick={() => setOpen((v) => !v)}
      >
        <Flag code={selected.countryCode} />
      </button>
      {open && (
        <div
          className="list-export-menu-panel country-flag-menu"
          role="menu"
          aria-label={t('countryMenu.choose', { defaultValue: 'Choose country' })}
        >
          {COUNTRIES.map((row) => {
            const current = row.countryCode === selected.countryCode
            return (
              <button
                key={row.countryCode}
                type="button"
                role="menuitemradio"
                aria-checked={current}
                className={`list-export-menu-item country-flag-row${current ? ' is-current' : ''}`}
                onClick={() => {
                  void choose(row)
                }}
              >
                <Flag code={row.countryCode} />
                <span>{nameOf(row)}</span>
              </button>
            )
          })}
        </div>
      )}
    </div>
  )
}
