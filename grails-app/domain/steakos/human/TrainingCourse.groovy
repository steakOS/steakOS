// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.human

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A named course. APQC 7.3.4. Not a learning system. */
@GrailsCompileStatic
class TrainingCourse implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String description
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		description nullable: true, maxSize: 4000
	}
}
