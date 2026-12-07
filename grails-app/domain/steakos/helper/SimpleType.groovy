// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package steakos.helper

import grails.compiler.GrailsCompileStatic
import groovy.transform.EqualsAndHashCode
import groovy.transform.ToString
import steakos.traits.Classifiable
import steakos.traits.DomainTraitConstraints

/**
 * Generic type control system.
 * Skeleton domain — id/name/description + decided traits (D8).
 * See docs/domain classes/steakos app/CORE-DOMAIN-CONCEPT.md
 */
@GrailsCompileStatic
@EqualsAndHashCode(includes = 'name')
@ToString(includes = 'name', includeNames = true, includePackage = false)
class SimpleType implements Classifiable, Serializable {

	private static final long serialVersionUID = 1L

	/** Company that owns this code. */
	String npubOwner

	/** Which dropdown, for example sales.channel.mode. */
	String family

	/** Stable value stored on the business row. */
	String code

	String name
	String description

	Integer sortOrder = 0

	Boolean enabled = Boolean.TRUE

	/** True when steakOS inserted this code. False when an admin added it. */
	Boolean seeded = Boolean.FALSE

	static constraints = {
		DomainTraitConstraints.applyClassifiable(delegate)
		npubOwner nullable: false, blank: false, maxSize: 200
		family nullable: false, blank: false, maxSize: 64
		code nullable: false, blank: false, maxSize: 32, matches: /[A-Z][A-Z0-9_]*/, unique: ['npubOwner', 'family']
		name nullable: false, blank: false, maxSize: 255
		description nullable: true, maxSize: 4000
		sortOrder nullable: true
		enabled nullable: true
		seeded nullable: true
	}

	static mapping = {
		description type: 'text'
	}
}
