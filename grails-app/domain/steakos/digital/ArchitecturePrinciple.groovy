// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.digital

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A published architecture principle. APQC 8.2.3.1. Not a diagram. */
@GrailsCompileStatic
class ArchitecturePrinciple implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String statement
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		statement nullable: true, maxSize: 4000
	}
	static mapping = {
		statement type: 'text'
	}
}
