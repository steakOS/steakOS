// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.sales

import grails.gorm.transactions.Transactional

/** Registers for the Customers, go-to-Market, and CPQ desks. */
@Transactional
class SalesRoadmapService {

    steakos.helper.SimpleTypeService simpleTypeService

    private String npub(String npubOwner) {
        String n = npubOwner?.trim()
        if (!n) throw new IllegalArgumentException('company required')
        n
    }

    List<Map> channels(String npubOwner) {
        SalesChannel.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect { channel(it) }
    }

    Map addChannel(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        simpleTypeService?.ensure(owner)
        String mode = steakos.helper.TypeCodeCatalog.requireCode(owner, 'sales.channel.mode', fields.mode, 'FIELD')
        SalesChannel row = new SalesChannel(npubOwner: owner, name: required(fields.name), description: fields.description as String, mode: mode, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        channel(row)
    }

    List<Map> storefronts(String npubOwner) {
        Storefront.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect { store(it) }
    }

    Map addStorefront(String npubOwner, Map fields) {
        Storefront row = new Storefront(npubOwner: npub(npubOwner), name: required(fields.name), description: fields.description as String, url: fields.url as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        store(row)
    }

    List<Map> partners(String npubOwner) {
        SalesPartner.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect { partner(it) }
    }

    Map addPartner(String npubOwner, Map fields) {
        SalesPartner row = new SalesPartner(npubOwner: npub(npubOwner), name: required(fields.name), description: fields.description as String, role: fields.role as String, status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        partner(row)
    }

    List<Map> cpq(String npubOwner) {
        CpqConfiguration.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect { cpqRow(it) }
    }

    Map addCpq(String npubOwner, Map fields) {
        CpqConfiguration row = new CpqConfiguration(
                npubOwner: npub(npubOwner),
                name: required(fields.name),
                description: fields.description as String,
                customerId: fields.customerId ? fields.customerId as Long : null,
                choices: fields.choices as String,
                priceNote: fields.priceNote as String,
                status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        cpqRow(row)
    }

    private static String required(Object name) {
        String n = name?.toString()?.trim()
        if (!n) throw new IllegalArgumentException('name is required')
        n
    }

    private static Map channel(SalesChannel r) { [id: r.id, name: r.name, description: r.description, mode: r.mode] }
    private static Map store(Storefront r) { [id: r.id, name: r.name, description: r.description, url: r.url] }
    private static Map partner(SalesPartner r) { [id: r.id, name: r.name, description: r.description, role: r.role] }
    private static Map cpqRow(CpqConfiguration r) {
        [id: r.id, name: r.name, description: r.description, customerId: r.customerId, choices: r.choices, priceNote: r.priceNote]
    }
}
