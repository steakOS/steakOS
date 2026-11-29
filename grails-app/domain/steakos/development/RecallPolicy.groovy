// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.development

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A recall strategy. APQC 2.3.5. Does not open a recall. */
@GrailsCompileStatic
class RecallPolicy implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String strategyNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		strategyNote nullable: true, maxSize: 4000
	}
	static mapping = { strategyNote type: 'text' }
}
