// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** An EHS program. APQC 13.7.2. The aim note can name sustainability. Not a filing. */
@GrailsCompileStatic
class EhsProgram implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	Long standardId
	/** DRAFT | ACTIVE */
	String programStatus = 'DRAFT'
	String aimNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		standardId nullable: true
		programStatus nullable: false, blank: false, maxSize: 32, inList: ['DRAFT', 'ACTIVE']
		aimNote nullable: true, maxSize: 4000
	}
	static mapping = {
		aimNote type: 'text'
	}
}
