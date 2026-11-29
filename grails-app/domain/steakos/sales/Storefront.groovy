// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.sales

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Showroom or other customer-facing outlet. */
@GrailsCompileStatic
class Storefront implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String description
	String url
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		description nullable: true, maxSize: 4000
		url nullable: true, maxSize: 512
	}
}
