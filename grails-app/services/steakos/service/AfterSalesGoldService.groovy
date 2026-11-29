// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.service

import grails.gorm.transactions.Transactional

/** Field jobs, recalls, and contact queues on the After-sales desk. */
@Transactional
class AfterSalesGoldService {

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

    List<Map> jobs(String npubOwner) {
        FieldJob.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, site: it.site, whenNote: it.whenNote, jobState: it.jobState]
        }
    }

    Map addJob(String npubOwner, Map fields) {
        String state = (fields.jobState ?: 'SCHEDULED').toString().toUpperCase()
        if (!(state in ['SCHEDULED', 'ON_SITE', 'DONE'])) throw new IllegalArgumentException('job state must be SCHEDULED, ON_SITE, or DONE')
        FieldJob row = new FieldJob(npubOwner: npub(npubOwner), name: required(fields.name), site: fields.site as String, whenNote: fields.whenNote as String, jobState: state, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, site: row.site, whenNote: row.whenNote, jobState: row.jobState]
    }

    List<Map> recalls(String npubOwner) {
        ProductRecall.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, productNote: it.productNote, hazardNote: it.hazardNote, recallState: it.recallState]
        }
    }

    Map addRecall(String npubOwner, Map fields) {
        String state = (fields.recallState ?: 'INITIATED').toString().toUpperCase()
        if (!(state in ['INITIATED', 'COMMUNICATING', 'CLOSED'])) throw new IllegalArgumentException('recall state must be INITIATED, COMMUNICATING, or CLOSED')
        ProductRecall row = new ProductRecall(npubOwner: npub(npubOwner), name: required(fields.name), productNote: fields.productNote as String, hazardNote: fields.hazardNote as String, recallState: state, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, productNote: row.productNote, hazardNote: row.hazardNote, recallState: row.recallState]
    }

    List<Map> queues(String npubOwner) {
        ContactQueue.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, channel: it.channel, waitingCount: it.waitingCount]
        }
    }

    Map addQueue(String npubOwner, Map fields) {
        Integer waiting = 0
        if (fields.waitingCount != null && fields.waitingCount.toString().trim()) {
            waiting = fields.waitingCount as Integer
        }
        ContactQueue row = new ContactQueue(npubOwner: npub(npubOwner), name: required(fields.name), channel: fields.channel as String, waitingCount: waiting, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, channel: row.channel, waitingCount: row.waitingCount]
    }
}
