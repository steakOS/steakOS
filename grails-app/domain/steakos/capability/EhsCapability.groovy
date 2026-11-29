// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** What the company can do under an EHS program. APQC 13.7. Not a training course. */
@GrailsCompileStatic
class EhsCapability implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	Long programId
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		programId nullable: false
		note nullable: true, maxSize: 4000
	}
	static mapping = {
		note type: 'text'
	}
}
