// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.human

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Who completed a course. */
@GrailsCompileStatic
class TrainingRecord implements NpubOwned, AccessControl, Classifiable, Serializable {
	Long courseId
	String personName
	String completed = 'NO'
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		courseId nullable: false
		personName nullable: false, blank: false, maxSize: 255
		completed nullable: false, inList: ['NO', 'YES']
	}
}
