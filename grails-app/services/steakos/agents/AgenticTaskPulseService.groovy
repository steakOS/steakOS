// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.agents

import grails.gorm.transactions.Transactional
import groovy.json.JsonSlurper
import groovy.util.logging.Slf4j
import jakarta.annotation.PostConstruct
import jakarta.annotation.PreDestroy
import steakos.configuration.CompanyConfigService
import steakos.core.Task
import steakos.generic.ContentCompanionService

import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * Every 10 seconds, pick agent-assigned tasks in OPEN, NEW, or IN_PROGRESS.
 * The Coordinator writes the run note and sets AI:new, then AI:working.
 * The assigned agent finishes AI:done or AI:stuck on the same note.
 */
@Slf4j
@Transactional
class AgenticTaskPulseService {

    private static final long STUCK_AFTER_MS = 120_000L
    private static final long CHAT_FRESH_MS = 20_000L
    private static final String SEEN = 'aic.seenAt'

    CompanyConfigService companyConfigService
    ContentCompanionService contentCompanionService
    AicBridgeService aicBridgeService

    private ScheduledExecutorService exec
    private final Map<Long, Long> started = Collections.synchronizedMap([:])
    private final Map<Long, Long> noteIds = Collections.synchronizedMap([:])

    @PostConstruct
    void start() {
        if (exec != null && !exec.isShutdown()) return
        exec = Executors.newSingleThreadScheduledExecutor({ r ->
            Thread t = new Thread(r, 'aic-task-pulse')
            t.daemon = true
            t
        })
        exec.scheduleAtFixedRate({
            try {
                Task.withNewTransaction {
                    pulse()
                }
            } catch (Throwable e) {
                log.warn('agentic pulse: {}', e.message)
            }
        }, 10, 10, TimeUnit.SECONDS)
    }

    @PreDestroy
    void stop() {
        exec?.shutdownNow()
    }

    void pulse() {
        List<Task> loose = Task.createCriteria().list {
            isNull('assigneeAgentId')
            inList('status', AgenticRun.AI_CONTINUE)
            maxResults(30)
        } as List<Task>
        loose.each { Task task ->
            try {
                if (!aicBridgeService?.backendReady(task.npubOwner)) return
                Agent catchAll = aicBridgeService.ensureCatchAll(task.npubOwner)
                if (!catchAll?.id) return
                task.assigneeAgentId = catchAll.id
                task.save(failOnError: true, flush: true)
                pickup(task)
            } catch (Exception e) {
                log.warn('catch-all {}: {}', task?.id, e.message)
            }
        }
        List<Task> due = Task.createCriteria().list {
            isNotNull('assigneeAgentId')
            inList('status', DevelopmentModeServicePickup.statuses())
            maxResults(30)
        } as List<Task>
        due.each { Task task ->
            try {
                pickup(task)
            } catch (Exception e) {
                log.warn('pickup {}: {}', task?.id, e.message)
            }
        }
        List<Task> working = Task.findAllByStatus(AgenticRun.WORKING, [max: 30])
        working.each { Task task ->
            try {
                stall(task)
            } catch (Exception e) {
                log.warn('stall {}: {}', task?.id, e.message)
            }
        }
    }

    /** Run open agent work for one company. Chat calls this when Hermes is up. */
    void nudge(String npub) {
        if (!npub || !aicBridgeService?.backendReady(npub)) return
        pulse()
    }

