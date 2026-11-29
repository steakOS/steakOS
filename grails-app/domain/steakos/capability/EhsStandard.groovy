// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A named EHS standard and its citation. Not a filing. */
@GrailsCompileStatic
class EhsStandard implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String citation
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		citation nullable: true, maxSize: 255
	}
}
