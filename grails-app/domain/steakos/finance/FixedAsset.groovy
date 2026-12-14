// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.finance

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A named fixed asset. Depreciation is recorded as runs, not calculated here. */
@GrailsCompileStatic
class FixedAsset implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String description
	BigDecimal cost
	Integer usefulLifeMonths
	Long bomLineId
	Long siteId
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		description nullable: true, maxSize: 4000
		cost nullable: true
		usefulLifeMonths nullable: true, min: 1
		bomLineId nullable: true
		siteId nullable: true
	}
}
