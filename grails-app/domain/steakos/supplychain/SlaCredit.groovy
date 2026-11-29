// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** An SLA credit note. It does not post to the ledger. */
@GrailsCompileStatic
class SlaCredit implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String tier
	String creditAmount
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		tier nullable: true, maxSize: 64
		creditAmount nullable: true, maxSize: 64
		note nullable: true, maxSize: 4000
	}
}
