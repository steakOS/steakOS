// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.digital

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** An architecture choice and a roadmap note. APQC 8.2.3. Not a model. */
@GrailsCompileStatic
class ArchitectureDecision implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	Long principleId
	String choice
	String roadmapNote
	/** PROPOSED | ACCEPTED */
	String decisionStatus = 'PROPOSED'
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		principleId nullable: true
		choice nullable: true, maxSize: 4000
		roadmapNote nullable: true, maxSize: 4000
		decisionStatus nullable: false, blank: false, maxSize: 32, inList: ['PROPOSED', 'ACCEPTED']
	}
	static mapping = {
		choice type: 'text'
		roadmapNote type: 'text'
	}
}
