// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.gorm.transactions.Transactional

/** Routing steps and MES reports for the shop floor. */
@Transactional
class ScmShopService {

    private String npub(String npubOwner) {
        String n = npubOwner?.trim()
        if (!n) throw new IllegalArgumentException('company required')
        n
    }

    private static String required(Object name) {
        String n = name?.toString()?.trim()
        if (!n) throw new IllegalArgumentException('name is required')
        n
    }

    List<Map> routes(String npubOwner) {
        ProductionRoute.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, productNote: it.productNote]
        }
    }

    Map addRoute(String npubOwner, Map fields) {
        ProductionRoute row = new ProductionRoute(npubOwner: npub(npubOwner), name: required(fields.name), productNote: fields.productNote as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, productNote: row.productNote]
    }

    List<Map> steps(String npubOwner) {
        RouteStep.findAllByNpubOwner(npub(npubOwner), [sort: 'sequenceNo']).collect {
            [id: it.id, routeId: it.routeId, sequenceNo: it.sequenceNo, workCenter: it.workCenter, instruction: it.instruction]
        }
    }

    Map addStep(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long routeId = fields.routeId as Long
        ProductionRoute route = ProductionRoute.get(routeId)
        if (!route || route.npubOwner != owner) throw new IllegalArgumentException('routing not found')
        Integer seq = fields.sequenceNo ? fields.sequenceNo as Integer : 1
        RouteStep row = new RouteStep(npubOwner: owner, routeId: routeId, sequenceNo: seq, workCenter: fields.workCenter as String, instruction: fields.instruction as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, routeId: row.routeId, sequenceNo: row.sequenceNo, workCenter: row.workCenter, instruction: row.instruction]
    }

    List<Map> reports(String npubOwner) {
        MesReport.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, routeStepId: it.routeStepId, reportState: it.reportState, note: it.note]
        }
    }

    Map addReport(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long stepId = fields.routeStepId as Long
        RouteStep step = RouteStep.get(stepId)
        if (!step || step.npubOwner != owner) throw new IllegalArgumentException('route step not found')
        String state = (fields.reportState ?: 'STARTED').toString().toUpperCase()
        if (!(state in ['STARTED', 'DONE'])) throw new IllegalArgumentException('report state must be STARTED or DONE')
        MesReport row = new MesReport(npubOwner: owner, routeStepId: stepId, reportState: state, note: fields.note as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, routeStepId: row.routeStepId, reportState: row.reportState, note: row.note]
    }
}
