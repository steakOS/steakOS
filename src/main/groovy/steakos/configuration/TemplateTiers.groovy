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

package steakos.configuration

/**
 * Product template ladder for operators: Bronze → Silver → Gold.
 * Iron and Copper remain as legacy/dev constants only — not shown in setup wizard or tour.
 *
 * IR-02 / OI-A07: only metals open for metal selection may be applied.
 * Family sets aligned to docs/PLUGINS.md §8 G1–G10.
 */
class TemplateTiers {

    /** @deprecated Dev-only legacy tier — not offered in wizard/tour. */
    static final String IRON = 'IRON'
    /** @deprecated Dev-only legacy tier — not offered in wizard/tour. */
    static final String COPPER = 'COPPER'
    static final String BRONZE = 'BRONZE'
    static final String SILVER = 'SILVER'
    static final String GOLD = 'GOLD'

    /** Default for new installs / metal selection fallback. */
    static final String DEFAULT_OPERATOR_TIER = BRONZE

    /** All known codes (incl. legacy Iron/Copper for existing tenants). */
    static final List<String> ALL = [IRON, COPPER, BRONZE, SILVER, GOLD].asImmutable()

    /** Codes shown in setup wizard / tour ladder (no Iron, no Copper). */
    static final List<String> OPERATOR_LADDER = [BRONZE, SILVER, GOLD].asImmutable()

    /**
     * Metals open for metal selection in wizard/settings today.
     * Bronze, Silver, and Gold are selectable. Gold is an alpha development preview. It is not for general availability.
     */
    static final List<String> OPEN_FOR_METAL_SELECTION = [BRONZE, SILVER, GOLD].asImmutable()

    /**
     * Family codes used in nav / enablement.
     * Sparse codes (strategy, development, asset, grrc, stakeholder) reserved for Bronze/Silver/Gold packs.
     */
    static final List<String> ALL_FAMILIES = [
            'core', 'sales', 'scm', 'delivery', 'aftersales', 'human',
            'digital', 'finance', 'capability', 'agents',
            'strategy', 'development', 'asset', 'grrc', 'stakeholder'
    ].asImmutable()

    static boolean isValid(String tier) {
        tier != null && ALL.contains(tier.toUpperCase())
    }

    /** True if the operator may select this metal as the live tenant pack. */
    static boolean isOpenForMetalSelection(String tier) {
        tier != null && OPEN_FOR_METAL_SELECTION.contains(tier.toUpperCase())
    }

    /** True if the code is offered in wizard/tour (excludes Iron/Copper). */
    static boolean isOperatorFacing(String tier) {
        tier != null && OPERATOR_LADDER.contains(tier.toUpperCase())
    }

    static String normalize(String tier) {
        if (!tier?.trim()) return DEFAULT_OPERATOR_TIER
        String t = tier.trim().toUpperCase()
        return isValid(t) ? t : DEFAULT_OPERATOR_TIER
    }

    /**
     * Force to a metal that is open for metal selection (for apply / seed).
     * Invalid, closed, or legacy Iron/Copper fall back to Bronze.
     */
    static String normalizeMetalSelection(String tier) {
        String t = normalize(tier)
        return isOpenForMetalSelection(t) ? t : DEFAULT_OPERATOR_TIER
    }

    /**
     * Copper pack (legacy) — kept for existing COPPER tenants only.
     */
    static final List<String> COPPER_FAMILIES = [
            'core', 'sales', 'finance', 'delivery', 'aftersales', 'capability',
            'scm', 'agents'
    ].asImmutable()

    static final List<String> COPPER_FORBIDDEN = [
            'human', 'digital',
            'strategy', 'development', 'asset', 'grrc', 'stakeholder'
    ].asImmutable()

    /**
     * Bronze pack: people (HR) + IT + thin Strategy/Development/Asset on commercial base.
     */
    static final List<String> BRONZE_FAMILIES = [
            'core', 'sales', 'scm', 'finance', 'delivery', 'aftersales', 'capability', 'agents',
            'human', 'digital',
            'strategy', 'development', 'asset'
    ].asImmutable()

