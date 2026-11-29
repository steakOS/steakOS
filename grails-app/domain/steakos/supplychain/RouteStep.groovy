// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.supplychain

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** One step on a routing. */
@GrailsCompileStatic
class RouteStep implements NpubOwned, AccessControl, Classifiable, Serializable {
	Long routeId
	Integer sequenceNo
	String workCenter
	String instruction
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		routeId nullable: false
		sequenceNo nullable: false, min: 1
		workCenter nullable: true, maxSize: 128
		instruction nullable: true, maxSize: 4000
	}
}
