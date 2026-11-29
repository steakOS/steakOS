// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.delivery

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** One dispatch that names more than one resource. */
@GrailsCompileStatic
class ResourceDispatch implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String resources
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		resources nullable: false, blank: false, maxSize: 1000
		note nullable: true, maxSize: 4000
	}
}
