// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.service

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Contacts waiting for a person. APQC 6.2. Not a routing engine. */
@GrailsCompileStatic
class ContactQueue implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String channel
	Integer waitingCount = 0
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		channel nullable: true, maxSize: 64
		waitingCount nullable: true, min: 0
	}
}
