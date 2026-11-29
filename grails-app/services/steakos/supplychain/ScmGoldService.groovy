// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.gorm.transactions.Transactional
import steakos.delivery.DeliveryRun
import steakos.delivery.ResourceDispatch
import steakos.production.BillOfMaterials

/** Delivery runs, dispatches, SLA credits, installed configurations, and iBOM starts. */
@Transactional
class ScmGoldService {

    ScmBomService scmBomService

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

    List<Map> runs(String npubOwner) {
        DeliveryRun.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, reference: it.reference, runState: it.runState]
        }
    }

    Map addRun(String npubOwner, Map fields) {
        String state = (fields.runState ?: 'STOPPED').toString().toUpperCase()
        if (!(state in ['RUNNING', 'STOPPED'])) throw new IllegalArgumentException('run state must be RUNNING or STOPPED')
        DeliveryRun row = new DeliveryRun(npubOwner: npub(npubOwner), name: required(fields.name), reference: fields.reference as String, runState: state, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, reference: row.reference, runState: row.runState]
    }

    List<Map> dispatches(String npubOwner) {
        ResourceDispatch.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, name: it.name, resources: it.resources, note: it.note]
        }
    }

    Map addDispatch(String npubOwner, Map fields) {
        ResourceDispatch row = new ResourceDispatch(
                npubOwner: npub(npubOwner),
                name: required(fields.name),
                resources: required(fields.resources),
                note: fields.note as String,
                status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, resources: row.resources, note: row.note]
    }

    List<Map> credits(String npubOwner) {
        SlaCredit.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, tier: it.tier, creditAmount: it.creditAmount, note: it.note]
        }
    }

    Map addCredit(String npubOwner, Map fields) {
        SlaCredit row = new SlaCredit(
                npubOwner: npub(npubOwner),
                name: required(fields.name),
                tier: fields.tier as String,
                creditAmount: fields.creditAmount as String,
                note: fields.note as String,
                status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, tier: row.tier, creditAmount: row.creditAmount, note: row.note]
    }

    List<Map> installed(String npubOwner) {
        InstalledConfiguration.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, site: it.site, note: it.note, bomId: it.bomId]
        }
    }

    Map addInstalled(String npubOwner, Map fields) {
        InstalledConfiguration row = new InstalledConfiguration(
                npubOwner: npub(npubOwner),
                name: required(fields.name),
                site: fields.site as String,
                note: fields.note as String,
                bomId: fields.bomId ? fields.bomId as Long : null,
                status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, site: row.site, note: row.note, bomId: row.bomId]
    }

    List<Map> iboms(String npubOwner) {
        BillOfMaterials.findAllByNpubOwnerAndBomStage(npub(npubOwner), 'IBOM', [sort: 'name']).collect {
            [id: it.id, name: it.name, bomStage: it.bomStage, structureLevel: it.structureLevel]
        }
    }

    Map addIbom(String npubOwner, Map fields) {
        BillOfMaterials bom = scmBomService.createBom(npub(npubOwner), fields + [bomStage: 'IBOM'])
        [id: bom.id, name: bom.name, bomStage: bom.bomStage, structureLevel: bom.structureLevel]
    }
}
