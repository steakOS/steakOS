// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Where finished goods should sit. APQC 4.1.5–4.1.7. */
@GrailsCompileStatic
class DistributionPlan implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String period
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		period nullable: true, maxSize: 32
		note nullable: true, maxSize: 4000
	}
}
