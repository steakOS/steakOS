// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** The enterprise quality system as a named requirement. APQC 13.3.4. Not an audit. */
@GrailsCompileStatic
class QualitySystem implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String requirementNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		requirementNote nullable: true, maxSize: 4000
	}
	static mapping = {
		requirementNote type: 'text'
	}
}
