// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.capability

import steakos.agents.Agent
import steakos.human.HRFile

/** An item assignee is empty, an active employee, or an active agent. */
class ProjectItemAssignee {

    static void check(String npub, String human, Long agentId) {
        if (!human && !agentId) return
        if (agentId) {
            Agent agent = Agent.get(agentId)
            String status = agent?.agentStatus ?: agent?.status
            if (!agent || agent.npubOwner != npub || status != 'ACTIVE' || agent.agentKey == 'aic') {
                throw new IllegalArgumentException('assignee must be an active agent')
            }
        }
        if (human) {
            String token = human.startsWith('user:') ? human.substring('user:'.length()) : human
            boolean employee = HRFile.findAllByNpubOwnerAndEmploymentStatus(npub, 'ACTIVE').any { HRFile file ->
                file.username == token || file.personRef == token || file.personRef == human
            }
            if (!employee) throw new IllegalArgumentException('assignee must be an active employee')
        }
    }
}
