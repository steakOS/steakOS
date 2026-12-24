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

/** Parent links become nested nodes. A missing parent, or a cycle, stays at the root. */
export function buildTaxonomyTree(rows) {
  const list = Array.isArray(rows) ? rows : []
  const byId = new Map(list.map((row) => [String(row.id), row]))
  const kids = new Map()
  const roots = []
  for (const row of list) {
    const pid =
      row.parentId !== null && row.parentId !== undefined && row.parentId !== ''
        ? String(row.parentId)
        : ''
    if (pid && byId.has(pid) && pid !== String(row.id)) {
      if (!kids.has(pid)) kids.set(pid, [])
      kids.get(pid).push(row)
    } else {
      roots.push(row)
    }
  }
  const byIdNum = (a, b) => Number(a.id) - Number(b.id)
  roots.sort(byIdNum)
  for (const group of kids.values()) group.sort(byIdNum)
  const seen = new Set()
  const walk = (row) => {
    const id = String(row.id)
    if (seen.has(id)) return null
    seen.add(id)
    const children = []
    for (const child of kids.get(id) || []) {
      const node = walk(child)
      if (node) children.push(node)
    }
    return { row, children }
  }
  const built = []
  for (const row of roots) {
    const node = walk(row)
    if (node) built.push(node)
  }
  const leftover = list.filter((row) => !seen.has(String(row.id))).sort(byIdNum)
  for (const row of leftover) {
    if (seen.has(String(row.id))) continue
    const node = walk(row)
    if (node) built.push(node)
  }
  return built
}

export function branchIds(nodes, into = []) {
  for (const node of nodes) {
    if (node.children.length) {
      into.push(String(node.row.id))
      branchIds(node.children, into)
    }
  }
  return into
}
