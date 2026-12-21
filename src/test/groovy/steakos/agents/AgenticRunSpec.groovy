// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.agents

import spock.lang.Specification

class AgenticRunSpec extends Specification {

    def "pickup is NEW, OPEN, or IN_PROGRESS only"() {
        expect:
        AgenticRun.pickup('NEW')
        AgenticRun.pickup('OPEN')
        AgenticRun.pickup('IN_PROGRESS')
        !AgenticRun.pickup('AI:new')
        !AgenticRun.pickup('DONE')
        !AgenticRun.pickup(null)
        AgenticRun.continueAi('AI:new')
        AgenticRun.continueAi('AI:stuck')
        !AgenticRun.continueAi('AI:waiting-go')
        !AgenticRun.continueAi('AI:done')
        !AgenticRun.continueAi('OPEN')
    }

    def "duration is min:sec"() {
        expect:
        AgenticRun.duration(0) == '0:00'
        AgenticRun.duration(1500) == '0:01'
        AgenticRun.duration(90_000) == '1:30'
    }

    def "a halted run is stuck"() {
        expect:
        AgenticRun.closeStatus(true) == 'AI:stuck'
        AgenticRun.closeStatus(false) == 'AI:done'
    }
}
