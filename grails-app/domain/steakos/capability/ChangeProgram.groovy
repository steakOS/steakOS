// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A change program in one phase. APQC 13.4. Not an edit of the process catalogue. */
@GrailsCompileStatic
class ChangeProgram implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	/** PLAN | DESIGN | IMPLEMENT | SUSTAIN */
	String phase = 'PLAN'
	String currentNote
	String futureNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		phase nullable: false, blank: false, maxSize: 32, validator: steakos.helper.TypeCodeCatalog.check('capability.change.phase')
		currentNote nullable: true, maxSize: 4000
		futureNote nullable: true, maxSize: 4000
	}
	static mapping = {
		currentNote type: 'text'
		futureNote type: 'text'
	}
}
