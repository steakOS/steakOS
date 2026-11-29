// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.service

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A product recall. APQC 6.4. Not a regulatory filing. */
@GrailsCompileStatic
class ProductRecall implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String productNote
	String hazardNote
	String recallState = 'INITIATED'
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		productNote nullable: true, maxSize: 255
		hazardNote nullable: true, maxSize: 4000
		recallState nullable: false, inList: ['INITIATED', 'COMMUNICATING', 'CLOSED']
	}
}
