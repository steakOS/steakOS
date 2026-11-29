// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A restructuring note. APQC 1.1.5. Does not open a company or a second set of books. */
@GrailsCompileStatic
class RestructureProject implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	/** OPPORTUNITY DUE_DILIGENCE ACQUISITION MERGER DEMERGER DIVESTITURE */
	String dealKind
	String impactNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		dealKind nullable: false, blank: false, maxSize: 32, inList: ['OPPORTUNITY', 'DUE_DILIGENCE', 'ACQUISITION', 'MERGER', 'DEMERGER', 'DIVESTITURE']
		impactNote nullable: true, maxSize: 4000
	}
	static mapping = { impactNote type: 'text' }
}
