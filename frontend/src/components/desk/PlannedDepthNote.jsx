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

import { useEffect, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { meApi } from '../../api/client'

/**
 * GS-18 disclosure. Names Pro depth that is planned and not on this desk.
 * Copy lives at `${deskKey}.plannedDepth` in desks.json.
 * Shown only when /api/me showRoadmapNotes is strictly true (Grails development).
 */
export default function PlannedDepthNote({ deskKey, itemKeys }) {
  const { t } = useTranslation('desks')
  const [show, setShow] = useState(false)

  useEffect(() => {
    let cancelled = false
    meApi
      .get()
      .then((me) => {
        if (cancelled) return
        setShow(me?.showRoadmapNotes === true)
      })
      .catch(() => {
        if (!cancelled) setShow(false)
      })
    return () => {
      cancelled = true
    }
  }, [])

  if (show !== true) return null

  return (
    <div className="muted" style={{ fontSize: '0.85rem', marginTop: 0, marginBottom: '1rem' }}>
      <p style={{ marginTop: 0, marginBottom: '0.35rem' }}>
        <strong>{t(`${deskKey}.plannedDepth.title`)}</strong>
      </p>
      {itemKeys.map((key) => (
        <p key={key} style={{ margin: '0.15rem 0' }}>
          {t(`${deskKey}.plannedDepth.${key}`)}
        </p>
      ))}
    </div>
  )
}
