// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.development

import grails.gorm.transactions.Transactional

/** Development Pro registers. Lists you fill in. */
@Transactional
class DevelopmentGoldService {

    steakos.helper.SimpleTypeService simpleTypeService

    private String code(String npubOwner, String family, Object value, String fallback) {
        String owner = npub(npubOwner)
        simpleTypeService?.ensure(owner)
        steakos.helper.TypeCodeCatalog.requireCode(owner, family, value, fallback)
    }

    private static final List<String> GATES = ['IDEA', 'LAUNCH', 'RETIRE']
    private static final List<String> RECORD_KINDS = ['PATENT', 'COPYRIGHT', 'REGULATORY']
    private static final List<String> STAGES = ['ENGINEERING', 'QUOTE', 'SELL', 'PROCURE', 'MAKE', 'DELIVER', 'SERVICE']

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

    List<Map> gates(String npubOwner) {
        StageGate.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, gate: it.gate, siteNote: it.siteNote, gateStatus: it.gateStatus]
        }
    }

    Map addGate(String npubOwner, Map fields) {
        StageGate row = new StageGate(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            gate: code(npubOwner, 'development.gate', fields.gate, 'IDEA'),
            siteNote: fields.siteNote as String,
            gateStatus: oneOf(fields.gateStatus, ['OPEN', 'PASSED'], 'OPEN', 'status'),
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, gate: row.gate, siteNote: row.siteNote, gateStatus: row.gateStatus]
    }

    List<Map> records(String npubOwner) {
        IpRecord.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, recordKind: it.recordKind, citation: it.citation, reviewNote: it.reviewNote]
        }
    }

    Map addRecord(String npubOwner, Map fields) {
        IpRecord row = new IpRecord(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            recordKind: code(npubOwner, 'development.ip.kind', fields.recordKind, 'PATENT'),
            citation: fields.citation as String,
            reviewNote: fields.reviewNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, recordKind: row.recordKind, citation: row.citation, reviewNote: row.reviewNote]
    }

    List<Map> markets(String npubOwner) {
        TestMarket.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, planNote: it.planNote, resultNote: it.resultNote]
        }
    }

    Map addMarket(String npubOwner, Map fields) {
        TestMarket row = new TestMarket(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            planNote: fields.planNote as String,
            resultNote: fields.resultNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, planNote: row.planNote, resultNote: row.resultNote]
    }

    List<Map> warranties(String npubOwner) {
        WarrantyPolicy.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, termsNote: it.termsNote]
        }
    }

    Map addWarranty(String npubOwner, Map fields) {
        WarrantyPolicy row = new WarrantyPolicy(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            termsNote: fields.termsNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, termsNote: row.termsNote]
    }

    List<Map> recalls(String npubOwner) {
        RecallPolicy.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, strategyNote: it.strategyNote]
        }
    }

    Map addRecall(String npubOwner, Map fields) {
        RecallPolicy row = new RecallPolicy(
            npubOwner: npub(npubOwner),
            name: required(fields.name, 'name'),
            strategyNote: fields.strategyNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, strategyNote: row.strategyNote]
    }

    List<Map> authorities(String npubOwner) {
        DesignAuthority.findAllByNpubOwner(npub(npubOwner), [sort: 'stageName']).collect {
            [id: it.id, stageName: it.stageName, holder: it.holder, handoffNote: it.handoffNote]
        }
    }

    Map addAuthority(String npubOwner, Map fields) {
        DesignAuthority row = new DesignAuthority(
            npubOwner: npub(npubOwner),
            stageName: code(npubOwner, 'development.authority.stage', fields.stageName, 'ENGINEERING'),
            holder: required(fields.holder, 'holder'),
            handoffNote: fields.handoffNote as String,
            status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, stageName: row.stageName, holder: row.holder, handoffNote: row.handoffNote]
    }
}
