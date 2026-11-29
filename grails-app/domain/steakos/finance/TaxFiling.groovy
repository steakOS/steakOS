// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.finance

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A filing record. Not a tax calculation. */
@GrailsCompileStatic
class TaxFiling implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String period
	String filingState = 'DRAFT'
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		period nullable: false, blank: false, maxSize: 16
		filingState nullable: false, inList: ['DRAFT', 'FILED']
		note nullable: true, maxSize: 4000
	}
}
