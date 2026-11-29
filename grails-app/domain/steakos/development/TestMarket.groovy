// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.development

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A test-market plan and result. APQC 2.3.2. Does not run a trial. */
@GrailsCompileStatic
class TestMarket implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String planNote
	String resultNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		planNote nullable: true, maxSize: 4000
		resultNote nullable: true, maxSize: 4000
	}
	static mapping = {
		planNote type: 'text'
		resultNote type: 'text'
	}
}
