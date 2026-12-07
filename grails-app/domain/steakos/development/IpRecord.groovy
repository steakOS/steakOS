// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.development

import grails.compiler.GrailsCompileStatic
import steakos.traits.*

/** A patent, copyright, or regulatory requirement. APQC 2.1.3. Not a filing. */
@GrailsCompileStatic
class IpRecord implements NpubOwned, AccessControl, Classifiable, Serializable {
	String name
	/** PATENT | COPYRIGHT | REGULATORY */
	String recordKind
	String citation
	String reviewNote
	static constraints = {
		DomainTraitConstraints.applyNpubOwned(delegate)
		DomainTraitConstraints.applyAccessControl(delegate)
		DomainTraitConstraints.applyClassifiable(delegate)
		name nullable: false, blank: false, maxSize: 255
		recordKind nullable: false, blank: false, maxSize: 32, validator: steakos.helper.TypeCodeCatalog.check('development.ip.kind')
		citation nullable: true, maxSize: 255
		reviewNote nullable: true, maxSize: 4000
	}
	static mapping = { reviewNote type: 'text' }
}
