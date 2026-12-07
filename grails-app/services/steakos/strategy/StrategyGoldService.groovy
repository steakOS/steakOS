// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.gorm.transactions.Transactional

/** Strategy Pro registers. Lists you fill in. */
@Transactional
class StrategyGoldService {

    steakos.helper.SimpleTypeService simpleTypeService

    private String code(String npubOwner, String family, Object value, String fallback) {
        String owner = npub(npubOwner)
        simpleTypeService?.ensure(owner)
        steakos.helper.TypeCodeCatalog.requireCode(owner, family, value, fallback)
    }

    private static final List<String> FACTOR_TYPES = ['ECONOMIC', 'POLITICAL', 'TECHNOLOGY', 'DEMOGRAPHIC', 'SOCIAL', 'ECOLOGICAL', 'IP', 'IP_ACQUISITION']
    private static final List<String> ASSESSMENT_KINDS = ['ORGANIZATION', 'OPERATIONS', 'PROCESS_BASELINE', 'SYSTEMS', 'FINANCIAL', 'COMPETENCY']
    private static final List<String> DEAL_KINDS = ['OPPORTUNITY', 'DUE_DILIGENCE', 'ACQUISITION', 'MERGER', 'DEMERGER', 'DIVESTITURE']
    private static final List<String> PHASES = ['SELECT', 'RANK', 'MEASURE', 'REVIEW', 'REFINE']

    private String npub(String npubOwner) {
        String n = npubOwner?.trim()
        if (!n) throw new IllegalArgumentException('company required')
        n
    }

    private static String required(Object value, String label) {
        String n = value?.toString()?.trim()
        if (!n) throw new IllegalArgumentException("${label} is required")
        n
    }

    private static String oneOf(Object value, List<String> allowed, String fallback, String label) {
        String n = (value ?: fallback).toString().trim().toUpperCase()
        if (!(n in allowed)) throw new IllegalArgumentException("${label} must be one of ${allowed.join(', ')}")
        n
    }

    List<Map> factors(String npubOwner) {
        StrategicFactor.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, factorType: it.factorType, score: it.score, unitName: it.unitName]
        }
    }

    Map addFactor(String npubOwner, Map fields) {
        StrategicFactor row = new StrategicFactor(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            factorType: code(npubOwner, 'strategy.factor.type', fields.factorType, 'ECONOMIC'),
            score: fields.score as String,
            unitName: fields.unitName as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, factorType: row.factorType, score: row.score, unitName: row.unitName]
    }

    List<Map> assessments(String npubOwner) {
        InternalAssessment.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, assessmentKind: it.assessmentKind, finding: it.finding]
        }
    }

    Map addAssessment(String npubOwner, Map fields) {
        InternalAssessment row = new InternalAssessment(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            assessmentKind: code(npubOwner, 'strategy.assessment.kind', fields.assessmentKind, 'ORGANIZATION'),
            finding: fields.finding as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, assessmentKind: row.assessmentKind, finding: row.finding]
    }

    List<Map> restructures(String npubOwner) {
        RestructureProject.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, dealKind: it.dealKind, impactNote: it.impactNote]
        }
    }

    Map addRestructure(String npubOwner, Map fields) {
        RestructureProject row = new RestructureProject(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            dealKind: code(npubOwner, 'strategy.deal.kind', fields.dealKind, 'OPPORTUNITY'),
            impactNote: fields.impactNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, dealKind: row.dealKind, impactNote: row.impactNote]
    }

    List<Map> initiatives(String npubOwner) {
        StrategicInitiative.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, phase: it.phase, note: it.note]
        }
    }

    Map addInitiative(String npubOwner, Map fields) {
        StrategicInitiative row = new StrategicInitiative(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            phase: code(npubOwner, 'strategy.initiative.phase', fields.phase, 'SELECT'),
            note: fields.note as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, phase: row.phase, note: row.note]
    }

    List<Map> units(String npubOwner) {
        UnitStrategy.findAllByNpubOwner(npub(npubOwner), [sort: 'unitName']).collect {
            [id: it.id, unitName: it.unitName, strategyNote: it.strategyNote, competencyNote: it.competencyNote]
        }
    }

    Map addUnit(String npubOwner, Map fields) {
        UnitStrategy row = new UnitStrategy(
            npubOwner: npub(npubOwner),
            unitName: required(fields.unitName, 'unit'),
            strategyNote: fields.strategyNote as String,
            competencyNote: fields.competencyNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, unitName: row.unitName, strategyNote: row.strategyNote, competencyNote: row.competencyNote]
    }

    List<Map> experiences(String npubOwner) {
        ExperienceStrategy.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, promiseNote: it.promiseNote]
        }
    }

    Map addExperience(String npubOwner, Map fields) {
        ExperienceStrategy row = new ExperienceStrategy(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            promiseNote: fields.promiseNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, promiseNote: row.promiseNote]
    }

    List<Map> messages(String npubOwner) {
        StrategyMessage.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, audience: it.audience, messageNote: it.messageNote]
        }
    }

    Map addMessage(String npubOwner, Map fields) {
        StrategyMessage row = new StrategyMessage(
            npubOwner: npub(npubOwner),
            audience: code(npubOwner, 'strategy.message.audience', fields.audience, 'INTERNAL'),
            messageNote: required(fields.messageNote, 'message'),
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, audience: row.audience, messageNote: row.messageNote]
    }

    List<Map> models(String npubOwner) {
        BusinessModel.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, variantNote: it.variantNote, governanceNote: it.governanceNote, modelStatus: it.modelStatus]
        }
    }

    Map addModel(String npubOwner, Map fields) {
        BusinessModel row = new BusinessModel(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            variantNote: fields.variantNote as String,
            governanceNote: fields.governanceNote as String,
            modelStatus: oneOf(fields.modelStatus, ['DRAFT', 'ACCEPTED'], 'DRAFT', 'status'),
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, variantNote: row.variantNote, governanceNote: row.governanceNote, modelStatus: row.modelStatus]
    }
}
