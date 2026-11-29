// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Demand for a period and the materials that cover it. APQC 4.1.2–4.1.3. */
@GrailsCompileStatic
class DemandPlan implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String period
	String demandNote
	String materialsNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		period nullable: true, maxSize: 32
		demandNote nullable: true, maxSize: 4000
		materialsNote nullable: true, maxSize: 4000
	}
}
