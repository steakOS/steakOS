// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.sales

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A named configure-price-quote. Not a pricing-rules engine. */
@GrailsCompileStatic
class CpqConfiguration implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String description
	Long customerId
	String choices
	String priceNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		description nullable: true, maxSize: 4000
		customerId nullable: true
		choices nullable: true, maxSize: 4000
		priceNote nullable: true, maxSize: 255
	}
	static mapping = {
		choices type: 'text'
	}
}
