// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.digital

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A named change board and when it meets. APQC 8.6.3. Not an approval engine. */
@GrailsCompileStatic
class ChangeBoard implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String meetNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		meetNote nullable: true, maxSize: 4000
	}
	static mapping = {
		meetNote type: 'text'
	}
}
