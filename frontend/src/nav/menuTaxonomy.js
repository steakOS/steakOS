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

import { domainGroups } from '../config/domainRegistry'
import { PACKAGE_DESK, deskAllowed } from '../config/deskCatalog'
import { featureLinksForPackage, helpNavLinks, systemLinks } from './featureLinks'
import { domainResourceLabel } from '../utils/domainLabels'
import { allowsSilverSurfaces } from '../utils/silverSurfaces'

const NESTED_DATA = new Set([
  'finance', 'sales', 'procurement', 'production', 'delivery', 'service',
  'human', 'digital', 'capability', 'agents', 'strategy', 'development', 'asset',
])

function groupVisible(group, desks) {
  if (!desks.length) return true
  if (group.package === 'capability') {
    return desks.includes('capability') || desks.includes('quality')
  }
  const desk = PACKAGE_DESK[group.package] || group.family
  if (!desk) return true
  return desks.includes(desk)
}

function leaf(name, systemOfRecord) {
  return { name, systemOfRecord }
}

/**
 * Menu tree for the chosen metal, desks, and Hermes switch.
 * Same filters as the sidebar: spine and optional desks, silver-only links,
 * capability versus quality, and Agents hidden when Hermes Agent AI is off.
 */
export function knowledgeTaxonomyTree({ tier, desks, t, hermesAgentAi = false }) {
  const enabled = Array.isArray(desks) ? desks : []
  const showAdvanced = allowsSilverSurfaces(tier)
  const top = [
    leaf(t('nav.dashboard', { ns: 'common', defaultValue: 'Dashboard' }), '/dashboard'),
    leaf(t('pages.work.nav', { ns: 'common', defaultValue: 'My work' }), '/work'),
  ]
  if (showAdvanced && enabled.includes('analytics')) {
    top.push(leaf(t('nav.analytics', { ns: 'common', defaultValue: 'Analytics' }), '/analytics'))
  }
  const groups = domainGroups
    .filter((g) => g.primary !== false && g.navRole !== 'admin' && g.package !== 'core')
    .filter((g) => hermesAgentAi || g.package !== 'agents')
    .filter((g) => groupVisible(g, enabled))
    .sort((a, b) => (a.order || 0) - (b.order || 0))
  const deskNodes = groups.map((group) => {
    let links = featureLinksForPackage(group.package, t, { showAdvanced })
    if (['sales', 'finance', 'delivery'].includes(group.package) && enabled.length) {
      links = links.filter((link) => deskAllowed(link.path, enabled))
    }
    if (group.package === 'capability' && enabled.length) {
      links = links.filter((link) => {
        const quality = String(link.path || '').startsWith('/capability/quality')
        return quality ? enabled.includes('quality') : enabled.includes('capability')
      })
    }
    let resources = group.resources || []
    if (group.package === 'capability' && enabled.length) {
      resources = resources.filter((r) => {
        const quality = /quality/i.test(`${r.path || ''} ${r.name || ''}`)
        return quality ? enabled.includes('quality') : enabled.includes('capability')
      })
    }
    const children = links.map((link) => ({
      name: link.name,
      systemOfRecord: link.path,
    }))
    const dataNodes = resources.map((r) => ({
      name: domainResourceLabel(
        (keys, opts) => t(keys, { ns: 'domain', ...opts }),
        group.package,
        r.name,
      ),
      systemOfRecord: r.path,
    }))
    if (NESTED_DATA.has(group.package) && dataNodes.length) {
      children.push({
        name: t('nav.masterData', { ns: 'common', defaultValue: 'Data Products' }),
        systemOfRecord: `${group.package}/data`,
        children: dataNodes,
      })
    } else {
      children.push(...dataNodes)
    }
    return {
      name: t(`groups.${group.package}`, { ns: 'common', defaultValue: group.label }),
      systemOfRecord: group.package,
      children,
    }
  })
  const system = systemLinks(t, { isAdmin: true, isCeo: true }).map((link) =>
    leaf(link.name, link.path),
  )
  const help = helpNavLinks(t).map((link) => leaf(link.name, link.path))
  return [
    ...top,
    ...deskNodes,
    {
      name: t('nav.system', { ns: 'common', defaultValue: 'System' }),
      systemOfRecord: 'system',
      children: system,
    },
    {
      name: t('nav.helpGroup', { ns: 'common', defaultValue: 'Help' }),
      systemOfRecord: 'help',
      children: help,
    },
  ]
}

export function countTaxonomyNodes(nodes) {
  return (nodes || []).reduce(
    (n, node) => n + 1 + countTaxonomyNodes(node.children),
    0,
  )
}