    /** Silver pack (productizable): Bronze + grrc + stakeholder. */
    static final List<String> SILVER_FAMILIES = [
            'core', 'sales', 'scm', 'finance', 'delivery', 'aftersales', 'capability', 'agents',
            'human', 'digital',
            'strategy', 'development', 'asset',
            'grrc', 'stakeholder'
    ].asImmutable()

    /**
     * Default enabled families for a tier.
     * Legacy Iron/Gold = all family codes.
     */
    static List<String> defaultFamilies(String tier) {
        switch (normalize(tier)) {
            case IRON:
            case GOLD:
                return new ArrayList<>(ALL_FAMILIES)
            case COPPER:
                return new ArrayList<>(COPPER_FAMILIES)
            case BRONZE:
                return new ArrayList<>(BRONZE_FAMILIES)
            case SILVER:
                return new ArrayList<>(SILVER_FAMILIES)
            default:
                return new ArrayList<>(BRONZE_FAMILIES)
        }
    }

    /**
     * Sanitize enabledFamilies for a metal.
     * Always includes core. Unknown codes dropped.
     */
    static List<String> sanitizeEnabledFamilies(String tier, List rawFamilies) {
        String t = normalize(tier)
        List<String> defaults = defaultFamilies(t)
        List<String> requested = (rawFamilies ?: []).collect { it?.toString()?.trim()?.toLowerCase() }.findAll { it }
        if (!requested) {
            return new ArrayList<>(defaults)
        }
        if (t == COPPER) {
            List forbidden = requested.findAll { COPPER_FORBIDDEN.contains(it) }
            if (forbidden) {
                throw new IllegalArgumentException(
                        "Copper cannot enable families: ${forbidden.join(', ')} (use Bronze/Silver)")
            }
            LinkedHashSet allowed = new LinkedHashSet(['core'])
            requested.each { String f ->
                if (COPPER_FAMILIES.contains(f)) {
                    allowed.add(f)
                }
            }
            if (allowed.size() == 1) {
                return new ArrayList<>(COPPER_FAMILIES)
            }
            return new ArrayList<>(allowed)
        }
        List<String> pack = defaults
        LinkedHashSet out = new LinkedHashSet(['core'])
        requested.each { String f ->
            if (pack.contains(f) || (t == IRON || t == GOLD) && ALL_FAMILIES.contains(f)) {
                out.add(f)
            }
        }
        if (t == BRONZE || t == SILVER) {
            LinkedHashSet allowed = new LinkedHashSet(['core'])
            requested.each { String f ->
                if (pack.contains(f)) {
                    allowed.add(f)
                }
            }
            return allowed.size() > 1 ? new ArrayList<>(allowed) : new ArrayList<>(defaults)
        }
        return out.size() > 1 ? new ArrayList<>(out) : new ArrayList<>(defaults)
    }

    // --- Desk strip (METAL-DESK-STRIP-CONCEPT). Families stay the RBAC projection. ---

    static final List<String> BRONZE_SPINE = ['core', 'sales', 'finance', 'delivery'].asImmutable()
    static final List<String> SILVER_SPINE = ['core', 'sales', 'finance', 'delivery', 'aftersales', 'human'].asImmutable()
    static final List<String> BRONZE_OPTIONAL_DESKS = [
            'aftersales', 'human', 'buyers', 'production', 'quality', 'capability',
            'agents', 'digital', 'strategy', 'development', 'asset'
    ].asImmutable()
    static final List<String> SILVER_OPTIONAL_DESKS = [
            'buyers', 'production', 'quality', 'capability', 'agents', 'digital',
            'strategy', 'development', 'asset', 'grrc', 'stakeholder', 'analytics'
    ].asImmutable()

