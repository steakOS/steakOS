// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** An improvement you name. APQC 13.1.5. Not an improvement project. */
@GrailsCompileStatic
class ProcessImprovement implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String processName
	String actionNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		processName nullable: true, maxSize: 255
		actionNote nullable: true, maxSize: 4000
	}
	static mapping = {
		actionNote type: 'text'
	}
}
