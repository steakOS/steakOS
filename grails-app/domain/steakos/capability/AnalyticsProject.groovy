// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A hypothesis and a report note. APQC 13.8. Not a model run. */
@GrailsCompileStatic
class AnalyticsProject implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String hypothesis
	String modelNote
	String reportNote
	/** DRAFT | REPORTED */
	String projectStatus = 'DRAFT'
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		hypothesis nullable: true, maxSize: 4000
		modelNote nullable: true, maxSize: 4000
		reportNote nullable: true, maxSize: 4000
		projectStatus nullable: false, blank: false, maxSize: 32, inList: ['DRAFT', 'REPORTED']
	}
	static mapping = {
		hypothesis type: 'text'
		modelNote type: 'text'
		reportNote type: 'text'
	}
}
