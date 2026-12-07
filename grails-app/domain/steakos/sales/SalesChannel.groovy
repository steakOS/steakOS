// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.sales

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Field, digital, or outlet mode. */
@GrailsCompileStatic
class SalesChannel implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String description
	String mode = 'FIELD'
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		description nullable: true, maxSize: 4000
		mode nullable: false, blank: false, maxSize: 32, validator: steakos.helper.TypeCodeCatalog.check('sales.channel.mode')
	}
}
