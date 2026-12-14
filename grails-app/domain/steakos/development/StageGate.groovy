// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.development

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A life-cycle gate. APQC 2.1.2. Does not retire a catalogue item. */
@GrailsCompileStatic
class StageGate implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	/** IDEA | LAUNCH | RETIRE */
	String gate = 'IDEA'
	String siteNote
	/** OPEN | PASSED */
	String gateStatus = 'OPEN'
	Long standardId
	Long quoteId
	String authorityStage
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		gate nullable: false, blank: false, maxSize: 32, validator: steakos.helper.TypeCodeCatalog.check('development.gate')
		siteNote nullable: true, maxSize: 255
		gateStatus nullable: false, blank: false, maxSize: 32, inList: ['OPEN', 'PASSED']
		standardId nullable: true
		quoteId nullable: true
		authorityStage nullable: true, maxSize: 32
	}
}
