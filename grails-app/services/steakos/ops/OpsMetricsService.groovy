// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.ops

import groovy.util.logging.Slf4j
import steakos.version.ProductVersionService

import java.lang.management.ManagementFactory
import java.lang.management.MemoryMXBean
import java.lang.management.MemoryUsage
import java.lang.management.RuntimeMXBean
import java.lang.management.ThreadMXBean

/**
 * OBS-03 Phase 1 — lightweight Prometheus text without full Micrometer HTTP RED.
 * Prefix: steakos_ + standard jvm_* process_* names. Cardinality: no customer ids.
 */
@Slf4j
class OpsMetricsService {

    OpsHealthService opsHealthService
    ProductVersionService productVersionService

    String prometheusText() {
        StringBuilder sb = new StringBuilder(2048)
        RuntimeMXBean rt = ManagementFactory.runtimeMXBean
        MemoryMXBean mem = ManagementFactory.memoryMXBean
        ThreadMXBean threads = ManagementFactory.threadMXBean

        String ver = 'unknown'
        try {
            def info = productVersionService?.current()
            ver = info?.semVerLabel ?: info?.softwareVersion ?: 'unknown'
        } catch (ignored) {}
        ver = sanitizeLabel(ver)

        help(sb, 'steakos_info', 'steakOS build identity')
        type(sb, 'steakos_info', 'gauge')
        sb.append("steakos_info{version=\"${ver}\"} 1\n")

        Map ready
        try {
            ready = opsHealthService.readiness()
        } catch (Exception e) {
            ready = [status: 'DOWN']
        }
        int readyVal = ready.status == 'UP' ? 1 : (ready.status == 'DEGRADED' ? 0 : -1)
        help(sb, 'steakos_ready', '1=UP 0=DEGRADED -1=DOWN')
        type(sb, 'steakos_ready', 'gauge')
        sb.append("steakos_ready ${readyVal}\n")

        help(sb, 'process_uptime_seconds', 'JVM uptime')
        type(sb, 'process_uptime_seconds', 'gauge')
        sb.append("process_uptime_seconds ${(rt.uptime / 1000.0d)}\n")

        emitMemory(sb, mem.heapMemoryUsage, mem.nonHeapMemoryUsage)

        help(sb, 'jvm_threads_live', 'Live threads')
        type(sb, 'jvm_threads_live', 'gauge')
        sb.append("jvm_threads_live ${threads.threadCount}\n")
        help(sb, 'jvm_threads_daemon', 'Daemon threads')
        type(sb, 'jvm_threads_daemon', 'gauge')
        sb.append("jvm_threads_daemon ${threads.daemonThreadCount}\n")
        help(sb, 'jvm_threads_peak', 'Peak threads')
        type(sb, 'jvm_threads_peak', 'gauge')
        sb.append("jvm_threads_peak ${threads.peakThreadCount}\n")

        Runtime runtime = Runtime.runtime
        help(sb, 'steakos_available_processors', 'Available processors')
        type(sb, 'steakos_available_processors', 'gauge')
        sb.append("steakos_available_processors ${runtime.availableProcessors()}\n")

        return sb.toString()
    }

    /**
     * One HELP and one TYPE per metric. Heap and non-heap samples follow that pair.
     * Max is omitted for an area whose JVM reports no maximum.
     */
    private static void emitMemory(StringBuilder sb, MemoryUsage heap, MemoryUsage nonheap) {
        List<Map> areas = []
        if (heap) areas << [area: 'heap', usage: heap]
        if (nonheap) areas << [area: 'nonheap', usage: nonheap]
        if (!areas) return

        emitSeries(sb, 'jvm_memory_used_bytes', 'JVM memory used', areas) { MemoryUsage u -> u.used }
        emitSeries(sb, 'jvm_memory_committed_bytes', 'JVM memory committed', areas) { MemoryUsage u -> u.committed }
        List<Map> withMax = areas.findAll { ((MemoryUsage) it.usage).max >= 0 }
        if (withMax) {
            emitSeries(sb, 'jvm_memory_max_bytes', 'JVM memory max', withMax) { MemoryUsage u -> u.max }
        }
    }

    private static void emitSeries(StringBuilder sb, String name, String desc, List<Map> areas, Closure<Long> valueOf) {
        help(sb, name, desc)
        type(sb, name, 'gauge')
        areas.each { Map row ->
            String area = sanitizeLabel(row.area as String)
            long value = valueOf.call(row.usage as MemoryUsage)
            sb.append("${name}{area=\"${area}\"} ${value}\n")
        }
    }

    private static void help(StringBuilder sb, String name, String desc) {
        sb.append("# HELP ").append(name).append(' ').append(desc).append('\n')
    }

    private static void type(StringBuilder sb, String name, String t) {
        sb.append("# TYPE ").append(name).append(' ').append(t).append('\n')
    }

    private static String sanitizeLabel(String s) {
        if (!s) return ''
        s.replaceAll(/[^A-Za-z0-9_.:\\-]/, '_').take(64)
    }
}
