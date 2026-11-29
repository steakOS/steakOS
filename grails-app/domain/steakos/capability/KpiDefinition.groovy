// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A named KPI in the fabric. APQC 13.6. Not a live catalogue tile. */
@GrailsCompileStatic
class KpiDefinition implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String processNote
	String target
	String unit
	String benchmarkNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		processNote nullable: true, maxSize: 255
		target nullable: true, maxSize: 128
		unit nullable: true, maxSize: 64
		benchmarkNote nullable: true, maxSize: 4000
	}
	static mapping = {
		benchmarkNote type: 'text'
	}
}