    void pickup(Task task) {
        boolean human = AgenticRun.pickup(task?.status)
        boolean ai = AgenticRun.continueAi(task?.status)
        if ((!human && !ai) || task?.assigneeAgentId == null) return
        if (aicBridgeService != null && !aicBridgeService.backendReady(task.npubOwner)) return
        Agent agent = Agent.get(task.assigneeAgentId)
        if (!agent || AicBridgeService.coordinatorKey(agent.agentKey)) return
        long startedAt = System.currentTimeMillis()
        task.status = AgenticRun.PICKED
        task.save(failOnError: true, flush: true)
        String stamp = new Date(startedAt).format('yyyy-MM-dd HH:mm:ss')
        def note = contentCompanionService.addBody(task.npubOwner, 'core', 'Task', task.id, [
                title   : 'Agent run',
                bodyText: "Picked up ${stamp} by ${agent.name}.",
        ])
        started[task.id] = startedAt
        noteIds[task.id] = note?.id
        task.status = AgenticRun.WORKING
        task.save(failOnError: true, flush: true)
        String prior = priorNotes(task)
        String reply = aicBridgeService.pushRun(task.npubOwner, [
                kind       : 'run',
                taskId     : task.id,
                name       : task.name,
                description: task.description,
                notes      : prior,
                agentKey   : agent.agentKey,
                agentName  : agent.name,
        ])
        Map parsed = parseReply(reply)
        if (parsed) {
            finish(task,
                    parsed.summary?.toString() ?: reply,
                    parsed.stuck == true || parsed.stuck?.toString() == 'true',
                    parsed.issues?.toString(),
                    (parsed.urls instanceof List) ? parsed.urls : [],
                    startedAt)
        }
    }

    /** Hermes posts the result of a run. */
    Map report(String npub, Long taskId, String summary, boolean stuck, String issues, List urls) {
        Task task = Task.get(taskId)
        if (!task || task.npubOwner != npub) throw new IllegalArgumentException('task not found')
        long start = started[task.id] ?: System.currentTimeMillis()
        finish(task, summary, stuck, issues, urls ?: [], start)
        [ok: true, status: task.status]
    }

    private void stall(Task task) {
        Long start = started[task.id]
        if (start == null) return
        if (System.currentTimeMillis() - start < STUCK_AFTER_MS) return
        finish(task, 'No result from the agent.', true, 'The run did not finish.', [], start)
    }

    private void finish(Task task, String summary, boolean stuck, String issues, List urls, long startedAt) {
        if (!(task.status in [AgenticRun.PICKED, AgenticRun.WORKING])) return
        long took = System.currentTimeMillis() - startedAt
        String block = [
                '',
                "Summary: ${summary ?: ''}",
                "Took ${AgenticRun.duration(took)}.",
                issues ? "Open: ${issues}" : 'Open: none.',
        ].join('\n')
        Long noteId = noteIds.remove(task.id)
        started.remove(task.id)
        if (noteId && contentCompanionService) {
            def existing = contentCompanionService.get(noteId, task.npubOwner)
            String prior = existing?.bodyText ?: ''
            contentCompanionService.update(noteId, task.npubOwner, [bodyText: prior + block])
        }
        (urls ?: []).each { raw ->
            String url = raw?.toString()?.trim()
            if (!url) return
            contentCompanionService.addLink(task.npubOwner, 'core', 'Task', task.id, [url: url, title: url])
        }
        task.status = AgenticRun.closeStatus(stuck)
        task.save(failOnError: true, flush: true)
        remind(task, summary)
    }

    private void remind(Task task, String summary) {
        String seen = companyConfigService?.getString(task.npubOwner, SEEN, null)
        long at = seen?.isLong() ? seen.toLong() : 0L
        if (System.currentTimeMillis() - at > CHAT_FRESH_MS) return
        aicBridgeService?.appendChat(task.npubOwner,
                AicBridgeService.closeLoop("Task ${task.id} is ${task.status}. ${summary ?: ''}".trim()))
    }

    private String priorNotes(Task task) {
        if (!contentCompanionService) return ''
        Map rail = contentCompanionService.rail(task.npubOwner, 'core', 'Task', task.id, null)
        List items = rail?.items ?: []
        items.collect { item ->
            if (item.channel == 'LINK') return item.url
            item.bodyText
        }.findAll { it }.join('\n')
    }

    private static Map parseReply(String reply) {
        if (!reply?.trim()?.startsWith('{')) return null
        try {
            def parsed = new JsonSlurper().parseText(reply)
            return parsed instanceof Map ? (parsed as Map) : null
        } catch (Exception ignored) {
            return null
        }
    }
}

/** Keeps the pickup list next to the pulse without a circular import in the criteria. */
class DevelopmentModeServicePickup {
    static List<String> statuses() {
        steakos.configuration.DevelopmentModeService.AGENT_PICKUP_STATUSES + AgenticRun.AI_CONTINUE
    }
}
