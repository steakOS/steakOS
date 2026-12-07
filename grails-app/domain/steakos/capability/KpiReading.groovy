// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A value you type for a KPI. Not pulled from desk counts. */
@GrailsCompileStatic
class KpiReading implements NpubOwned, AccessControl, Classifiable, Serializable {
	/** Legacy parent on KpiDefinition. Left as stored. New readings use standardRefId. */
	Long kpiId
	/** Parent Standard. Set when the reading is created on the Standards desk. */
	Long standardRefId
	String period
	String readingValue
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		kpiId nullable: true
		standardRefId nullable: true
		period nullable: true, maxSize: 64
		readingValue nullable: true, maxSize: 128
	}
}
