// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A reading you type against a process name. APQC 13.1.4.3. Not a calculated score. */
@GrailsCompileStatic
class ProcessMeasure implements NpubOwned, AccessControl, Classifiable, Serializable {
	String processName
	String measureName
	String measureValue
	String period
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		processName nullable: false, blank: false, maxSize: 255
		measureName nullable: false, blank: false, maxSize: 255
		measureValue nullable: true, maxSize: 128
		period nullable: true, maxSize: 64
	}
}
