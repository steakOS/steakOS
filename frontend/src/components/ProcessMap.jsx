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

import { useCallback, useEffect, useId, useMemo, useRef, useState } from 'react'
import { useTranslation } from 'react-i18next'
import mermaid from 'mermaid'
import { capabilityApi } from '../api/client'

let mermaidReady = false
function ensureMermaid() {
  if (mermaidReady) return
  mermaid.initialize({
    startOnLoad: false,
    securityLevel: 'strict',
    theme: 'neutral',
    flowchart: { curve: 'basis', htmlLabels: false, padding: 12 },
  })
  mermaidReady = true
}

function escapeMermaidLabel(text) {
  return String(text ?? '')
    .replace(/&/g, 'and')
    .replace(/"/g, "'")
    .replace(/[#<>]/g, ' ')
    .replace(/[[\]{}]/g, ' ')
    .replace(/\n/g, ' ')
    .trim()
}

function nodeIdFor(code, used) {
  let id = String(code ?? '').replace(/[^A-Za-z0-9_]/g, '_')
  if (!/^[A-Za-z_]/.test(id)) id = `P_${id}`
  if (!id) id = 'P'
  let unique = id
  let n = 2
  while (used.has(unique)) {
    unique = `${id}_${n}`
    n += 1
  }
  used.add(unique)
  return unique
}

/**
 * One flowchart: a subgraph per family, solid depends, dotted related.
 * Implemented and planned are named in the label; yours uses the quieter class.
 */
function buildProcessMapDiagram(groups = [], links = [], textFor) {
  const lines = [
    'flowchart LR',
    '  classDef implemented fill:#d8efe6,stroke:#1f4d3a,color:#1f4d3a',
    '  classDef planned fill:#f5f5f4,stroke:#a8a29e,color:#78716c',
  ]
  const idByCode = new Map()
  const used = new Set()
  ;(groups || []).forEach((group, gi) => {
    const processes = group?.processes || []
    if (!processes.length) return
    lines.push(`  subgraph g${gi}["${escapeMermaidLabel(group.name)}"]`)
    lines.push('    direction LR')
    processes.forEach((p) => {
      const id = nodeIdFor(p.code, used)
      idByCode.set(p.code, id)
      const klass = p.coverage === 'implemented' ? 'implemented' : 'planned'
      lines.push(`    ${id}["${textFor(p)}"]:::${klass}`)
    })
    lines.push('  end')
  })
  ;(links || []).forEach((link) => {
    const from = idByCode.get(link.from)
    const to = idByCode.get(link.to)
    if (!from || !to || from === to) return
    if (link.kind === 'related') lines.push(`  ${from} -.-> ${to}`)
    else lines.push(`  ${from} --> ${to}`)
  })
  return { text: lines.join('\n'), idByCode }
}

function codeFromNodeId(idAttr, idByCode) {
  if (!idAttr) return null
  const entries = [...idByCode.entries()].sort((a, b) => b[1].length - a[1].length)
  for (const [code, id] of entries) {
    if (idAttr.includes(id)) return code
  }
  return null
}

const MAP_NOTE =
  '{{implemented}} of {{total}} catalogue processes are implemented. The rest are planned. This is not a 99% claim.'

/**
 * Catalogue map for the Capability processes tab.
 * Click a node, or a button under the diagram, to select that process.
 */
export default function ProcessMap({ onSelectCode, selectedCode = '' }) {
  const { t } = useTranslation('processes')
  const reactId = useId().replace(/:/g, '')
  const hostRef = useRef(null)
  const onSelectRef = useRef(onSelectCode)
  onSelectRef.current = onSelectCode
  const [map, setMap] = useState(null)
  const [loadError, setLoadError] = useState(null)
  const [renderError, setRenderError] = useState(null)

  useEffect(() => {
    let cancelled = false
    capabilityApi.processes
      .map()
      .then((data) => {
        if (!cancelled) setMap(data || null)
      })
      .catch((e) => {
        if (!cancelled) setLoadError(e?.message || String(e))
      })
    return () => {
      cancelled = true
    }
  }, [])

  const groups = map?.groups
  const flat = useMemo(() => (groups || []).flatMap((g) => g.processes || []), [groups])

  const coverageLabel = useCallback(
    (coverage) => {
      if (coverage === 'implemented') return t('ui.implemented', { defaultValue: 'Implemented' })
      if (coverage === 'yours') return t('ui.yours', { defaultValue: 'Yours' })
      return t('ui.planned', { defaultValue: 'Planned' })
    },
    [t],
  )

  const displayName = useCallback(
    (p) =>
      t(`catalogue.${p.code}.name`, {
        defaultValue: p.name || p.code,
      }),
    [t],
  )

  const shortName = useCallback(
    (p) =>
      t(`labels.${p.code}`, {
        defaultValue: displayName(p),
      }),
    [displayName, t],
  )

  const diagram = useMemo(() => {
    const groupList = groups || []
    if (!groupList.some((g) => g.processes?.length)) return { text: '', idByCode: new Map() }
    return buildProcessMapDiagram(groupList, map?.links || [], (p) => {
      const name = escapeMermaidLabel(displayName(p))
      const owner = escapeMermaidLabel(p.owner || '')
      const state = escapeMermaidLabel(coverageLabel(p.coverage))
      return [name, owner, state].filter(Boolean).join('\\n')
    })
  }, [coverageLabel, displayName, groups, map])

  useEffect(() => {
    let cancelled = false
    const cleanups = []
    const run = async () => {
      if (!hostRef.current || !diagram.text) return
      setRenderError(null)
      try {
        ensureMermaid()
        const id = `pmap-${reactId}-${Date.now()}`
        const { svg } = await mermaid.render(id, diagram.text)
        if (cancelled || !hostRef.current) return
        hostRef.current.innerHTML = svg
        const nodes = hostRef.current.querySelectorAll('g.node')
        nodes.forEach((node) => {
          const code = codeFromNodeId(node.id || '', diagram.idByCode)
          if (!code) return
          node.setAttribute('tabindex', '0')
          node.style.cursor = 'pointer'
          node.setAttribute('role', 'button')
          const onClick = (e) => {
            e.preventDefault()
            e.stopPropagation()
            onSelectRef.current?.(code)
          }
          const onKey = (e) => {
            if (e.key === 'Enter' || e.key === ' ') {
              e.preventDefault()
              onSelectRef.current?.(code)
            }
          }
          node.addEventListener('click', onClick)
          node.addEventListener('keydown', onKey)
          cleanups.push(() => {
            node.removeEventListener('click', onClick)
            node.removeEventListener('keydown', onKey)
          })
        })
      } catch (e) {
        if (!cancelled) {
          setRenderError(e?.message || t('ui.renderError'))
          if (hostRef.current) hostRef.current.innerHTML = ''
        }
      }
    }
    run()
    return () => {
      cancelled = true
      cleanups.forEach((c) => c())
    }
  }, [diagram, reactId, t])

  const title = t('ui.mapTitle', { defaultValue: 'Catalogue map' })

  return (
    <section aria-label={title} style={{ marginBottom: '0.5rem' }}>
      <h2 className="section-label" style={{ marginTop: 0 }}>
        {title}
      </h2>
      {map ? (
        <p className="muted" style={{ marginTop: 0 }}>
          {t('ui.mapNote', {
            implemented: map.implemented ?? 0,
            total: map.total ?? 0,
            defaultValue: MAP_NOTE,
          })}
        </p>
      ) : null}
      <div className="toolbar">
        <span className="muted" style={{ display: 'inline-flex', alignItems: 'center', gap: 8 }}>
          <span
            aria-hidden="true"
            style={{ display: 'inline-block', width: 28, borderTop: '2px solid currentColor' }}
          />
          {t('ui.dependsOn', { defaultValue: 'Depends on' })}
        </span>
        <span className="muted" style={{ display: 'inline-flex', alignItems: 'center', gap: 8 }}>
          <span
            aria-hidden="true"
            style={{ display: 'inline-block', width: 28, borderTop: '2px dotted currentColor' }}
          />
          {t('ui.related', { defaultValue: 'Related' })}
        </span>
      </div>
      {loadError ? <p className="muted">{loadError}</p> : null}
      {map && !flat.length ? (
        <p className="muted">{t('ui.mapEmpty', { defaultValue: 'No catalogue processes to show.' })}</p>
      ) : (
        <div className="process-mermaid-render" ref={hostRef} aria-label={title} />
      )}
      {renderError ? <p className="muted">{renderError}</p> : null}
      {flat.length ? (
        <div className="toolbar">
          {flat.map((p) => (
            <button
              key={p.code}
              type="button"
              className="btn btn-ghost"
              aria-pressed={selectedCode === p.code}
              onClick={() => onSelectCode?.(p.code)}
            >
              {shortName(p)} · {coverageLabel(p.coverage)}
            </button>
          ))}
        </div>
      ) : null}
    </section>
  )
}
