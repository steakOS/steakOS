// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.delivery

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** Whether the delivery system run is going. */
@GrailsCompileStatic
class DeliveryRun implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	String reference
	String runState = 'STOPPED'
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		reference nullable: true, maxSize: 128
		runState nullable: false, inList: ['RUNNING', 'STOPPED']
	}
}
