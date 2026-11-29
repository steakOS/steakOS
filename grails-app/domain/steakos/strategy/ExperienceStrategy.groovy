// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A customer-experience strategy. APQC 1.2.8. */
@GrailsCompileStatic
class ExperienceStrategy implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String promiseNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		promiseNote nullable: true, maxSize: 4000
	}
	static mapping = { promiseNote type: 'text' }
}
