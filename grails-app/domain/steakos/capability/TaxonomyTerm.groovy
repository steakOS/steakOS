// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A term, an optional parent, and where the record lives. Not a content-rail tag. */
@GrailsCompileStatic
class TaxonomyTerm implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	Long parentId
	String systemOfRecord
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		parentId nullable: true
		systemOfRecord nullable: true, maxSize: 255
	}
}
