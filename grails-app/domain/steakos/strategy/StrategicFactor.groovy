// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A typed external factor. APQC 1.1.1.3–1.1.1.10. The score is typed. */
@GrailsCompileStatic
class StrategicFactor implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	/** ECONOMIC POLITICAL TECHNOLOGY DEMOGRAPHIC SOCIAL ECOLOGICAL IP IP_ACQUISITION */
	String factorType
	String score
	String unitName
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		factorType nullable: false, blank: false, maxSize: 32, inList: ['ECONOMIC', 'POLITICAL', 'TECHNOLOGY', 'DEMOGRAPHIC', 'SOCIAL', 'ECOLOGICAL', 'IP', 'IP_ACQUISITION']
		score nullable: true, maxSize: 64
		unitName nullable: true, maxSize: 255
	}
}
