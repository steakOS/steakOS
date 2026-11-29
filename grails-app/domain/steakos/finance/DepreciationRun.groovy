// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.finance

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** One recorded depreciation amount for a period. */
@GrailsCompileStatic
class DepreciationRun implements NpubOwned, AccessControl, Classifiable, Serializable {
	Long fixedAssetId
	String period
	BigDecimal amount
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		fixedAssetId nullable: false
		period nullable: false, blank: false, maxSize: 16
		amount nullable: false
	}
}
