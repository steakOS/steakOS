// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.strategy

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A strategy message inside or outside the company. APQC 1.2.9. Not a send. */
@GrailsCompileStatic
class StrategyMessage implements NpubOwned, AccessControl, Classifiable, Serializable {
	/** INTERNAL | EXTERNAL */
	String audience = 'INTERNAL'
	String messageNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		audience nullable: false, blank: false, maxSize: 32, validator: steakos.helper.TypeCodeCatalog.check('strategy.message.audience')
		messageNote nullable: false, blank: false, maxSize: 4000
	}
	static mapping = { messageNote type: 'text' }
}
