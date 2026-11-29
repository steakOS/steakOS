// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Ordered way to make something. APQC 4.3.2, not a named PCF process. */
@GrailsCompileStatic
class ProductionRoute implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String productNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		productNote nullable: true, maxSize: 255
	}
}
