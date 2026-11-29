// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.gorm.transactions.Transactional

/** Demand, master schedule, distribution, warehouses, and last mile. */
@Transactional
class ScmPlanService {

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

    List<Map> demands(String npubOwner) {
        DemandPlan.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, period: it.period, demandNote: it.demandNote, materialsNote: it.materialsNote]
        }
    }

    Map addDemand(String npubOwner, Map fields) {
        DemandPlan row = new DemandPlan(npubOwner: npub(npubOwner), name: required(fields.name), period: fields.period as String, demandNote: fields.demandNote as String, materialsNote: fields.materialsNote as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, period: row.period, demandNote: row.demandNote, materialsNote: row.materialsNote]
    }

    List<Map> schedules(String npubOwner) {
        MasterSchedule.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, period: it.period, itemNote: it.itemNote]
        }
    }

    Map addSchedule(String npubOwner, Map fields) {
        MasterSchedule row = new MasterSchedule(npubOwner: npub(npubOwner), name: required(fields.name), period: fields.period as String, itemNote: fields.itemNote as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, period: row.period, itemNote: row.itemNote]
    }

    List<Map> distributions(String npubOwner) {
        DistributionPlan.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, period: it.period, note: it.note]
        }
    }

    Map addDistribution(String npubOwner, Map fields) {
        DistributionPlan row = new DistributionPlan(npubOwner: npub(npubOwner), name: required(fields.name), period: fields.period as String, note: fields.note as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, period: row.period, note: row.note]
    }

    List<Map> warehouses(String npubOwner) {
        WarehouseSite.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, site: it.site, coordinatesWith: it.coordinatesWith]
        }
    }

    Map addWarehouse(String npubOwner, Map fields) {
        WarehouseSite row = new WarehouseSite(npubOwner: npub(npubOwner), name: required(fields.name), site: fields.site as String, coordinatesWith: fields.coordinatesWith as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, site: row.site, coordinatesWith: row.coordinatesWith]
    }

    List<Map> lastMiles(String npubOwner) {
        LastMileShipment.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, destination: it.destination, note: it.note]
        }
    }

    Map addLastMile(String npubOwner, Map fields) {
        LastMileShipment row = new LastMileShipment(npubOwner: npub(npubOwner), name: required(fields.name), destination: fields.destination as String, note: fields.note as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, destination: row.destination, note: row.note]
    }
}
