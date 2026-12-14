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

package steakos.agents

import grails.compiler.GrailsCompileStatic
import groovy.transform.EqualsAndHashCode
import groovy.transform.ToString

/**
 * Company-owned switch for a future agent automation.
 * Natural key is npubOwner + desk + family + code. No lifecycle states.
 */
@GrailsCompileStatic
@EqualsAndHashCode(includes = 'npubOwner,desk,family,code')
@ToString(includes = 'npubOwner,desk,family,code,enabled', includeNames = true, includePackage = false)
class DeskSwitch implements Serializable {

	private static final long serialVersionUID = 1L

	/** Company that owns this switch. */
	String npubOwner

	/** Desk the switch applies to. */
	String desk

	/** Type-code family id. Null when the switch is not family-scoped. */
	String family

	/** Type code within the family. Null when the switch is not code-scoped. */
	String code

	Boolean enabled = Boolean.FALSE

	static constraints = {
		npubOwner nullable: false, blank: false, maxSize: 200, unique: ['desk', 'family', 'code']
		desk nullable: false, blank: false, maxSize: 40
		family nullable: true, maxSize: 80
		code nullable: true, maxSize: 40
		enabled nullable: false
	}

	static mapping = {
		table 'desk_switch'
		enabled defaultValue: 'false'
	}
}
