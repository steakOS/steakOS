// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.agents

import steakos.configuration.DevelopmentModeService

/** Pure rules for one agentic task run. */
final class AgenticRun {

    static final String WORKING = 'AI:working'
    static final String DONE = 'AI:done'
    static final String STUCK = 'AI:stuck'
    static final String PICKED = 'AI:new'

    private AgenticRun() {}

    static boolean pickup(String status) {
        status != null && DevelopmentModeService.AGENT_PICKUP_STATUSES.contains(status.toString().trim())
    }

    /** min:sec, at least 0:00. */
    static String duration(long millis) {
        long sec = Math.max(0L, (long) (millis / 1000L))
        long mins = (long) (sec / 60L)
        long rem = (long) (sec % 60L)
        "${mins}:${rem < 10 ? '0' : ''}${rem}"
    }

    static String closeStatus(boolean stuck) {
        stuck ? STUCK : DONE
    }
}
