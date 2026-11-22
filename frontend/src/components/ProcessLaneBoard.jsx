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

import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import { capabilityApi, meApi } from '../api/client'
import {
  LANE_ORDER,
  crossLanePairs,
  laneForCode,
  processOnDeskStrip,
  sortLaneProcesses,
} from '../config/processLanes'

const LANE_TITLE = {
  operational: 'ui.laneOperational',
  tactical: 'ui.laneTactical',
  strategic: 'ui.laneStrategic',
}

const LANE_TITLE_DEFAULT = {
  operational: 'Operational',
  tactical: 'Tactical',
  strategic: 'Strategic',
}

function kindClass(kind) {
  const slug = String(kind || 'HUMAN').toLowerCase()
  if (slug === 'system' || slug === 'human' || slug === 'agentic' || slug === 'other') {
    return `badge badge-kind-${slug}`
  }
  return 'badge badge-kind-other'
}

function cssEscape(value) {
  if (typeof CSS !== 'undefined' && typeof CSS.escape === 'function') return CSS.escape(value)
  return String(value).replace(/[^A-Za-z0-9_-]/g, '\\$&')
}

/**
 * Three stacked lanes of the processes the company has.
 * A dotted line joins a tactical or strategic card to an operational card
 * only when the process map already has that related or depends pair.
 */
export default function ProcessLaneBoard({
  processes = [],
  ready = true,
  selectedCode = '',
  selectedId = null,
  onSelect,
}) {
  const { t, i18n } = useTranslation('processes')
  const rootRef = useRef(null)
  const [enabledDesks, setEnabledDesks] = useState(undefined)
  const [pairs, setPairs] = useState([])
  const [segments, setSegments] = useState([])

  useEffect(() => {
    let cancelled = false
    meApi
      .get()
      .then((me) => {
        if (cancelled) return
        setEnabledDesks(Array.isArray(me?.enabledDesks) ? me.enabledDesks : null)
      })
      .catch(() => {
        if (!cancelled) setEnabledDesks(null)
      })
    capabilityApi.processes
      .map()
      .then((data) => {
        if (!cancelled) setPairs(crossLanePairs(data?.links))
      })
      .catch(() => {
        if (!cancelled) setPairs([])
      })
    return () => {
      cancelled = true
    }
  }, [])

  const settled = ready && enabledDesks !== undefined

  const grouped = useMemo(() => {
    const buckets = { operational: [], tactical: [], strategic: [] }
    if (!settled) return buckets
    ;(processes || []).forEach((process) => {
      if (!processOnDeskStrip(process?.processCode, enabledDesks)) return
      buckets[laneForCode(process?.processCode)].push(process)
    })
    LANE_ORDER.forEach((lane) => {
      buckets[lane] = sortLaneProcesses(buckets[lane])
    })
    return buckets
  }, [enabledDesks, processes, settled])

  const nameFor = useCallback(
    (process) => {
      if (!process?.processCode) return process?.name || '—'
      return t(`catalogue.${process.processCode}.name`, {
        defaultValue: process.name || process.processCode,
      })
    },
    [t],
  )

  const measure = useCallback(() => {
    const root = rootRef.current
    if (!root) return
    const box = root.getBoundingClientRect()
    const next = []
    pairs.forEach((pair) => {
      const from = root.querySelector(`[data-lane-code="${cssEscape(pair.from)}"]`)
      const to = root.querySelector(`[data-lane-code="${cssEscape(pair.to)}"]`)
      if (!from || !to) return
      const a = from.getBoundingClientRect()
      const b = to.getBoundingClientRect()
      const upper = a.top <= b.top ? a : b
      const lower = a.top <= b.top ? b : a
      next.push({
        key: [pair.from, pair.to].sort().join(':'),
        x1: Math.round(upper.left + upper.width / 2 - box.left),
        y1: Math.round(upper.bottom - box.top),
        x2: Math.round(lower.left + lower.width / 2 - box.left),
        y2: Math.round(lower.top - box.top),
      })
    })
    setSegments((prev) => {
      if (
        prev.length === next.length &&
        prev.every(
          (segment, index) =>
            segment.x1 === next[index].x1 &&
            segment.y1 === next[index].y1 &&
            segment.x2 === next[index].x2 &&
            segment.y2 === next[index].y2,
        )
      ) {
        return prev
      }
      return next
    })
  }, [pairs])

  useLayoutEffect(() => {
    measure()
    const root = rootRef.current
    if (!root || typeof ResizeObserver === 'undefined') return undefined
    const observer = new ResizeObserver(() => measure())
    observer.observe(root)
    return () => observer.disconnect()
  }, [measure, grouped, i18n.language, settled])

  const help = t('ui.laneHelp', {
    defaultValue:
      'This board groups the processes the company has. It does not replace the chart of one process.',
  })

  return (
    <section aria-label={help} style={{ marginBottom: '1rem' }}>
      <p className="muted" style={{ marginTop: 0 }}>
        {help}
      </p>
      <div ref={rootRef} style={{ position: 'relative' }}>
        {LANE_ORDER.map((lane, index) => {
          const items = grouped[lane]
          const title = t(LANE_TITLE[lane], { defaultValue: LANE_TITLE_DEFAULT[lane] })
          return (
            <div key={lane}>
              <h2
                className="section-label"
                style={{
                  marginTop: index === 0 ? 0 : undefined,
                  position: 'relative',
                  zIndex: 1,
                  background: 'var(--steak-bg, #faf8f6)',
                }}
              >
                {title}
              </h2>
              {settled && items.length === 0 ? (
                <p className="muted" style={{ position: 'relative', zIndex: 1 }}>
                  {t('ui.laneEmpty', { defaultValue: 'This lane is empty.' })}
                </p>
              ) : null}
              {items.length > 0 ? (
                <div className="card-grid">
                  {items.map((process) => {
                    const pressed =
                      (selectedId != null && process.id === selectedId) ||
                      (!!selectedCode && process.processCode === selectedCode)
                    const kind = process.processKind || 'HUMAN'
                    return (
                      <button
                        key={process.id ?? process.processCode}
                        type="button"
                        className="card"
                        data-lane-code={process.processCode || undefined}
                        aria-pressed={pressed}
                        onClick={() => onSelect?.(process)}
                        style={{
                          textAlign: 'left',
                          cursor: 'pointer',
                          color: 'inherit',
                          font: 'inherit',
                          position: 'relative',
                          zIndex: 1,
                          background: pressed ? 'var(--surface-2, #f0f0f0)' : undefined,
                        }}
                      >
                        <span style={{ display: 'block' }}>{nameFor(process)}</span>
                        <span className={kindClass(kind)}>{kind}</span>
                      </button>
                    )
                  })}
                </div>
              ) : null}
            </div>
          )
        })}
        {segments.length > 0 ? (
          <svg
            className="muted"
            aria-hidden="true"
            style={{
              position: 'absolute',
              inset: 0,
              width: '100%',
              height: '100%',
              pointerEvents: 'none',
              overflow: 'visible',
            }}
          >
            {segments.map((segment) => (
              <line
                key={segment.key}
                x1={segment.x1}
                y1={segment.y1}
                x2={segment.x2}
                y2={segment.y2}
                stroke="currentColor"
                strokeWidth="2"
                strokeDasharray="1.5 6"
                strokeLinecap="round"
              />
            ))}
          </svg>
        ) : null}
      </div>
    </section>
  )
}
