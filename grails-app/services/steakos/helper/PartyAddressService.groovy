// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors

package steakos.helper

import grails.gorm.transactions.Transactional

/**
 * Addresses on a customer or vendor. One Address class. Roles sit on the row.
 * Fields that only Gold shows are written only when the body contains them.
 */
class PartyAddressService {

    static final List<String> KINDS = ['CUSTOMER', 'VENDOR'].asImmutable()
    static final List<String> GOLD_FIELDS = [
            'street2', 'street3', 'street4', 'street5', 'street6',
            'building', 'room', 'lot', 'locality', 'region', 'county',
            'latitude', 'longitude'
    ].asImmutable()

    @Transactional(readOnly = true)
    List<Map> list(String npubOwner, String ownerKind, Long ownerId) {
        String npub = requireNpub(npubOwner)
        String kind = requireKind(ownerKind)
        if (!ownerId) throw new IllegalArgumentException('party is required')
        Address.findAllByNpubOwnerAndOwnerKindAndOwnerId(npub, kind, ownerId, [sort: 'id', order: 'asc'])
                .collect { toMap(it) }
    }

    @Transactional
    Map create(String npubOwner, String ownerKind, Long ownerId, Map fields) {
        String npub = requireNpub(npubOwner)
        String kind = requireKind(ownerKind)
        if (!ownerId) throw new IllegalArgumentException('party is required')
        requireRoles(fields)
        String street = required(fields?.street, 'street')
        String city = required(fields?.city, 'city')
        Countries country = country(fields?.countryCode)
        Address row = new Address(
                npubOwner: npub,
                ownerKind: kind,
                ownerId: ownerId,
                name: nameOf(fields, street, city),
                addressType: 'COMMERCIAL',
                street: street,
                streetNo: blank(fields?.streetNo),
                postalCode: blank(fields?.postalCode),
                city: city,
                country: country,
                active: true,
                roleBilling: flag(fields, 'roleBilling'),
                roleDelivery: flag(fields, 'roleDelivery'),
                roleRegistered: flag(fields, 'roleRegistered'),
                status: 'ACTIVE'
        )
        applyGold(row, fields)
        row.save(failOnError: true, flush: true)
        toMap(row)
    }

    @Transactional
    Map update(String npubOwner, String ownerKind, Long ownerId, Long addressId, Map fields) {
        Address row = load(npubOwner, ownerKind, ownerId, addressId)
        if (fields?.containsKey('street')) row.street = required(fields.street, 'street')
        if (fields?.containsKey('city')) row.city = required(fields.city, 'city')
        if (fields?.containsKey('streetNo')) row.streetNo = blank(fields.streetNo)
        if (fields?.containsKey('postalCode')) row.postalCode = blank(fields.postalCode)
        if (fields?.containsKey('countryCode')) row.country = country(fields.countryCode)
        if (fields?.containsKey('roleBilling') || fields?.containsKey('roleDelivery') || fields?.containsKey('roleRegistered')) {
            if (fields.containsKey('roleBilling')) row.roleBilling = flag(fields, 'roleBilling')
            if (fields.containsKey('roleDelivery')) row.roleDelivery = flag(fields, 'roleDelivery')
            if (fields.containsKey('roleRegistered')) row.roleRegistered = flag(fields, 'roleRegistered')
            if (!(row.roleBilling || row.roleDelivery || row.roleRegistered)) {
                throw new IllegalArgumentException('choose at least one role')
            }
        }
        applyGold(row, fields)
        if (fields?.containsKey('name') && fields.name?.toString()?.trim()) {
            row.name = fields.name.toString().trim()
        }
        row.save(failOnError: true, flush: true)
        toMap(row)
    }

    Map toMap(Address row) {
        if (!row) return null
        [
                id            : row.id,
                name          : row.name,
                street        : row.street,
                streetNo      : row.streetNo,
                street2       : row.street2,
                street3       : row.street3,
                street4       : row.street4,
                street5       : row.street5,
                street6       : row.street6,
                building      : row.building,
                room          : row.room,
                lot           : row.lot,
                locality      : row.locality,
                postalCode    : row.postalCode,
                city          : row.city,
                region        : row.region,
                county        : row.county,
                countryCode   : row.country?.code,
                countryName   : row.country?.name,
                latitude      : row.latitude,
                longitude     : row.longitude,
                ownerKind     : row.ownerKind,
                ownerId       : row.ownerId,
                roleBilling   : row.roleBilling == true,
                roleDelivery  : row.roleDelivery == true,
                roleRegistered: row.roleRegistered == true,
                line          : row.formatLine(),
        ]
    }

    private Address load(String npubOwner, String ownerKind, Long ownerId, Long addressId) {
        String npub = requireNpub(npubOwner)
        String kind = requireKind(ownerKind)
        Address row = Address.get(addressId)
        if (!row || row.npubOwner != npub || row.ownerKind != kind || row.ownerId != ownerId) {
            throw new IllegalArgumentException('address not found')
        }
        row
    }

    private void applyGold(Address row, Map fields) {
        if (!fields) return
        GOLD_FIELDS.each { String key ->
            if (!fields.containsKey(key)) return
            Object raw = fields[key]
            if (key == 'latitude' || key == 'longitude') {
                row[key] = (raw == null || raw.toString().trim() == '') ? null : (raw as BigDecimal)
            } else {
                row[key] = blank(raw)
            }
        }
    }

    private static Countries country(Object code) {
        String value = code?.toString()?.trim()?.toUpperCase()
        if (!value) throw new IllegalArgumentException('country is required')
        Countries found = Countries.findByCode(value)
        if (!found) throw new IllegalArgumentException('country not found')
        found
    }

    private static void requireRoles(Map fields) {
        if (!(flag(fields, 'roleBilling') || flag(fields, 'roleDelivery') || flag(fields, 'roleRegistered'))) {
            throw new IllegalArgumentException('choose at least one role')
        }
    }

    private static Boolean flag(Map fields, String key) {
        Object raw = fields?.get(key)
        raw == true || raw?.toString()?.equalsIgnoreCase('true')
    }

    private static String nameOf(Map fields, String street, String city) {
        String given = fields?.name?.toString()?.trim()
        if (given) return given
        [street, city].findAll { it }.join(', ')
    }

    private static String required(Object raw, String label) {
        String value = raw?.toString()?.trim()
        if (!value) throw new IllegalArgumentException("${label} is required")
        value
    }

    private static String blank(Object raw) {
        String value = raw?.toString()?.trim()
        value ?: null
    }

    private static String requireKind(String kind) {
        String value = kind?.toString()?.trim()?.toUpperCase()
        if (!(value in KINDS)) throw new IllegalArgumentException('party kind is required')
        value
    }

    private static String requireNpub(String n) {
        if (!n?.trim()) throw new IllegalArgumentException('npubOwner is required')
        n.trim()
    }
}
