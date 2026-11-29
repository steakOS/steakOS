// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.development

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Who holds design authority for a stage the bill of materials does not store. APQC 2.3.3. */
@GrailsCompileStatic
class DesignAuthority implements NpubOwned, AccessControl, Classifiable, Serializable {
	/** ENGINEERING QUOTE SELL PROCURE MAKE DELIVER SERVICE */
	String stageName
	String holder
	String handoffNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		stageName nullable: false, blank: false, maxSize: 32, inList: ['ENGINEERING', 'QUOTE', 'SELL', 'PROCURE', 'MAKE', 'DELIVER', 'SERVICE']
		holder nullable: false, blank: false, maxSize: 255
		handoffNote nullable: true, maxSize: 4000
	}
	static mapping = { handoffNote type: 'text' }
}
