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

/** Desk strip catalogue. Mirrors TemplateTiers desk lists. */

export const DESK_SPINE = {
  BRONZE: ['core', 'sales', 'finance', 'delivery'],
  SILVER: ['core', 'sales', 'finance', 'delivery', 'aftersales', 'human'],
  GOLD: ['core', 'sales', 'finance', 'delivery', 'aftersales', 'human', 'gtm', 'cpq', 'fixedassets', 'tax', 'advancedscm'],
}

export const DESK_OPTIONAL = {
  BRONZE: [
    'aftersales', 'human', 'buyers', 'production', 'quality', 'capability',
    'agents', 'digital', 'strategy', 'development', 'asset',
  ],
  SILVER: [
    'buyers', 'production', 'quality', 'capability', 'agents', 'digital',
    'strategy', 'development', 'asset', 'grrc', 'stakeholder', 'analytics',
  ],
  GOLD: [
    'buyers', 'production', 'quality', 'capability', 'agents', 'digital',
    'strategy', 'development', 'asset', 'grrc', 'stakeholder', 'analytics',
  ],
}

const DESK_FAMILY = {
  core: 'core',
  sales: 'sales',
  finance: 'finance',
  delivery: 'delivery',
  aftersales: 'aftersales',
  human: 'human',
  buyers: 'scm',
  production: 'scm',
  quality: 'capability',
  capability: 'capability',
  agents: 'agents',
  digital: 'digital',
  strategy: 'strategy',
  development: 'development',
  asset: 'asset',
  grrc: 'grrc',
  stakeholder: 'stakeholder',
  gtm: 'sales',
  cpq: 'sales',
  fixedassets: 'finance',
  tax: 'finance',
  advancedscm: 'delivery',
}

export const DESK_LABEL = {
  core: 'Platform',
  sales: 'Sales',
  finance: 'Finance',
  delivery: 'Delivery',
  aftersales: 'After-sales',
  human: 'People',
  buyers: 'Buyers',
  production: 'Production',
  quality: 'Quality',
  capability: 'Capability',
  agents: 'Agents',
  digital: 'Digital / IT',
  strategy: 'Strategy',
  development: 'Development',
  asset: 'Assets',
  grrc: 'Governance',
  stakeholder: 'Stakeholders',
  analytics: 'Analytics',
  gtm: 'go-to-Market',
  cpq: 'CPQ',
  fixedassets: 'Fixed assets',
  tax: 'Tax',
  advancedscm: 'Advanced SCM',
}

export function tierKey(tier) {
  const t = String(tier || 'BRONZE').toUpperCase()
  return DESK_SPINE[t] ? t : 'BRONZE'
}

export function spineFor(tier) {
  return DESK_SPINE[tierKey(tier)]
}

export function optionalFor(tier) {
  return DESK_OPTIONAL[tierKey(tier)] || []
}

export function defaultDesks(tier) {
  return [...spineFor(tier), ...optionalFor(tier)]
}

export function familiesFromDesks(desks) {
  const out = []
  ;(desks || []).forEach((code) => {
    const family = DESK_FAMILY[code]
    if (family && !out.includes(family)) out.push(family)
  })
  if (!out.includes('core')) out.unshift('core')
  return out
}

/** Path → desk. Quality is tested before the rest of Capability. */
export function deskForPath(path) {
  const p = String(path || '').split('?')[0]
  if (p.startsWith('/scm/buyers') || p.startsWith('/domains/procurement')) return 'buyers'
  if (p.startsWith('/scm/shopfloor') || p.startsWith('/domains/production')) return 'production'
  if (p.startsWith('/capability/quality') || p.includes('/capability/Quality')) return 'quality'
  if (p.startsWith('/capability') || p.startsWith('/domains/capability')) return 'capability'
  if (p.startsWith('/analytics')) return 'analytics'
  if (p.startsWith('/strategy') || p.startsWith('/domains/strategy')) return 'strategy'
  if (p.startsWith('/development') || p.startsWith('/domains/development')) return 'development'
  if (p.startsWith('/digital') || p.startsWith('/domains/digital')) return 'digital'
  if (p.startsWith('/assets') || p.startsWith('/domains/asset')) return 'asset'
  if (p.startsWith('/agents') || p.startsWith('/domains/agents')) return 'agents'
  if (p.startsWith('/grrc')) return 'grrc'
  if (p.startsWith('/advanced-scm')) return 'advancedscm'
  if (p.startsWith('/fixed-assets')) return 'fixedassets'
  if (p === '/tax' || p.startsWith('/tax/')) return 'tax'
  if (p.startsWith('/customers') || p.startsWith('/sales')) return 'sales'
  if (p.startsWith('/go-to-market')) return 'gtm'
  if (p.startsWith('/cpq')) return 'cpq'
  if (p.startsWith('/stakeholder')) return 'stakeholder'
  if (p.startsWith('/human') || p.startsWith('/domains/human')) return 'human'
  if (p.startsWith('/service') || p.startsWith('/domains/service') || p.startsWith('/aftersales')) return 'aftersales'
  return null
}

export function deskAllowed(path, desks) {
  if (!Array.isArray(desks) || desks.length === 0) return true
  const desk = deskForPath(path)
  if (!desk) return true
  return desks.includes(desk)
}

export const PACKAGE_DESK = {
  procurement: 'buyers',
  production: 'production',
  digital: 'digital',
  strategy: 'strategy',
  development: 'development',
  asset: 'asset',
  agents: 'agents',
  grrc: 'grrc',
  stakeholder: 'stakeholder',
  human: 'human',
  service: 'aftersales',
  sales: 'sales',
  finance: 'finance',
  delivery: 'delivery',
}
