// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A control method on a quality system. APQC 13.3.1.3. Not an inspection result. */
@GrailsCompileStatic
class QualityControl implements NpubOwned, AccessControl, Classifiable, Serializable {
	Long systemId
	String method
	String sampleNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		systemId nullable: false
		method nullable: false, blank: false, maxSize: 255
		sampleNote nullable: true, maxSize: 4000
	}
	static mapping = {
		sampleNote type: 'text'
	}
}
