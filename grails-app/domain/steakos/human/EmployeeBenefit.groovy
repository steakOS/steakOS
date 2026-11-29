// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.human

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A benefit offer. BITCOIN does not send coins. APQC 7.5.2. */
@GrailsCompileStatic
class EmployeeBenefit implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String payForm = 'FIAT'
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		payForm nullable: false, inList: ['FIAT', 'BITCOIN']
		note nullable: true, maxSize: 4000
	}
}