    static final Map<String, String> DESK_FAMILY = [
            core: 'core', sales: 'sales', finance: 'finance', delivery: 'delivery',
            aftersales: 'aftersales', human: 'human',
            buyers: 'scm', production: 'scm',
            quality: 'capability', capability: 'capability',
            agents: 'agents', digital: 'digital', strategy: 'strategy',
            development: 'development', asset: 'asset',
            grrc: 'grrc', stakeholder: 'stakeholder',
            customers: 'sales', gtm: 'sales', cpq: 'sales',
            fixedassets: 'finance', tax: 'finance',
            advancedscm: 'delivery'
    ].asImmutable()

    static final List<String> GOLD_SALES_DESKS = ['customers', 'gtm', 'cpq'].asImmutable()
    static final List<String> GOLD_FINANCE_DESKS = ['fixedassets', 'tax'].asImmutable()
    static final List<String> GOLD_SCM_DESKS = ['advancedscm'].asImmutable()

    static List<String> spineDesks(String tier) {
        String t = normalize(tier)
        if (t == GOLD) {
            List<String> out = new ArrayList<>(SILVER_SPINE)
            out.addAll(GOLD_SALES_DESKS)
            out.addAll(GOLD_FINANCE_DESKS)
            out.addAll(GOLD_SCM_DESKS)
            return out
        }
        if (t == SILVER || t == IRON) return new ArrayList<>(SILVER_SPINE)
        return new ArrayList<>(BRONZE_SPINE)
    }

    static List<String> optionalDesks(String tier) {
        String t = normalize(tier)
        if (t == SILVER || t == GOLD || t == IRON) return new ArrayList<>(SILVER_OPTIONAL_DESKS)
        if (t == BRONZE) return new ArrayList<>(BRONZE_OPTIONAL_DESKS)
        return []
    }

    static List<String> defaultDesks(String tier) {
        LinkedHashSet out = new LinkedHashSet()
        out.addAll(spineDesks(tier))
        out.addAll(optionalDesks(tier))
        return new ArrayList<>(out)
    }

    /**
     * Keep requested desks the metal offers and always inject the spine.
     * Null request means a new company: every optional desk starts on.
     */
    static List<String> sanitizeEnabledDesks(String tier, List raw) {
        if (raw == null) {
            return defaultDesks(tier)
        }
        List<String> offered = defaultDesks(tier)
        LinkedHashSet out = new LinkedHashSet(spineDesks(tier))
        raw.each { Object item ->
            String code = item?.toString()?.trim()?.toLowerCase()
            if (code && offered.contains(code)) out.add(code)
        }
        return new ArrayList<>(out)
    }

    /** Family codes implied by the desks that are on. Analytics is not a family. */
    static List<String> familiesFromDesks(Collection desks) {
        LinkedHashSet out = new LinkedHashSet()
        (desks ?: []).each { Object item ->
            String family = DESK_FAMILY[item?.toString()?.trim()?.toLowerCase()]
            if (family) out.add(family)
        }
        if (!out.contains('core')) out.add('core')
        return new ArrayList<>(out)
    }

    /**
     * Legacy tenants stored families only. scm opens Buyers and Production.
     * capability opens Capability and Quality. Silver analytics starts on.
     */
    static List<String> desksFromFamilies(String tier, List families) {
        List<String> requested = []
        (families ?: []).each { Object item ->
            String f = item?.toString()?.trim()?.toLowerCase()
            if (!f) return
            if (f == 'scm') {
                requested.add('buyers')
                requested.add('production')
            } else if (f == 'capability') {
                requested.add('capability')
                requested.add('quality')
            } else {
                requested.add(f)
            }
        }
        String t = normalize(tier)
        if ((t == SILVER || t == GOLD || t == IRON) && !requested.contains('analytics')) {
            requested.add('analytics')
        }
        return sanitizeEnabledDesks(tier, requested)
    }

    /**
     * When the metal changes and the client does not send a new desk list,
     * keep desks already off and turn on desks the new metal adds.
     */
    static List<String> desksForTierChange(String fromTier, String toTier, List current) {
        List<String> kept = sanitizeEnabledDesks(toTier, current)
        List<String> added = optionalDesks(toTier)
        added.removeAll(optionalDesks(fromTier))
        added.removeAll(spineDesks(toTier))
        LinkedHashSet out = new LinkedHashSet(kept)
        out.addAll(added)
        return new ArrayList<>(out)
    }

