// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.human

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** One workforce number the company wrote down. APQC 7.7.7–7.7.8. */
@GrailsCompileStatic
class WorkforceMeasure implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String period
	String measureValue
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		period nullable: true, maxSize: 32
		measureValue nullable: true, maxSize: 64
	}
}
