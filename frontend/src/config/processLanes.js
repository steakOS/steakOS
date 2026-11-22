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

/**
 * Catalogue processCode → lane. Kind (SYSTEM, HUMAN, AGENTIC, OTHER) is not a lane.
 * Codes not listed here are tactical. Order inside each array is left to right.
 */

export const LANE_OPERATIONAL = 'operational'
export const LANE_TACTICAL = 'tactical'
export const LANE_STRATEGIC = 'strategic'

export const LANE_ORDER = [LANE_OPERATIONAL, LANE_TACTICAL, LANE_STRATEGIC]

const OPERATIONAL = [
  'SALES_QUOTE_TO_ORDER',
  'SALES_PRICE_LIST',
  'FIN_LEDGER',
  'FIN_INVOICE_SETTLE',
  'FIN_PAYABLE',
  'SCM_PO_FULFILL',
  'SCM_MAKE_TO_STOCK',
  'DEL_SERVICE_ORDER',
  'AS_INQUIRY',
  'AS_RMA',
]

const TACTICAL = [
  'CAP_PROJECT',
  'HR_CANDIDATE_HIRE',
  'DIG_IT_TICKET',
  'DIG_IT_CHANGE',
  'DEV_PROJECT_DELIVER',
  'AR_HITL_APPROVAL',
  'AST_ASSET_LIFECYCLE',
  'SALES_OPPORTUNITY',
]

const STRATEGIC = [
  'STR_COMPETITOR_WATCH',
  'STR_STRATEGY_ITEM',
  'GRC_RISK_TREAT',
  'GRC_COMPLIANCE_ITEM',
  'STK_PARTY_ENGAGE',
]

export const PROCESS_LANES = Object.freeze({
  ...Object.fromEntries(OPERATIONAL.map((code) => [code, LANE_OPERATIONAL])),
  ...Object.fromEntries(TACTICAL.map((code) => [code, LANE_TACTICAL])),
  ...Object.fromEntries(STRATEGIC.map((code) => [code, LANE_STRATEGIC])),
})

/** Desk strip code for a seeded catalogue process. Unlisted codes are not desk-gated. */
export const PROCESS_DESK = Object.freeze({
  SALES_QUOTE_TO_ORDER: 'sales',
  SALES_PRICE_LIST: 'sales',
  SALES_OPPORTUNITY: 'sales',
  FIN_LEDGER: 'finance',
  FIN_INVOICE_SETTLE: 'finance',
  FIN_PAYABLE: 'finance',
  SCM_PO_FULFILL: 'buyers',
  SCM_MAKE_TO_STOCK: 'production',
  DEL_SERVICE_ORDER: 'delivery',
  AS_INQUIRY: 'aftersales',
  AS_RMA: 'aftersales',
  HR_CANDIDATE_HIRE: 'human',
  CAP_PROJECT: 'capability',
  DIG_IT_TICKET: 'digital',
  DIG_IT_CHANGE: 'digital',
  DEV_PROJECT_DELIVER: 'development',
  AR_HITL_APPROVAL: 'agents',
  AST_ASSET_LIFECYCLE: 'asset',
  STR_COMPETITOR_WATCH: 'strategy',
  STR_STRATEGY_ITEM: 'strategy',
  GRC_RISK_TREAT: 'grrc',
  GRC_COMPLIANCE_ITEM: 'grrc',
  STK_PARTY_ENGAGE: 'stakeholder',
})

const LANE_INDEX = new Map()
OPERATIONAL.forEach((code, index) => LANE_INDEX.set(code, index))
TACTICAL.forEach((code, index) => LANE_INDEX.set(code, index))
STRATEGIC.forEach((code, index) => LANE_INDEX.set(code, index))

export function laneForCode(code) {
  if (!code) return LANE_TACTICAL
  return PROCESS_LANES[code] || LANE_TACTICAL
}

/** Catalogue membership. Not a live count of the company rows. */
export function catalogueLaneCounts() {
  const counts = { operational: 0, tactical: 0, strategic: 0 }
  Object.values(PROCESS_LANES).forEach((lane) => {
    counts[lane] += 1
  })
  return counts
}

/**
 * Hide a card when its desk is off. An unknown strip (null or empty) shows the catalogue.
 * Spine desks stay in the server list, so they still contribute cards.
 */
export function processOnDeskStrip(code, enabledDesks) {
  const desk = code ? PROCESS_DESK[code] : null
  if (!desk) return true
  if (!Array.isArray(enabledDesks) || enabledDesks.length === 0) return true
  return enabledDesks.includes(desk)
}

/**
 * Pairs that may take a dotted line: one end operational, the other tactical or strategic.
 * `links` are the process-map pairs already returned as related or depends. No new pairs.
 */
export function crossLanePairs(links = []) {
  const seen = new Set()
  const out = []
  ;(links || []).forEach((link) => {
    const kind = link?.kind
    if (kind !== 'related' && kind !== 'depends') return
    const from = String(link.from || '').trim()
    const to = String(link.to || '').trim()
    if (!from || !to || from === to) return
    const lanes = new Set([laneForCode(from), laneForCode(to)])
    if (!lanes.has(LANE_OPERATIONAL)) return
    if (!lanes.has(LANE_TACTICAL) && !lanes.has(LANE_STRATEGIC)) return
    const key = [from, to].sort().join('\0')
    if (seen.has(key)) return
    seen.add(key)
    out.push({ from, to })
  })
  return out
}

export function sortLaneProcesses(processes) {
  return [...(processes || [])].sort((a, b) => {
    const ia = LANE_INDEX.has(a?.processCode) ? LANE_INDEX.get(a.processCode) : 1000
    const ib = LANE_INDEX.has(b?.processCode) ? LANE_INDEX.get(b.processCode) : 1000
    if (ia !== ib) return ia - ib
    const byName = String(a?.name || a?.processCode || '').localeCompare(
      String(b?.name || b?.processCode || ''),
    )
    if (byName !== 0) return byName
    return (a?.id || 0) - (b?.id || 0)
  })
}