    /** API path → desk, or null when the path is not desk-gated. Finance AR aging stays on Finance. */
    static String deskForApiPath(String path) {
        String p = stripApiPrefix(path)
        if (!p) return null
        if (p == '/api/kpi/ar-aging' || p.startsWith('/api/kpi/ar-aging/')) return null
        if (p.startsWith('/api/kpi/') || p == '/api/kpi') return 'analytics'
        if (p.startsWith('/api/scm/vendors') || p.startsWith('/api/scm/purchase-orders') || p.startsWith('/api/scm/receipts')) {
            return 'buyers'
        }
        if (p.startsWith('/api/scm/production-orders') || p.startsWith('/api/scm/lots') || p.startsWith('/api/scm/inventory')) {
            return 'production'
        }
        if (p.startsWith('/api/capability/quality')) return 'quality'
        if (p.startsWith('/api/capability/')) return 'capability'
        if (p.startsWith('/api/strategy')) return 'strategy'
        if (p.startsWith('/api/development')) return 'development'
        if (p.startsWith('/api/digital')) return 'digital'
        if (p.startsWith('/api/assets') || p.startsWith('/api/asset')) return 'asset'
        if (p.startsWith('/api/agents')) return 'agents'
        if (p.startsWith('/api/grrc')) return 'grrc'
        if (p.startsWith('/api/sales/channels') || p.startsWith('/api/sales/storefronts') || p.startsWith('/api/sales/partners')) {
            return 'gtm'
        }
        if (p.startsWith('/api/sales/cpq')) return 'cpq'
        if (p.startsWith('/api/finance/fixed-assets') || p.startsWith('/api/finance/depreciation-runs')) return 'fixedassets'
        if (p.startsWith('/api/finance/tax-filings')) return 'tax'
        if (p.startsWith('/api/scm/sla-credits') || p.startsWith('/api/scm/installed') || p.startsWith('/api/scm/iboms')) {
            return 'advancedscm'
        }
        if (p.startsWith('/api/stakeholder')) return 'stakeholder'
        if (p.startsWith('/api/human') || p.startsWith('/api/hr')) return 'human'
        if (p.startsWith('/api/aftersales') || p.startsWith('/api/service')) return 'aftersales'
        return null
    }

    static boolean apiCollectionGet(String path) {
        String p = stripApiPrefix(path)
        if (!p) return false
        if (p.endsWith('/')) p = p.substring(0, p.length() - 1)
        return p in [
                '/api/kpi', '/api/kpi/catalogue', '/api/kpi/dashboard-hero',
                '/api/scm/vendors', '/api/scm/purchase-orders', '/api/scm/receipts',
                '/api/scm/production-orders', '/api/scm/lots', '/api/scm/inventory',
                '/api/capability/quality', '/api/capability/quality-items',
                '/api/capability/portfolios', '/api/capability/programs', '/api/capability/projects',
                '/api/capability/processes', '/api/capability/procedures', '/api/capability/standards',
                '/api/capability/changes', '/api/capability/knowledge',
                '/api/strategy', '/api/development', '/api/digital', '/api/assets', '/api/asset',
                '/api/agents', '/api/grrc', '/api/stakeholder', '/api/human', '/api/hr',
                '/api/aftersales', '/api/service'
        ]
    }

    private static String stripApiPrefix(String path) {
        if (!path) return null
        int i = path.indexOf('/api/')
        if (i < 0) return null
        String p = path.substring(i)
        int q = p.indexOf('?')
        return q >= 0 ? p.substring(0, q) : p
    }

    // --- Plugin depth (stored in CompanySetting template.pluginDepth) ---

    static final String DEPTH_BASICS = 'BASICS'
    static final String DEPTH_ADVANCED = 'ADVANCED'
    static final String DEPTH_PRO = 'PRO'

