// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.helper

import grails.gorm.transactions.Transactional
import steakos.configuration.CompanyConfigService

/** Per-company type codes. Seeded once. Delete only when no row stores the code. */
@Transactional
class SimpleTypeService {

    CompanyConfigService companyConfigService

    private static final String SEEDED_KEY = 'catalog.typeCodesSeeded'

    void ensure(String npubOwner) {
        String npub = requireNpub(npubOwner)
        if (companyConfigService?.getBoolean(npub, SEEDED_KEY, false)) return
        TypeCodeCatalog.FAMILIES.each { Map family ->
            family.codes.each { Map code ->
                if (SimpleType.findByNpubOwnerAndFamilyAndCode(npub, family.id as String, code.code as String)) return
                new SimpleType(
                        npubOwner: npub,
                        family: family.id,
                        code: code.code,
                        name: code.name,
                        sortOrder: code.sortOrder as Integer,
                        enabled: true,
                        seeded: true,
                        status: 'ACTIVE'
                ).save(failOnError: true, flush: true)
            }
        }
        companyConfigService?.put(npub, SEEDED_KEY, 'true', 'catalog', 'boolean')
    }

    @Transactional(readOnly = true)
    List<Map> list(String npubOwner, String familyId, boolean enabledOnly) {
        String npub = requireNpub(npubOwner)
        List<SimpleType> rows = SimpleType.findAllByNpubOwnerAndFamily(npub, familyId, [sort: 'sortOrder', order: 'asc'])
        if (enabledOnly) rows = rows.findAll { it.enabled != false }
        rows.collect { toMap(it) }
    }

    List<Map> catalog(String npubOwner) {
        String npub = requireNpub(npubOwner)
        ensure(npub)
        TypeCodeCatalog.FAMILIES.collect { Map family ->
            [
                    id    : family.id,
                    label : family.label,
                    codes : list(npub, family.id as String, false),
            ]
        }
    }

    Map add(String npubOwner, String familyId, String code, String name) {
        String npub = requireNpub(npubOwner)
        ensure(npub)
        if (!TypeCodeCatalog.findFamily(familyId)) throw new IllegalArgumentException('unknown type family')
        String token = code?.trim()?.toUpperCase()
        if (!(token ==~ /[A-Z][A-Z0-9_]*/)) throw new IllegalArgumentException('code must be letters, digits, and underscores')
        if (SimpleType.findByNpubOwnerAndFamilyAndCode(npub, familyId, token)) {
            throw new IllegalArgumentException('code already exists')
        }
        String label = name?.trim()
        if (!label) throw new IllegalArgumentException('name is required')
        SimpleType row = new SimpleType(
                npubOwner: npub,
                family: familyId,
                code: token,
                name: label,
                sortOrder: nextOrder(npub, familyId),
                enabled: true,
                seeded: false,
                status: 'ACTIVE'
        )
        row.save(failOnError: true, flush: true)
        toMap(row)
    }

    Map setEnabled(String npubOwner, Long id, boolean enabled) {
        SimpleType row = load(npubOwner, id)
        row.enabled = enabled
        row.save(failOnError: true, flush: true)
        toMap(row)
    }

    void delete(String npubOwner, Long id) {
        String npub = requireNpub(npubOwner)
        SimpleType row = load(npub, id)
        int used = TypeCodeCatalog.countUsage(npub, row.family, row.code)
        if (used > 0) throw new IllegalArgumentException('code is in use')
        row.delete(flush: true)
    }

    Map toMap(SimpleType row) {
        [
                id      : row.id,
                family  : row.family,
                code    : row.code,
                name    : row.name,
                sortOrder: row.sortOrder,
                enabled : row.enabled != false,
                seeded  : row.seeded == true,
        ]
    }

    private SimpleType load(String npubOwner, Long id) {
        String npub = requireNpub(npubOwner)
        SimpleType row = SimpleType.get(id)
        if (!row || row.npubOwner != npub) throw new IllegalArgumentException('type code not found')
        row
    }

    private static int nextOrder(String npub, String familyId) {
        List<SimpleType> rows = SimpleType.findAllByNpubOwnerAndFamily(npub, familyId, [sort: 'sortOrder', order: 'desc', max: 1])
        rows ? ((rows[0].sortOrder ?: 0) + 1) : 0
    }

    private static String requireNpub(String n) {
        if (!n?.trim()) throw new IllegalArgumentException('company required')
        n.trim()
    }
}
