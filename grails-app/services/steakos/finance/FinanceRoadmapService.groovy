// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.finance

import grails.gorm.transactions.Transactional

/** Fixed assets, tax filings, and treasury hedges. */
@Transactional
class FinanceRoadmapService {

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

    List<Map> assets(String npubOwner) {
        FixedAsset.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, description: it.description, cost: it.cost, usefulLifeMonths: it.usefulLifeMonths]
        }
    }

    Map addAsset(String npubOwner, Map fields) {
        FixedAsset row = new FixedAsset(
                npubOwner: npub(npubOwner),
                name: required(fields.name),
                description: fields.description as String,
                cost: fields.cost ? new BigDecimal(fields.cost.toString()) : null,
                usefulLifeMonths: fields.usefulLifeMonths ? fields.usefulLifeMonths as Integer : null,
                status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, cost: row.cost, usefulLifeMonths: row.usefulLifeMonths]
    }

    List<Map> runs(String npubOwner) {
        DepreciationRun.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, fixedAssetId: it.fixedAssetId, period: it.period, amount: it.amount]
        }
    }

    Map addRun(String npubOwner, Map fields) {
        String owner = npub(npubOwner)
        Long assetId = fields.fixedAssetId as Long
        FixedAsset asset = FixedAsset.get(assetId)
        if (!asset || asset.npubOwner != owner) throw new IllegalArgumentException('fixed asset not found')
        DepreciationRun row = new DepreciationRun(
                npubOwner: owner,
                fixedAssetId: assetId,
                period: required(fields.period),
                amount: new BigDecimal((fields.amount ?: '0').toString()),
                status: 'POSTED')
        row.save(failOnError: true, flush: true)
        [id: row.id, fixedAssetId: row.fixedAssetId, period: row.period, amount: row.amount]
    }

    List<Map> filings(String npubOwner) {
        TaxFiling.findAllByNpubOwner(npub(npubOwner), [sort: 'id', order: 'desc']).collect {
            [id: it.id, name: it.name, period: it.period, filingState: it.filingState, note: it.note]
        }
    }

    Map addFiling(String npubOwner, Map fields) {
        String state = (fields.filingState ?: 'DRAFT').toString().toUpperCase()
        if (!(state in ['DRAFT', 'FILED'])) throw new IllegalArgumentException('filing state must be DRAFT or FILED')
        TaxFiling row = new TaxFiling(
                npubOwner: npub(npubOwner),
                name: required(fields.name),
                period: required(fields.period),
                filingState: state,
                note: fields.note as String,
                status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, period: row.period, filingState: row.filingState, note: row.note]
    }

    List<Map> hedges(String npubOwner) {
        TreasuryHedge.findAllByNpubOwner(npub(npubOwner), [sort: 'name']).collect {
            [id: it.id, name: it.name, instrument: it.instrument, notional: it.notional, note: it.note]
        }
    }

    Map addHedge(String npubOwner, Map fields) {
        TreasuryHedge row = new TreasuryHedge(
                npubOwner: npub(npubOwner),
                name: required(fields.name),
                instrument: fields.instrument as String,
                notional: fields.notional as String,
                note: fields.note as String,
                status: 'ACTIVE')
        row.save(failOnError: true, flush: true)
        [id: row.id, name: row.name, instrument: row.instrument, notional: row.notional, note: row.note]
    }
}
