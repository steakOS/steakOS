// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** An initiative phase. APQC 1.3. Does not start a project. */
@GrailsCompileStatic
class StrategicInitiative implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	/** SELECT RANK MEASURE REVIEW REFINE */
	String phase = 'SELECT'
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		phase nullable: false, blank: false, maxSize: 32, inList: ['SELECT', 'RANK', 'MEASURE', 'REVIEW', 'REFINE']
		note nullable: true, maxSize: 4000
	}
	static mapping = { note type: 'text' }
}
