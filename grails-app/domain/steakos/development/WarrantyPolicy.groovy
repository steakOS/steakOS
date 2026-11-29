// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.development

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Warranty terms. APQC 2.3.4. Does not open a claim. */
@GrailsCompileStatic
class WarrantyPolicy implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String termsNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		termsNote nullable: true, maxSize: 4000
	}
	static mapping = { termsNote type: 'text' }
}
