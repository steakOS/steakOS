// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** What was installed at a site. The bill itself stays an iBOM. */
@GrailsCompileStatic
class InstalledConfiguration implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String site
	String note
	Long bomId
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		site nullable: true, maxSize: 255
		note nullable: true, maxSize: 4000
		bomId nullable: true
	}
}
