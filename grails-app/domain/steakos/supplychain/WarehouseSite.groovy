// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** One warehouse. It may name the warehouse that coordinates the set. APQC 4.4.3. */
@GrailsCompileStatic
class WarehouseSite implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String site
	String coordinatesWith
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		site nullable: true, maxSize: 255
		coordinatesWith nullable: true, maxSize: 255
	}
}
