// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** What will be made in a period. APQC 4.1.4. Does not schedule a machine. */
@GrailsCompileStatic
class MasterSchedule implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String period
	String itemNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		period nullable: true, maxSize: 32
		itemNote nullable: true, maxSize: 4000
	}
}
