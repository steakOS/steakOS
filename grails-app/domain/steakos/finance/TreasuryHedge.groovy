// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.finance

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A hedge note on the treasury desk. Not a trading system. */
@GrailsCompileStatic
class TreasuryHedge implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String instrument
	String notional
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		instrument nullable: true, maxSize: 128
		notional nullable: true, maxSize: 64
		note nullable: true, maxSize: 4000
	}
}
