// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A business model and its governance note. APQC 1.4. Not a change workflow. */
@GrailsCompileStatic
class BusinessModel implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String variantNote
	String governanceNote
	/** DRAFT | ACCEPTED */
	String modelStatus = 'DRAFT'
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		variantNote nullable: true, maxSize: 4000
		governanceNote nullable: true, maxSize: 4000
		modelStatus nullable: false, blank: false, maxSize: 32, inList: ['DRAFT', 'ACCEPTED']
	}
	static mapping = {
		variantNote type: 'text'
		governanceNote type: 'text'
	}
}