    static final List<String> DEPTH_CODES = [DEPTH_BASICS, DEPTH_ADVANCED, DEPTH_PRO].asImmutable()

    /** Families that carry Basics/Advanced/Pro depth variants (PLUGINS G5). */
    static final List<String> DEPTH_FAMILIES = ['sales', 'finance'].asImmutable()

    /**
     * Families that claim Advanced depth at Silver+ (G5). Used by gates / status defaults.
     * Advanced families for the metal (Sales/Finance from Silver+).
     */
    static List<String> advancedFamilies(String tier) {
        String t = normalize(tier)
        if (t == SILVER || t == GOLD || t == IRON) {
            return new ArrayList<>(DEPTH_FAMILIES)
        }
        return []
    }

    /**
     * Default pluginDepth map for a metal.
     * Silver → Advanced sales and finance. Gold → Pro sales and Advanced finance. Else Basics.
     */
    static Map<String, String> defaultPluginDepth(String tier) {
        Map<String, String> out = new LinkedHashMap<>()
        String t = normalize(tier)
        List<String> advanced = advancedFamilies(t)
        DEPTH_FAMILIES.each { String f ->
            if (t == GOLD && f == 'sales') {
                out[f] = DEPTH_PRO
            } else if (advanced.contains(f)) {
                out[f] = DEPTH_ADVANCED
            } else {
                out[f] = DEPTH_BASICS
            }
        }
        return out
    }

    /**
     * Sanitize a raw pluginDepth map. Unknown families dropped; invalid depths → BASICS.
     * Silver+ sales/finance are at least ADVANCED (G5). Gold sales is always PRO (GS-03).
     * Finance is not raised to PRO.
     */
    static Map<String, String> sanitizePluginDepth(String tier, Map raw) {
        Map<String, String> defaults = defaultPluginDepth(tier)
        Map<String, String> out = new LinkedHashMap<>(defaults)
        if (raw) {
            raw.each { k, v ->
                String family = k?.toString()?.trim()?.toLowerCase()
                if (!family || !DEPTH_FAMILIES.contains(family)) return
                String depth = normalizeDepth(v?.toString())
                out[family] = depth
            }
        }
        // G5 honesty: Silver+ always Advanced (or Pro) for sales/finance
        advancedFamilies(tier).each { String f ->
            String d = out[f] ?: DEPTH_BASICS
            if (d == DEPTH_BASICS) {
                out[f] = DEPTH_ADVANCED
            }
        }
        // GS-03: Gold sales is the one Pro path. Do not leave a stored Advanced (or lower) sales depth.
        if (normalize(tier) == GOLD) {
            out.sales = DEPTH_PRO
        }
        return out
    }

    static String normalizeDepth(String depth) {
        if (!depth?.trim()) return DEPTH_BASICS
        String d = depth.trim().toUpperCase()
        return DEPTH_CODES.contains(d) ? d : DEPTH_BASICS
    }

    /**
     * Operator-facing ladder for setup wizard / tour (Bronze → Silver → Gold).
     * Iron and Copper are omitted — temp/dev only, not for metal selection UI.
     */
    static List<Map> catalog() {
        [
                [code: BRONZE, label: 'Bronze', openForMetalSelection: isOpenForMetalSelection(BRONZE),
                 blurb: 'Team pack — sales, money, supply chain, delivery, people (HR), IT, and thin Strategy/Development/Asset. Recommended start.'],
                [code: SILVER, label: 'Silver', openForMetalSelection: isOpenForMetalSelection(SILVER),
                 blurb: 'Growing company — Bronze plus Sales/Finance Advanced, Governance, and Stakeholder. Optional email/Telegram (off by default).'],
                [code: GOLD, label: 'Gold · Alpha', openForMetalSelection: isOpenForMetalSelection(GOLD),
                 blurb: 'Alpha — a development preview, not for general availability. Produced, installed, and serviced bills of materials.']
        ]
    }
}
