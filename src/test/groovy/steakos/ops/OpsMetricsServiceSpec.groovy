// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.ops

import spock.lang.Specification

class OpsMetricsServiceSpec extends Specification {

    def "prometheus text has one HELP and one TYPE per metric"() {
        when:
        String text = new OpsMetricsService().prometheusText()
        List<String> lines = text.readLines()

        then:
        !text.contains('process_files_open_hint')
        metricNames(lines, '# HELP').countBy { it }.every { name, n -> n == 1 }
        metricNames(lines, '# TYPE').countBy { it }.every { name, n -> n == 1 }
        metricNames(lines, '# HELP') == metricNames(lines, '# TYPE')

        and:
        samplesFollowSingleDeclaration(lines, 'jvm_memory_used_bytes')
        samplesFollowSingleDeclaration(lines, 'jvm_memory_committed_bytes')
        samplesFollowSingleDeclaration(lines, 'steakos_available_processors')
        lineAfterType(lines, 'jvm_memory_used_bytes').contains('area="heap"')
        lines[indexOfType(lines, 'jvm_memory_used_bytes') + 2].contains('area="nonheap"')
        lineAfterType(lines, 'jvm_memory_committed_bytes').contains('area="heap"')
        lines[indexOfType(lines, 'jvm_memory_committed_bytes') + 2].contains('area="nonheap"')
        lineAfterType(lines, 'steakos_available_processors').startsWith('steakos_available_processors ')
        typeLine(lines, 'steakos_available_processors') == '# TYPE steakos_available_processors gauge'
    }

    private static List<String> metricNames(List<String> lines, String prefix) {
        lines.findAll { it.startsWith(prefix + ' ') }.collect { it.split(' ')[2] }
    }

    private static int indexOfType(List<String> lines, String name) {
        lines.findIndexOf { it == "# TYPE ${name} gauge" }
    }

    private static String typeLine(List<String> lines, String name) {
        lines[indexOfType(lines, name)]
    }

    private static String lineAfterType(List<String> lines, String name) {
        lines[indexOfType(lines, name) + 1]
    }

    private static boolean samplesFollowSingleDeclaration(List<String> lines, String name) {
        int helpAt = lines.findIndexOf { it.startsWith("# HELP ${name} ") }
        int typeAt = indexOfType(lines, name)
        helpAt >= 0 && typeAt == helpAt + 1 && lines[typeAt + 1].startsWith(name)
    }
}
