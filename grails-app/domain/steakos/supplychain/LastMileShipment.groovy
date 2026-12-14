// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** The last hand-off of a shipment. APQC 4.4.2–4.4.5. Not a carrier network. */
@GrailsCompileStatic
class LastMileShipment implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String destination
	String note
	/** Own promise. Not copied from the order. */
	Date promiseOnOrder
	/** Filled later from proof of delivery or tracking. */
	Date arrivalAt
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		destination nullable: true, maxSize: 255
		note nullable: true, maxSize: 4000
		promiseOnOrder nullable: true
		arrivalAt nullable: true
	}
}
