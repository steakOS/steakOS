// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A finding about the company itself. APQC 1.1.3. Not a ledger read. */
@GrailsCompileStatic
class InternalAssessment implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	/** ORGANIZATION OPERATIONS PROCESS_BASELINE SYSTEMS FINANCIAL COMPETENCY */
	String assessmentKind
	String finding
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		assessmentKind nullable: false, blank: false, maxSize: 32, inList: ['ORGANIZATION', 'OPERATIONS', 'PROCESS_BASELINE', 'SYSTEMS', 'FINANCIAL', 'COMPETENCY']
		finding nullable: true, maxSize: 4000
	}
	static mapping = { finding type: 'text' }
}
