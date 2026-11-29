// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A knowledge-management strategy note. APQC 13.5. Not a content store. */
@GrailsCompileStatic
class KnowledgeCapability implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String strategyNote
	String gapNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		strategyNote nullable: true, maxSize: 4000
		gapNote nullable: true, maxSize: 4000
	}
	static mapping = {
		strategyNote type: 'text'
		gapNote type: 'text'
	}
}
