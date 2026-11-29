// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A business-unit strategy. APQC 1.2.7. The unit name does not create a company. */
@GrailsCompileStatic
class UnitStrategy implements NpubOwned, AccessControl, Classifiable, Serializable {
	String unitName
	String strategyNote
	String competencyNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		unitName nullable: false, blank: false, maxSize: 255
		strategyNote nullable: true, maxSize: 4000
		competencyNote nullable: true, maxSize: 4000
	}
	static mapping = {
		strategyNote type: 'text'
		competencyNote type: 'text'
	}
}
