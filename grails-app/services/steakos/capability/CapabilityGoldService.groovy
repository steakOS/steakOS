// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.gorm.transactions.Transactional

/** Capability Pro registers. Lists you fill in. Nothing here calculates. */
@Transactional
class CapabilityGoldService {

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
        if (!(n in allowed)) throw new IllegalArgumentException("${label} must be ${allowed.join(' or ')}")
        n
    }

    private static Object ownedRow(Object row, String owner, String label) {
        if (!row || row.npubOwner != owner) throw new IllegalArgumentException("${label} not found")
        row
    }

    private static Long requiredId(Object id, String label) {
        if (id == null || !id.toString().trim()) throw new IllegalArgumentException("${label} is required")
        id as Long
    }

    List<Map> measures(String npubOwner) {
        ProcessMeasure.findAllByNpubOwner(npub(npubOwner), [sort: 'processName']).collect {
            [id: it.id, processName: it.processName, measureName: it.measureName, measureValue: it.measureValue, period: it.period]
        }
    }

    Map addMeasure(String npubOwner, Map fields) {
        ProcessMeasure row = new ProcessMeasure(
            npubOwner: npub(npubOwner),
            processName: required(fields.processName, 'process name'),
            measureName: required(fields.measureName, 'measure'),
            measureValue: fields.measureValue as String,
            period: fields.period as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, processName: row.processName, measureName: row.measureName, measureValue: row.measureValue, period: row.period]
    }

    List<Map> improvements(String npubOwner) {
        ProcessImprovement.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, processName: it.processName, actionNote: it.actionNote]
        }
    }

    Map addImprovement(String npubOwner, Map fields) {
        ProcessImprovement row = new ProcessImprovement(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            processName: fields.processName as String,
            actionNote: fields.actionNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, processName: row.processName, actionNote: row.actionNote]
    }

    List<Map> kpis(String npubOwner) {
        KpiDefinition.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, processNote: it.processNote, target: it.target, unit: it.unit, benchmarkNote: it.benchmarkNote]
        }
    }

    Map addKpi(String npubOwner, Map fields) {
        KpiDefinition row = new KpiDefinition(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            processNote: fields.processNote as String,
            target: fields.target as String,
            unit: fields.unit as String,
            benchmarkNote: fields.benchmarkNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, processNote: row.processNote, target: row.target, unit: row.unit, benchmarkNote: row.benchmarkNote]
    }

    List<Map> readings(String npubOwner) {
        KpiReading.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, kpiId: it.kpiId, standardRefId: it.standardRefId, period: it.period, readingValue: it.readingValue]
        }
    }

    Map addReading(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long standardRefId = requiredId(fields.standardRefId, 'Standard')
        ownedRow(Standard.get(standardRefId), owner, 'Standard')
        KpiReading row = new KpiReading(
            npubOwner: owner,
            standardRefId: standardRefId,
            period: fields.period as String,
            readingValue: fields.readingValue as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, standardRefId: row.standardRefId, period: row.period, readingValue: row.readingValue]
    }

    List<Map> projects(String npubOwner) {
        AnalyticsProject.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, hypothesis: it.hypothesis, modelNote: it.modelNote, reportNote: it.reportNote, projectStatus: it.projectStatus]
        }
    }

    Map addProject(String npubOwner, Map fields) {
        AnalyticsProject row = new AnalyticsProject(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            hypothesis: fields.hypothesis as String,
            modelNote: fields.modelNote as String,
            reportNote: fields.reportNote as String,
            projectStatus: oneOf(fields.projectStatus, ['DRAFT', 'REPORTED'], 'DRAFT', 'status'),
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, hypothesis: row.hypothesis, modelNote: row.modelNote, reportNote: row.reportNote, projectStatus: row.projectStatus]
    }

    List<Map> knowledge(String npubOwner) {
        KnowledgeCapability.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, strategyNote: it.strategyNote, gapNote: it.gapNote]
        }
    }

    Map addKnowledge(String npubOwner, Map fields) {
        KnowledgeCapability row = new KnowledgeCapability(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            strategyNote: fields.strategyNote as String,
            gapNote: fields.gapNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, strategyNote: row.strategyNote, gapNote: row.gapNote]
    }

    List<Map> terms(String npubOwner) {
        TaxonomyTerm.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, parentId: it.parentId, systemOfRecord: it.systemOfRecord]
        }
    }

    Map addTerm(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long parentId = fields.parentId ? (fields.parentId as Long) : null
        if (parentId) {
            TaxonomyTerm parent = TaxonomyTerm.get(parentId)
            if (!parent || parent.npubOwner != owner) throw new IllegalArgumentException('parent not found')
        }
        TaxonomyTerm row = new TaxonomyTerm(
            npubOwner: owner,
            name: required(fields.name, 'name'),
            parentId: parentId,
            systemOfRecord: fields.systemOfRecord as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, parentId: row.parentId, systemOfRecord: row.systemOfRecord]
    }

    List<Map> programs(String npubOwner) {
        ChangeProgram.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, phase: it.phase, currentNote: it.currentNote, futureNote: it.futureNote]
        }
    }

    Map addProgram(String npubOwner, Map fields) {
        ChangeProgram row = new ChangeProgram(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            phase: oneOf(fields.phase, ['PLAN', 'DESIGN', 'IMPLEMENT', 'SUSTAIN'], 'PLAN', 'phase'),
            currentNote: fields.currentNote as String,
            futureNote: fields.futureNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, phase: row.phase, currentNote: row.currentNote, futureNote: row.futureNote]
    }

    List<Map> systems(String npubOwner) {
        QualitySystem.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, requirementNote: it.requirementNote]
        }
    }

    Map addSystem(String npubOwner, Map fields) {
        QualitySystem row = new QualitySystem(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            requirementNote: fields.requirementNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, requirementNote: row.requirementNote]
    }

    List<Map> controls(String npubOwner) {
        QualityControl.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, systemId: it.systemId, method: it.method, sampleNote: it.sampleNote]
        }
    }

    Map addControl(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long systemId = requiredId(fields.systemId, 'quality system')
        ownedRow(Quality.get(systemId), owner, 'quality')
        QualityControl row = new QualityControl(
            npubOwner: owner,
            systemId: systemId,
            method: required(fields.method, 'method'),
            sampleNote: fields.sampleNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, systemId: row.systemId, method: row.method, sampleNote: row.sampleNote]
    }

    List<Map> ehsStandards(String npubOwner) {
        EhsStandard.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, citation: it.citation]
        }
    }

    Map addEhsStandard(String npubOwner, Map fields) {
        EhsStandard row = new EhsStandard(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            citation: fields.citation as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, citation: row.citation]
    }

    List<Map> ehsPrograms(String npubOwner) {
        EhsProgram.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, standardId: it.standardId, programStatus: it.programStatus, aimNote: it.aimNote]
        }
    }

    Map addEhsProgram(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long standardId = fields.standardId ? (fields.standardId as Long) : null
        if (standardId) ownedRow(EhsStandard.get(standardId), owner, 'EHS standard')
        EhsProgram row = new EhsProgram(
            npubOwner: owner,
            name: required(fields.name, 'name'),
            standardId: standardId,
            programStatus: oneOf(fields.programStatus, ['DRAFT', 'ACTIVE'], 'DRAFT', 'status'),
            aimNote: fields.aimNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, standardId: row.standardId, programStatus: row.programStatus, aimNote: row.aimNote]
    }

    List<Map> ehsCapabilities(String npubOwner) {
        EhsCapability.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, programId: it.programId, note: it.note]
        }
    }

    Map addEhsCapability(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long programId = requiredId(fields.programId, 'EHS program')
        ownedRow(EhsProgram.get(programId), owner, 'EHS program')
        EhsCapability row = new EhsCapability(
            npubOwner: owner,
            name: required(fields.name, 'name'),
            programId: programId,
            note: fields.note as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, programId: row.programId, note: row.note]
    }
}
