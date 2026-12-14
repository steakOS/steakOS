// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.helper

import steakos.capability.Change
import steakos.capability.ChangeProgram
import steakos.development.DesignAuthority
import steakos.development.IpRecord
import steakos.development.StageGate
import steakos.sales.Customer
import steakos.sales.SalesChannel
import steakos.strategy.InternalAssessment
import steakos.strategy.RestructureProject
import steakos.strategy.StrategicFactor
import steakos.strategy.StrategicInitiative
import steakos.strategy.StrategyMessage

/**
 * Shipped type-code families. Lifecycle states are not here.
 * A code is acceptable when the company has that row, or when the company
 * has no rows yet and the code is one of these defaults.
 */
class TypeCodeCatalog {

    static final List<Map> FAMILIES = [
            family('sales.channel.mode', 'Sales channel mode', 'SalesChannel', 'mode', [[SalesChannel, 'mode']],
                    ['FIELD': 'Field', 'DIGITAL': 'Digital', 'OUTLET': 'Outlet']),
            family('strategy.factor.type', 'Strategic factor', 'StrategicFactor', 'factorType', [[StrategicFactor, 'factorType']],
                    ['ECONOMIC': 'Economic', 'POLITICAL': 'Political', 'TECHNOLOGY': 'Technology', 'DEMOGRAPHIC': 'Demographic',
                     'SOCIAL': 'Social', 'ECOLOGICAL': 'Ecological', 'IP': 'IP', 'IP_ACQUISITION': 'IP acquisition']),
            family('strategy.assessment.kind', 'Internal assessment', 'InternalAssessment', 'assessmentKind', [[InternalAssessment, 'assessmentKind']],
                    ['ORGANIZATION': 'Organization', 'OPERATIONS': 'Operations', 'PROCESS_BASELINE': 'Process baseline',
                     'SYSTEMS': 'Systems', 'FINANCIAL': 'Financial', 'COMPETENCY': 'Competency']),
            family('strategy.deal.kind', 'Restructure deal', 'RestructureProject', 'dealKind', [[RestructureProject, 'dealKind']],
                    ['OPPORTUNITY': 'Opportunity', 'DUE_DILIGENCE': 'Due diligence', 'ACQUISITION': 'Acquisition',
                     'MERGER': 'Merger', 'DEMERGER': 'Demerger', 'DIVESTITURE': 'Divestiture']),
            family('strategy.initiative.phase', 'Initiative phase', 'StrategicInitiative', 'phase', [[StrategicInitiative, 'phase']],
                    ['SELECT': 'Select', 'RANK': 'Rank', 'MEASURE': 'Measure', 'REVIEW': 'Review', 'REFINE': 'Refine']),
            family('strategy.message.audience', 'Message audience', 'StrategyMessage', 'audience', [[StrategyMessage, 'audience']],
                    ['INTERNAL': 'Internal', 'EXTERNAL': 'External']),
            family('development.gate', 'Stage gate', 'StageGate', 'gate', [[StageGate, 'gate']],
                    ['IDEA': 'Idea', 'LAUNCH': 'Launch', 'RETIRE': 'Retire']),
            family('development.ip.kind', 'IP record kind', 'IpRecord', 'recordKind', [[IpRecord, 'recordKind']],
                    ['PATENT': 'Patent', 'COPYRIGHT': 'Copyright', 'REGULATORY': 'Regulatory']),
            family('development.authority.stage', 'Design authority stage', 'DesignAuthority', 'stageName', [[DesignAuthority, 'stageName']],
                    ['ENGINEERING': 'Engineering', 'QUOTE': 'Quote', 'SELL': 'Sell', 'PROCURE': 'Procure',
                     'MAKE': 'Make', 'DELIVER': 'Deliver', 'SERVICE': 'Service']),
            family('capability.change.phase', 'Change phase', 'Change', 'phase', [[Change, 'phase'], [ChangeProgram, 'phase']],
                    ['PLAN': 'Plan', 'DESIGN': 'Design', 'IMPLEMENT': 'Implement', 'SUSTAIN': 'Sustain']),
            // Customer.customerKind still uses inList PERSON|ORGANIZATION. This row does not change that.
            family('sales.customer.kind', 'Customer kind', 'Customer', 'customerKind', [[Customer, 'customerKind']],
                    ['PERSON': 'Person', 'ORGANIZATION': 'Organization', 'HOUSEHOLD': 'Household']),
    ].asImmutable()

    static Map family(String id, String label, String typeName, String field, List uses, Map<String, String> codes) {
        List<Map> rows = []
        int order = 0
        codes.each { String code, String name ->
            rows << [code: code, name: name, sortOrder: order++]
        }
        [id: id, label: label, typeName: typeName, field: field, uses: uses, codes: rows]
    }

    static Map findFamily(String id) {
        FAMILIES.find { it.id == id }
    }

    static String familyFor(String typeName, String field) {
        Map found = FAMILIES.find { it.typeName == typeName && it.field == field }
        found?.id
    }

    static String requireCode(String npub, String familyId, Object value, String fallback) {
        String code = (value ?: fallback)?.toString()?.trim()?.toUpperCase()
        if (!code) throw new IllegalArgumentException('type code is required')
        if (!acceptable(npub, familyId, code)) throw new IllegalArgumentException('unknown type code')
        code
    }

    static boolean acceptable(String npub, String familyId, String code) {
        if (!code?.trim()) return false
        String value = code.trim()
        SimpleType row = SimpleType.findByNpubOwnerAndFamilyAndCode(npub, familyId, value)
        if (row) return true
        int present = SimpleType.countByNpubOwnerAndFamily(npub, familyId)
        if (present > 0) return false
        Map family = findFamily(familyId)
        family?.codes?.any { it.code == value }
    }

    /** Closure for a domain constraint. Blank is allowed; the nullable flag handles required. */
    static Closure check(String familyId) {
        return { val, obj ->
            if (val == null || val.toString().trim() == '') return true
            String npub = obj.hasProperty('npubOwner') ? obj.npubOwner as String : null
            if (acceptable(npub, familyId, val.toString())) return true
            return ['catalog']
        }
    }

    static int countUsage(String npub, String familyId, String code) {
        Map family = findFamily(familyId)
        if (!family || !code) return 0
        int total = 0
        family.uses.each { pair ->
            Class type = pair[0] as Class
            String field = pair[1] as String
            total += type.createCriteria().count {
                eq('npubOwner', npub)
                eq(field, code)
            } as int
        }
        total
    }
}
