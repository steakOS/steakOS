// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.service

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A scheduled visit to the product. APQC 6.3.2.3.2. Not a mobile workforce system. */
@GrailsCompileStatic
class FieldJob implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String site
	String whenNote
	String jobState = 'SCHEDULED'
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		site nullable: true, maxSize: 255
		whenNote nullable: true, maxSize: 128
		jobState nullable: false, inList: ['SCHEDULED', 'ON_SITE', 'DONE']
	}
}
