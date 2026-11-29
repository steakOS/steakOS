// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.digital

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** What a change board decided. Does not change the IT change status. */
@GrailsCompileStatic
class ChangeBoardDecision implements NpubOwned, AccessControl, Classifiable, Serializable {
	Long boardId
	Long changeId
	/** APPROVE | DEFER | REJECT */
	String outcome = 'DEFER'
	String note
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		boardId nullable: false
		changeId nullable: true
		outcome nullable: false, blank: false, maxSize: 32, inList: ['APPROVE', 'DEFER', 'REJECT']
		note nullable: true, maxSize: 4000
	}
	static mapping = {
		note type: 'text'
	}
}
