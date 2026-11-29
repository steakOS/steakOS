// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A shop-floor report that a step started or finished. Not an APQC process. */
@GrailsCompileStatic
class MesReport implements NpubOwned, AccessControl, Classifiable, Serializable {
	Long routeStepId
	String reportState = 'STARTED'
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		routeStepId nullable: false
		reportState nullable: false, inList: ['STARTED', 'DONE']
		note nullable: true, maxSize: 4000
	}
}
