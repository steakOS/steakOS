// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.sales

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A named partner in the go-to-market network. */
@GrailsCompileStatic
class SalesPartner implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String description
	String role
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		description nullable: true, maxSize: 4000
		role nullable: true, maxSize: 128
	}
}
