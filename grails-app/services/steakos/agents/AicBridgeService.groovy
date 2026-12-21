// SPDX-License-Identifier: Apache-2.0
// Copyright 2026 The steakOS Authors
package steakos.agents

import grails.gorm.transactions.Transactional
import groovy.json.JsonOutput
import groovy.util.logging.Slf4j
import steakos.agent.AgentTokenService
import steakos.configuration.CompanyConfigService
import steakos.core.Task

/**
 * Agentic intelligence coordinator (AIC). Screen name Coordinator.
 * steakOS is the record. Hermes is a mirror. The AIC does not do domain work.
 */
@Slf4j
@Transactional
class AicBridgeService {

    static final String AGENT_KEY = 'aic'
    static final String CATCH_ALL_KEY = 'catch-all'
    static final String SCREEN_NAME = 'Coordinator'
    static final String FOLLOW = 'Anything else?'
    static final String CONFIGURE = 'Hermes is not connected. Configure the Hermes agent connection on Integrations first, then send this again.'
    static final String OFFER = 'This needs more time than a reply. May I add it to the task list? Reply yes to add it.'
    static final String KEY_BASE_URL = 'hermes.baseUrl'
    static final String KEY_LIVE = 'hermes.live'
    static final String KEY_AGENT_AI = 'hermes.agentAi'
    static final String KEY_DISPATCHES = 'aic.dispatches'
    static final String KEY_CHAT = 'aic.chat'
    static final String KEY_PENDING = 'aic.pending'
    static final String KEY_TOKEN_ONCE = 'aic.tokenOnce'

    private static final int CAP = 40
    private static final int PUSH_TIMEOUT_MS = 1500
    private static final Set<String> CLOSED = ['DONE', 'CANCELLED'] as Set
    private static final Set<String> MUTATING = [
            'create', 'add', 'change', 'update', 'delete', 'remove', 'post', 'issue',
            'write', 'send', 'settle', 'pay', 'cancel', 'rename', 'drop', 'record',
            'book', 'hire', 'order',
            'erstellen', 'anlegen', 'hinzufügen', 'hinzufuegen', 'ändern', 'aendern', 'aktualisieren',
            'löschen', 'loeschen', 'entfernen', 'schreiben', 'senden', 'buchen', 'zahlen', 'bezahlen',
            'stornieren', 'umbenennen', 'einstellen', 'bestellen',
            'crear', 'añadir', 'anadir', 'agregar', 'cambiar', 'actualizar', 'borrar', 'eliminar',
            'escribir', 'enviar', 'pagar', 'liquidar', 'cancelar', 'registrar', 'contratar', 'pedir',
            'criar', 'adicionar', 'mudar', 'alterar', 'atualizar', 'apagar', 'excluir', 'escrever',
            'pagar', 'contratar',
            'tạo', 'tao', 'thêm', 'them', 'đổi', 'doi', 'sửa', 'sua', 'xóa', 'xoa', 'xoá', 'gửi', 'gui',
            'trả', 'tra', 'hủy', 'huy',
    ] as Set

    private static final Set<String> DANGER = [
            'delete', 'remove', 'drop', 'settle', 'pay', 'cancel',
            'löschen', 'loeschen', 'entfernen', 'zahlen', 'bezahlen', 'stornieren',
            'borrar', 'eliminar', 'pagar', 'liquidar', 'cancelar',
            'apagar', 'excluir', 'remover',
            'xóa', 'xoa', 'xoá', 'hủy', 'huy',
    ] as Set

    private static final Set<String> AFFIRM = [
            'yes', 'y', 'ok', 'okay', 'confirm',
            'ja', 'bestätigen', 'bestaetigen',
            'sí', 'si', 'vale',
            'sim',
            'có', 'co', 'vâng', 'vang',
    ] as Set

    private static final Set<String> DECLINE = [
            'no', 'nope', 'stop',
            'nein', 'abbrechen',
            'não', 'nao',
            'không', 'khong',
    ] as Set

    /** Non-Latin tokens. Word splitting does not separate these. */
    private static final Set<String> MUTATING_MARKS = ['作成', '追加', '変更', '更新', '削除', '支払', 'キャンセル', 'हटा', 'भुगतान', 'जोड़', 'बना'] as Set
    private static final Set<String> DANGER_MARKS = ['削除', '支払', 'キャンセル', 'हटा', 'भुगतान'] as Set
    private static final Set<String> AFFIRM_MARKS = ['はい', '確認', 'हाँ', 'हां'] as Set
    private static final Set<String> DECLINE_MARKS = ['いいえ', 'नहीं'] as Set

    /** Words that name the product or the question, not a specialist. */
    private static final Set<String> NOISE = [
            'steakos', 'database', 'table', 'tables', 'many', 'exist', 'exists',
            'right', 'count', 'what', 'when', 'where', 'which', 'there', 'this',
            'that', 'with', 'from', 'have', 'does', 'about', 'please',
    ] as Set

    CompanyConfigService companyConfigService
    AgAgentService agAgentService
    AgentTokenService agentTokenService
    AgenticTaskPulseService agenticTaskPulseService

    private final Map<String, Long> probeAt = Collections.synchronizedMap([:])
    private final Map<String, Boolean> probeOk = Collections.synchronizedMap([:])

    static boolean coordinatorKey(String agentKey) {
        AGENT_KEY.equalsIgnoreCase(agentKey?.toString()?.trim())
    }

    /** A task still counts as work while it is not done or cancelled. */
    static boolean openTask(String status) {
        String s = status?.toString()?.trim()?.toUpperCase()
        s && !(s in CLOSED)
    }

    /**
     * Split active agents into busy and idle. The AIC itself is neither.
     * agents: maps with id, agentKey, agentStatus, hiveId
     * openAgentIds: assignee ids that still have an open task
     */
    /** A write, change, or delete needs a task. A question does not. */
    static boolean mutating(String text) {
        hits(text, MUTATING, MUTATING_MARKS)
    }

    /** Delete or payment. Ask before a task is opened. */
    static boolean needsConfirm(String text) {
        hits(text, DANGER, DANGER_MARKS)
    }

    static boolean affirms(String text) {
        List<String> tokens = words(text)
        tokens && tokens.size() <= 3 && !hits(text, DECLINE, DECLINE_MARKS) && hits(text, AFFIRM, AFFIRM_MARKS)
    }

    static boolean declines(String text) {
        List<String> tokens = words(text)
        tokens && tokens.size() <= 3 && hits(text, DECLINE, DECLINE_MARKS) && !hits(text, AFFIRM, AFFIRM_MARKS)
    }

    static boolean retryCommand(String text) {
        '/retry'.equalsIgnoreCase(text?.trim())
    }

    /** Short hello. Names only what is down, and offers /retry. */
    static String greeting(boolean coordinator, boolean token, boolean gateway) {
        if (coordinator && token && gateway) {
            return 'Hello. Connections are open. I am ready to start working.'
        }
        List<String> down = []
        if (!coordinator) down << 'Coordinator'
        if (!token) down << 'Hermes token'
        if (!gateway) down << 'Hermes gateway'
        String what = down.join(', ')
        String verb = down.size() == 1 ? 'is' : 'are'
        return "Hello. ${what} ${verb} not connected. Type /retry to try again."
    }

    private static List<String> words(String text) {
        text?.toLowerCase(java.util.Locale.ROOT)?.split(/[^\p{L}\p{N}]+/)?.findAll { it } ?: []
    }

    private static boolean hits(String text, Set<String> tokens, Set<String> marks) {
        List<String> found = words(text)
        if (found.any { tokens.contains(it) }) return true
        String lower = text?.toLowerCase(java.util.Locale.ROOT) ?: ''
        marks.any { lower.contains(it) }
    }

    /**
     * Next idle agent whose name, key, or task context shares a word with the request.
     * When {@code requireMatch} is true, a zero score returns null instead of an unrelated agent.
     */
    static Map choose(List<Map> idle, String text, boolean requireMatch = false) {
        List<Map> pool = (idle ?: []).findAll { !coordinatorKey(it.agentKey as String) }
        if (!pool) return null
        List<String> keys = words(text).findAll { it.length() > 3 && !NOISE.contains(it) }
        Map best = null
        int bestScore = -1
        pool.each { Map agent ->
            String hay = "${agent.name} ${agent.agentKey} ${agent.taskContext}".toLowerCase(java.util.Locale.ROOT)
            int score = keys.count { String word -> hay.contains(word) }
            if (score > bestScore) {
                best = agent
                bestScore = score
            }
        }
        if (requireMatch && bestScore <= 0) {
            return pool.find { CATCH_ALL_KEY.equalsIgnoreCase(it.agentKey?.toString()) }
        }
        best
    }

    /** A direction to the Coordinator itself, not a specialist. */
    static boolean wakeCommand(String text) {
        List<String> tokens = words(text)
        tokens.contains('wake') || tokens.contains('aufwachen') || tokens.contains('wach')
    }

    /** The person is finished with this turn. */
    static boolean doneChatting(String text) {
        String t = text?.trim()?.toLowerCase(java.util.Locale.ROOT)
        t in ["that's all", 'thats all', 'nothing else', 'all good', "that's it", 'thats it']
    }

    /**
     * Prompt the person pastes into Hermes. The token is null when it must not be shown again.
     * Includes the poll loop: Hermes must keep calling the inbox or the chat window waits forever.
     */
    static String hermesPrompt(String address, String token, String botName = 'BBQbot') {
        String bot = botName?.trim() ?: 'BBQbot'
        String site = address?.trim() ?: 'http://127.0.0.1:6060'
        String bearer = token?.trim() ?: '<Coordinator token>'
        String secret = token?.trim()
                ? "Coordinator token: ${token.trim()}"
                : 'A Coordinator token already exists and is not shown again. Ask for a new prompt if Hermes does not have it.'
        """You are setting up Hermes for steakOS.

steakOS address: ${site}
${secret}

Install Hermes on this same machine, or on another machine that can reach ${site}. On this machine Hermes may call http://127.0.0.1:6060 instead. The Hermes API port is not the chat. steakOS does not push chat lines to you.

Do these four things, in order:
1. Create a bot for steakOS. The default name is ${bot}. If I rename it in this prompt, use that name.
2. Ask me which chat channel to use. Telegram and WhatsApp are examples. Use my answer.
3. Create a Hermes profile named ${bot} and a chatbot on that channel so I can talk to Hermes directly.
4. Store the Coordinator token on that profile and start a poll that never stops. Every 15 seconds run this and nothing else until the next tick:

   curl -sS -H "Authorization: Bearer ${bearer}" ${site}/api/agent/aic/inbox

   The JSON is {"lines":[...]}. Each line has "text". Fetching the inbox takes those lines. Do not fetch twice for the same turn.
   If lines is empty, stay quiet. Do not send a message to the channel and do not post a reply.
   If lines is not empty, answer each text. Use the active steakOS agents when the work needs them. Answer in the thread when you can. Create a steakOS task only when I ask for a record, a person must approve, or the work will still be going after this reply.
   Post one reply per line. The text is only the words the person should read. Do not include the Hermes banner, box drawing, resume command, session id, title, duration, or message count. Then:

   curl -sS -X POST -H "Authorization: Bearer ${bearer}" -H "Content-Type: application/json" -d '{"text":"<your reply>"}' ${site}/api/agent/aic/reply

   Keep this poll running after setup. A cron or a loop every 15 seconds is required. Without it the steakOS chat stays on "Waiting for Hermes."
"""
    }

    /**
     * Keep the words Hermes spoke. Drop the CLI card, the echoed query, startup, and reasoning panels.
     */
    static String plainHermesReply(String raw) {
        if (!raw?.trim()) return ''
        List<String> kept = []
        boolean resume = false
        boolean query = false
        boolean inboxEcho = false
        boolean skipPanel = false
        raw.readLines().each { String line ->
            String trimmed = line?.trim() ?: ''
            if (!trimmed) {
                if (query) query = false
                if (!skipPanel && kept && kept.last()) kept << ''
                return
            }
            if (trimmed.toLowerCase().startsWith('query:')) {
                query = true
                return
            }
            if (query) return
            if (trimmed.equalsIgnoreCase('Inbox line:')) {
                inboxEcho = true
                return
            }
            if (inboxEcho) {
                inboxEcho = false
                return
            }
            if (trimmed.toLowerCase().startsWith('initializing agent')) return
            if (trimmed.toLowerCase().startsWith('resume this session')) {
                resume = true
                return
            }
            if (resume) {
                if (trimmed.startsWith('hermes ') || trimmed.startsWith('hermes\t')) return
                resume = false
            }
            if (trimmed ==~ /(?i)(Session|Title|Duration|Messages):\s+.*/) return
            boolean border = trimmed ==~ /.*[┌┐└┘╭╮╰╯├┤┬┴┼│┃║─━═].*/
            boolean panelTitle = trimmed ==~ /(?i).*(Reasoning|Tool|Executing|Command|Running).*/
            if (border && panelTitle) {
                skipPanel = true
                return
            }
            if (skipPanel) {
                if (border && trimmed ==~ /[└╰].*[┘╯]/) skipPanel = false
                return
            }
            if (border && (trimmed ==~ /[┌╭└╰].*[┐╮┘╯]/ || trimmed.replaceAll(/[\u2500-\u257F\u2580-\u259F│┃║╭╮╰╯┌┐└┘─━═\s]/, '').isEmpty())) {
                return
            }
            String withoutFrame = trimmed.replaceAll(/[\u2500-\u257F\u2580-\u259F│┃║╭╮╰╯┌┐└┘─━═\s]+/, '')
            if (!withoutFrame) return
            if (withoutFrame.equalsIgnoreCase('Hermes') || withoutFrame == '☤Hermes') return
            String inner = line.replaceAll(/^[\s│┃║]+/, '').replaceAll(/[\s│┃║]+$/, '').trim()
            if (!inner) return
            if (inner.replaceAll(/[\u2500-\u257F─━═\-]+/, '').trim().isEmpty()) return
            kept << inner
        }
        kept.join('\n').replaceAll(/\n{3,}/, '\n\n').trim()
    }

    private static List<Map> forDisplay(List<Map> log) {
        if (!log) return []
        log.collect { Map line ->
            if (line?.role == 'coordinator' && line.text) {
                Map copy = new LinkedHashMap(line)
                String plain = plainHermesReply(line.text.toString())
                if (!plain) return null
                copy.text = plain
                return copy
            }
            line
        }.findAll { it }
    }

    static String closeLoop(String reply) {
        String text = reply?.toString()?.trim() ?: ''
        if (!text) return FOLLOW
        if (text.endsWith(FOLLOW)) return text
        if (text == CONFIGURE || text == OFFER) return text
        if (text.startsWith('This would delete or pay.')) return text
        return text + '\n\n' + FOLLOW
    }

    /**
     * A task count the Coordinator answers itself.
     * @return {@code done}, {@code open} (not DONE), or null
     */
    static String taskCountKind(String text) {
        List<String> tokens = words(text)
        boolean asks = (tokens.contains('how') && tokens.contains('many')) || tokens.contains('count')
        boolean aboutTasks = tokens.contains('task') || tokens.contains('tasks')
        if (!asks || !aboutTasks) return null
        if (tokens.contains('not') && tokens.contains('done')) return 'open'
        if (tokens.contains('done')) return 'done'
        null
    }

    /** How many tables are in this database. The Coordinator answers this itself. */
    static boolean tableCountQuestion(String text) {
        List<String> tokens = words(text)
        boolean asks = (tokens.contains('how') && tokens.contains('many')) || tokens.contains('count')
        boolean tables = tokens.contains('table') || tokens.contains('tables')
        asks && tables
    }

    static Map splitRoster(List<Map> agents, Set<Long> openAgentIds) {
        List<Map> busy = []
        List<Map> idle = []
        (agents ?: []).each { Map agent ->
            if (coordinatorKey(agent.agentKey as String)) return
            String st = agent.agentStatus?.toString()?.toUpperCase()
            if (st != 'ACTIVE') return
            Long id = agent.id as Long
            if (id != null && openAgentIds?.contains(id)) {
                busy << agent
            } else {
                idle << agent
            }
        }
        [busy: busy, idle: idle]
    }

    Map connect(String npub, String baseUrl) {
        String url = normalizeUrl(baseUrl)
        if (!url) {
            throw new IllegalArgumentException('Hermes box address is required')
        }
        boolean live = probe(url)
        companyConfigService.put(npub, KEY_BASE_URL, url, 'hermes', 'string')
        companyConfigService.put(npub, KEY_LIVE, live ? 'true' : 'false', 'hermes', 'boolean')
        Agent aic = live ? ensureActive(npub) : pause(npub)
        if (live) {
            push(npub, [kind: 'mirror', roster: mirror(npub)])
        }
        status(npub) + [agent: aic ? agAgentService.toMap(aic) : null, connected: live]
    }

    Map disconnect(String npub) {
        companyConfigService.put(npub, KEY_LIVE, 'false', 'hermes', 'boolean')
        pause(npub)
        status(npub)
    }

    boolean agentAi(String npub) {
        companyConfigService?.getBoolean(npub, KEY_AGENT_AI, false)
    }

    /**
     * Turn the company switch on or off. Turning on always mints a new Coordinator token
     * when {@code rotate} is true, and returns the prompt that contains it.
     */
    Map setAgentAi(String npub, boolean on, boolean rotate, String address, String actor) {
        if (!on) {
            companyConfigService.put(npub, KEY_AGENT_AI, 'false', 'hermes', 'boolean')
            return [agentAi: false, prompt: null, address: address]
        }
        companyConfigService.put(npub, KEY_AGENT_AI, 'true', 'hermes', 'boolean')
        Agent aic = ensureActive(npub)
        String token = null
        if (rotate || !coordinatorTokenPresent()) {
            revokeCoordinatorTokens()
            Map minted = agentTokenService?.mintForCoordinator(aic?.id, npub, actor ?: 'admin')
            token = minted?.token?.toString()
        }
        [
                agentAi   : true,
                prompt    : hermesPrompt(address, token),
                address   : address,
                tokenShown: token != null,
        ]
    }

    /** User lines Hermes has not taken yet. */
    Map inbox(String npub) {
        requireAgentAi(npub)
        List<Map> log = chatLog(npub)
        List<Map> pending = log.findAll { it.role == 'user' && it.taken == false && it.text }
        pending.each { Map line -> line.taken = true }
        if (pending) {
            companyConfigService.putJson(npub, KEY_CHAT, log.takeRight(CAP), 'hermes')
        }
        [lines: pending.collect { [text: it.text, at: it.at] }]
    }

    /** Hermes posts one reply into the same thread. */
    Map postReply(String npub, String text) {
        requireAgentAi(npub)
        String said = plainHermesReply(text?.toString())
        if (!said) throw new IllegalArgumentException('reply text is required')
        appendChat(npub, said)
        [ok: true]
    }

    Map status(String npub) {
        if (!agentAi(npub)) {
            return [
                    agentAi : false,
                    live    : false,
                    fullName: 'agentic intelligence coordinator (AIC)',
                    name    : SCREEN_NAME,
                    agentKey: AGENT_KEY,
                    busy    : [],
                    idle    : [],
                    chat    : [],
            ]
        }
        expireReads(npub)
        releaseWaiting(npub)
        snapshot(npub)
    }

    private Map snapshot(String npub) {
        boolean live = companyConfigService.getBoolean(npub, KEY_LIVE, false)
        String url = companyConfigService.getString(npub, KEY_BASE_URL, null)
        Agent aic = Agent.findByNpubOwnerAndAgentKey(npub, AGENT_KEY)
        if (aic?.agentStatus != 'ACTIVE') {
            live = false
        }
        List<Map> agents = rosterAgents(npub)
        Set<Long> openIds = openAssigneeIds(npub)
        openDispatches(npub).findAll { it.state == 'open' && it.agentKey }.each { Map row ->
            Map hit = agents.find { it.agentKey?.toString() == row.agentKey?.toString() }
            if (hit?.id != null) openIds.add(hit.id as Long)
        }
        Map split = splitRoster(agents, openIds)
        touchSeen(npub)
        [
                agentAi : true,
                live    : live,
                baseUrl : url,
                fullName: 'agentic intelligence coordinator (AIC)',
                name    : SCREEN_NAME,
                agentKey: AGENT_KEY,
                agent   : aic ? agAgentService.toMap(aic) : null,
                busy    : decorate(npub, split.busy as List<Map>),
                idle    : decorate(npub, split.idle as List<Map>),
                chat        : forDisplay(chatLog(npub)),
        ]
    }

    /** Coordinator is live without a box probe. Mint the Hermes token once. */
    private void touchSeen(String npub) {
        String prev = companyConfigService.getString(npub, 'aic.seenAt', null)
        long then = 0L
        if (prev?.isLong()) then = prev.toLong()
        if (System.currentTimeMillis() - then < 5000L) return
        companyConfigService.put(npub, 'aic.seenAt', String.valueOf(System.currentTimeMillis()), 'hermes', 'string')
    }

    private void ensureLive(String npub) {
        if (!companyConfigService.getBoolean(npub, KEY_LIVE, false)) {
            companyConfigService.put(npub, KEY_LIVE, 'true', 'hermes', 'boolean')
        }
        Agent aic = Agent.findByNpubOwnerAndAgentKey(npub, AGENT_KEY)
        if (aic?.agentStatus != 'ACTIVE') {
            aic = ensureActive(npub)
        }
    }

    private void requireAgentAi(String npub) {
        if (!agentAi(npub)) {
            throw new IllegalStateException('Hermes Agent AI is used is off')
        }
    }

    private void revokeCoordinatorTokens() {
        steakos.User user = steakos.User.findByUsername('coordinator:aic')
        if (!user) return
        steakos.agent.AgentApiToken.findAllByUserAndRevoked(user, Boolean.FALSE).each { steakos.agent.AgentApiToken row ->
            row.revoked = Boolean.TRUE
            row.save(failOnError: true, flush: true)
        }
    }

    private String readiness(String npub) {
        ensureLive(npub)
        Agent aic = Agent.findByNpubOwnerAndAgentKey(npub, AGENT_KEY)
        boolean coordinator = aic?.agentStatus == 'ACTIVE'
        boolean token = coordinatorTokenPresent()
        boolean gateway = gatewayOpen()
        greeting(coordinator, token, gateway)
    }

    private static boolean coordinatorTokenPresent() {
        steakos.User user = steakos.User.findByUsername('coordinator:aic')
        user && steakos.agent.AgentApiToken.countByUserAndRevoked(user, Boolean.FALSE) > 0
    }

    /**
     * Hermes can take work when the local gateway process is running,
     * or when the saved box address answers.
     */
    boolean backendReady(String npub) {
        if (gatewayProcessOpen()) return true
        // Hermes on another machine calls steakOS. A recent agent-token use is that path.
        if (inboundHermesSeen()) return true
        String url = companyConfigService?.getString(npub, KEY_BASE_URL, null)
        if (!normalizeUrl(url)) return false
        long now = System.currentTimeMillis()
        Long at = probeAt[npub]
        if (at != null && now - at < 15_000L) return probeOk[npub] == Boolean.TRUE
        boolean ok = probe(url)
        probeAt[npub] = now
        probeOk[npub] = ok
        return ok
    }

    /** A live agent token used in the last 12 hours means Hermes reached steakOS. */
    private static boolean inboundHermesSeen() {
        Date since = new Date(System.currentTimeMillis() - 12L * 60L * 60L * 1000L)
        Number n = steakos.agent.AgentApiToken.createCriteria().count {
            eq('revoked', Boolean.FALSE)
            isNotNull('lastUsed')
            ge('lastUsed', since)
        } as Number
        (n ?: 0) > 0
    }

    /** Local Hermes process. Telegram is a channel, not the backend. */
    static boolean gatewayProcessOpen() {
        Map state = gatewayState()
        if (!state) return false
        if (state.gateway_state?.toString() != 'running') return false
        def pid = state.pid
        if (pid != null && !new File("/proc/${pid}").isDirectory()) return false
        true
    }

    /** Local Hermes gateway file. Telegram must be connected and the process still there. */
    static boolean gatewayOpen() {
        Map state = gatewayState()
        if (!state || state.gateway_state?.toString() != 'running') return false
        def pid = state.pid
        if (pid != null && !new File("/proc/${pid}").isDirectory()) return false
        Map telegram = (state.platforms as Map)?.telegram as Map
        telegram?.state?.toString() == 'connected'
    }

    private static Map gatewayState() {
        File file = new File(System.getProperty('user.home'), '.hermes/gateway_state.json')
        if (!file.isFile()) return null
        try {
            Object parsed = new groovy.json.JsonSlurper().parse(file)
            return parsed instanceof Map ? (parsed as Map) : null
        } catch (Exception ignored) {
            return null
        }
    }

    Map ackToken(String npub) {
        companyConfigService.put(npub, KEY_TOKEN_ONCE, null, 'hermes', 'string')
        [ok: true]
    }

    /** Pull contract for the Hermes box. steakOS remains the record. */
    Map mirror(String npub) {
        [
                record    : 'steakOS',
                live      : companyConfigService.getBoolean(npub, KEY_LIVE, false),
                agents    : rosterAgents(npub),
                hives     : rosterHives(npub),
                dispatches: openDispatches(npub),
        ]
    }

    void noteAgent(String npub) {
        if (!companyConfigService.getBoolean(npub, KEY_LIVE, false)) return
        push(npub, [kind: 'mirror', roster: mirror(npub)])
    }

    void rejectCoordinatorAssignment(String npub, Long assigneeAgentId) {
        if (assigneeAgentId == null) return
        Agent agent = Agent.findByNpubOwnerAndId(npub, assigneeAgentId)
        if (agent && coordinatorKey(agent.agentKey)) {
            throw new IllegalArgumentException(
                    'Assign this task to a listed agent such as Quote clerk. The Coordinator only routes.')
        }
    }

    void onTaskAssigned(String npub, Long taskId, Long assigneeAgentId, String taskName) {
        if (assigneeAgentId == null || taskId == null) return
        rejectCoordinatorAssignment(npub, assigneeAgentId)
        Agent agent = Agent.findByNpubOwnerAndId(npub, assigneeAgentId)
        if (!agent) return
        List<Map> rows = openDispatches(npub).findAll { it.taskId != taskId }
        Map dispatch = [
                id        : "${taskId}-${System.currentTimeMillis()}".toString(),
                taskId    : taskId,
                taskName  : taskName,
                agentKey  : agent.agentKey,
                agentName : agent.name,
                hiveId    : agent.hiveId,
                state     : 'open',
                at        : new Date().time,
        ]
        rows << dispatch
        saveDispatches(npub, rows)
        push(npub, [kind: 'dispatch', dispatch: dispatch])
    }

    Map ackDispatch(String npub, String dispatchId) {
        List<Map> rows = openDispatches(npub).findAll { it.id?.toString() != dispatchId }
        saveDispatches(npub, rows)
        [ok: true, remaining: rows.size()]
    }

    Map greet(String npub) {
        status(npub)
    }

    /** Store the person's line for Hermes. No keyword answer. */
    Map chat(String npub, String text, String aboutAgentKey) {
        requireAgentAi(npub)
        String said = text?.toString()?.trim()
        if (!said) throw new IllegalArgumentException('Say something to the Coordinator')
        List<Map> log = chatLog(npub)
        log << [role: 'user', text: said, taken: false, at: new Date().time]
        companyConfigService.putJson(npub, KEY_CHAT, log.takeRight(CAP), 'hermes')
        [
                waiting: true,
                reply  : null,
                chat   : log.takeRight(CAP),
        ]
    }

    /** Drop the visible thread so the next line starts a new chat. */
    Map clearChat(String npub) {
        requireAgentAi(npub)
        companyConfigService.putJson(npub, KEY_CHAT, [], 'hermes')
        [ok: true, chat: []]
    }

    private Map tryImmediate(String npub, String said) {
        Map view = status(npub)
        Map chosen = choose(view.idle as List<Map>, said, true)
        if (!chosen || CATCH_ALL_KEY.equalsIgnoreCase(chosen.agentKey?.toString())) return null
        String dispatchId = enqueue(npub, null, said, chosen, 'read')
        String pushed = push(npub, [
                kind      : 'read',
                text      : said,
                dispatchId: dispatchId,
                agentKey  : chosen.agentKey,
        ])
        if (!pushed) {
            saveDispatches(npub, openDispatches(npub).findAll { it.id?.toString() != dispatchId })
            return null
        }
        [reply: pushed, dispatchId: dispatchId]
    }

    private Map handoff(String npub, String said, boolean change) {
        Map view = status(npub)
        if (!view.live) {
            return [reply: 'The Coordinator is not live.', taskId: null, dispatchId: null]
        }
        Map chosen = choose(view.idle as List<Map>, said, true)
        if (!chosen) {
            if (!change) {
                return [reply: OFFER, taskId: null, dispatchId: null]
            }
            String id = hold(npub, said, 'change')
            return [reply: "I'll send this when an agent is free.", taskId: null, dispatchId: id]
        }
        return give(npub, said, change, chosen)
    }

    /** Give one waiting request to each idle agent, oldest first. */
    /** A read that nobody answers stops counting as busy and says so in the chat. */
    private void expireReads(String npub) {
        long now = System.currentTimeMillis()
        List<Map> rows = openDispatches(npub)
        List<String> notes = []
        boolean changed = false
        rows.each { Map row ->
            if (row.state != 'open' || row.kind != 'read') return
            long at = 0L
            if (row.at?.toString()?.isLong()) at = row.at.toString().toLong()
            if (at > 0L && now - at > 45_000L) {
                row.state = 'unanswered'
                notes << "${row.agentName ?: 'The agent'} did not return an answer."
                changed = true
            }
        }
        if (!changed) return
        saveDispatches(npub, rows)
        notes.each { appendChat(npub, it) }
    }

    private static long tableCount() {
        Number n = Agent.withSession { session ->
            session.createNativeQuery(
                    "select count(*) from information_schema.tables where table_schema = 'public' and table_type = 'BASE TABLE'"
            ).uniqueResult() as Number
        }
        n?.longValue() ?: 0L
    }

    private void releaseWaiting(String npub) {
        List<Map> waiting = openDispatches(npub).findAll { it.state == 'waiting' }
        if (!waiting) return
        Map view = snapshot(npub)
        if (!view.live) return
        List<Map> idle = new ArrayList(view.idle as List<Map>)
        Set<String> handed = [] as Set
        List<String> notes = []
        waiting.each { Map item ->
            Map chosen = choose(idle, item.text as String)
            if (!chosen) return
            idle.removeAll { it.id == chosen.id }
            Map given = give(npub, item.text as String, item.kind == 'change', chosen)
            handed << item.id?.toString()
            if (given.reply) notes << (given.reply as String)
        }
        if (!handed) return
        List<Map> kept = openDispatches(npub).findAll {
            it.state != 'waiting' || !handed.contains(it.id?.toString())
        }
        saveDispatches(npub, kept)
        notes.each { appendChat(npub, it) }
    }

    private Map give(String npub, String said, boolean change, Map chosen) {
        Long taskId = null
        if (change) {
            Task task = new Task(
                    npubOwner: npub,
                    name: said.take(180),
                    description: said,
                    assigneeAgentId: chosen.id as Long,
                    status: 'OPEN',
                    urgency: 2,
                    importance: 2,
            )
            task.save(failOnError: true, flush: true)
            taskId = task.id
        }
        String dispatchId = enqueue(npub, taskId, said, chosen, change ? 'change' : 'read')
        String pushed = push(npub, [
                kind: change ? 'change' : 'read',
                text: said,
                dispatchId: dispatchId,
                taskId: taskId,
                agentKey: chosen.agentKey,
        ])
        String reply
        if (!change && pushed) {
            reply = pushed
        } else if (change) {
            reply = "Task ${taskId} is open. ${chosen.name} has it."
        } else {
            reply = "${chosen.name} is on it. I will put the answer here, or say if none comes back."
        }
        [reply: reply, taskId: taskId, dispatchId: dispatchId]
    }

    private String hold(String npub, String said, String kind) {
        List<Map> rows = openDispatches(npub)
        String id = "wait-${System.currentTimeMillis()}".toString()
        rows << [id: id, text: said, kind: kind, state: 'waiting', at: new Date().time]
        saveDispatches(npub, rows)
        id
    }

    private Map speak(String npub, String said, Map result) {
        List<Map> log = chatLog(npub)
        long now = new Date().time
        log << [role: 'user', text: said, at: now]
        log << [role: 'coordinator', text: result.reply, dispatchId: result.dispatchId, at: now]
        companyConfigService.putJson(npub, KEY_CHAT, log.takeRight(CAP), 'hermes')
        Map view = snapshot(npub)
        [
                reply   : result.reply,
                taskId  : result.taskId,
                chat    : log.takeRight(CAP),
                busy    : (view.busy as List).size(),
                active  : activeCount(view),
        ]
    }

    void appendChat(String npub, String text) {
        List<Map> log = chatLog(npub)
        log << [role: 'coordinator', text: text, at: new Date().time]
        companyConfigService.putJson(npub, KEY_CHAT, log.takeRight(CAP), 'hermes')
    }

    /** An agent returns a read-only answer. The Coordinator places it in the chat. */
    Map deliver(String npub, String dispatchId, String answer) {
        String said = plainHermesReply(answer?.toString())
        if (!dispatchId || !said) throw new IllegalArgumentException('dispatch and answer are required')
        List<Map> rows = openDispatches(npub)
        Map hit = rows.find { it.id?.toString() == dispatchId }
        if (hit) {
            hit.state = 'answered'
            saveDispatches(npub, rows)
        }
        List<Map> log = chatLog(npub)
        log << [role: 'coordinator', text: closeLoop(said), dispatchId: dispatchId, at: new Date().time]
        companyConfigService.putJson(npub, KEY_CHAT, log.takeRight(CAP), 'hermes')
        [ok: true, chat: log.takeRight(CAP)]
    }

    /** True when the box answers. A saved address alone is not live. */
    boolean probe(String baseUrl) {
        String url = normalizeUrl(baseUrl)
        if (!url) return false
        HttpURLConnection conn = null
        try {
            conn = (HttpURLConnection) new URL(url).openConnection()
            conn.requestMethod = 'GET'
            conn.connectTimeout = PUSH_TIMEOUT_MS
            conn.readTimeout = PUSH_TIMEOUT_MS
            conn.instanceFollowRedirects = true
            int code = conn.responseCode
            return code >= 200 && code < 300
        } catch (Exception e) {
            log.info('Hermes box probe failed: {}', e.message)
            return false
        } finally {
            conn?.disconnect()
        }
    }

    private static int activeCount(Map view) {
        ((view.busy as List)?.size() ?: 0) + ((view.idle as List)?.size() ?: 0)
    }

    private String enqueue(String npub, Long taskId, String text, Map agent, String kind) {
        List<Map> rows = openDispatches(npub)
        String id = "${kind}-${System.currentTimeMillis()}".toString()
        rows << [
                id       : id,
                taskId   : taskId,
                taskName : text?.take(180),
                agentKey : agent.agentKey,
                agentName: agent.name,
                hiveId   : agent.hiveId,
                kind     : kind,
                state    : 'open',
                at       : new Date().time,
        ]
        saveDispatches(npub, rows)
        id
    }

    Agent ensureCatchAll(String npub) {
        if (!npub || !agAgentService) return null
        Agent existing = Agent.findByNpubOwnerAndAgentKey(npub, CATCH_ALL_KEY)
        if (!existing) {
            return agAgentService.create(npub, [
                    name        : 'Catch-all',
                    agentKey    : CATCH_ALL_KEY,
                    runtimeKind : 'HERMES',
                    agentStatus : 'ACTIVE',
                    description : 'Takes questions and directions that no other agent matches.',
                    taskContext : 'Unmatched questions and directions.',
                    soul        : 'Picks up leftover work. Does not settle money.',
            ])
        }
        if (existing.agentStatus != 'ACTIVE') {
            existing.agentStatus = 'ACTIVE'
            existing.status = 'ACTIVE'
            existing.save(failOnError: true, flush: true)
        }
        existing
    }

    private Agent ensureActive(String npub) {
        Agent existing = Agent.findByNpubOwnerAndAgentKey(npub, AGENT_KEY)
        if (!existing) {
            return agAgentService.create(npub, [
                    name        : SCREEN_NAME,
                    agentKey    : AGENT_KEY,
                    runtimeKind : 'HERMES',
                    agentStatus : 'ACTIVE',
                    description : 'Agentic intelligence coordinator (AIC). Routes and follows up. Does not take the work.',
                    taskContext : 'Delegate to the named agent. Read status. Notify. No domain tools.',
                    soul        : 'A router. Refuses the work. Does not settle money or mark a task done.',
            ])
        }
        existing.name = SCREEN_NAME
        existing.agentStatus = 'ACTIVE'
        existing.status = 'ACTIVE'
        existing.save(failOnError: true, flush: true)
        existing
    }

    private Agent pause(String npub) {
        Agent existing = Agent.findByNpubOwnerAndAgentKey(npub, AGENT_KEY)
        if (!existing) return null
        if (existing.agentStatus != 'RETIRED') {
            existing.agentStatus = 'PAUSED'
            existing.status = 'PAUSED'
            existing.save(failOnError: true, flush: true)
        }
        existing
    }

    private List<Map> rosterAgents(String npub) {
        Agent.findAllByNpubOwner(npub).collect { Agent a ->
            [
                    id         : a.id,
                    agentKey   : a.agentKey,
                    name       : a.name,
                    agentStatus: a.agentStatus,
                    hiveId     : a.hiveId,
                    runtimeKind: a.runtimeKind,
                    taskContext: a.taskContext,
            ]
        }
    }

    private List<Map> rosterHives(String npub) {
        Hive.findAllByNpubOwner(npub).collect { Hive h ->
            [
                    id               : h.id,
                    name             : h.name,
                    hiveStatus       : h.hiveStatus,
                    hiveMasterAgentId: h.hiveMasterAgentId,
                    memberAgentIds   : Agent.findAllByNpubOwnerAndHiveId(npub, h.id)*.id,
            ]
        }
    }

    private List<Map> decorate(String npub, List<Map> rows) {
        rows.collect { Map row ->
            String hiveName = null
            if (row.hiveId) {
                hiveName = Hive.get(row.hiveId as Long)?.name
            }
            row + [hiveName: hiveName]
        }
    }

    private Set<Long> openAssigneeIds(String npub) {
        List<Task> tasks = Task.createCriteria().list {
            eq('npubOwner', npub)
            isNotNull('assigneeAgentId')
        } as List<Task>
        tasks.findAll { openTask(it.status) }.collect { it.assigneeAgentId }.toSet()
    }

    private List<Map> openDispatches(String npub) {
        Object raw = companyConfigService.getJson(npub, KEY_DISPATCHES, [])
        if (!(raw instanceof List)) return []
        (raw as List).collect { it as Map }
    }

    private void saveDispatches(String npub, List<Map> rows) {
        companyConfigService.putJson(npub, KEY_DISPATCHES, rows.takeRight(CAP), 'hermes')
    }

    private List<Map> chatLog(String npub) {
        Object raw = companyConfigService.getJson(npub, KEY_CHAT, [])
        if (!(raw instanceof List)) return []
        (raw as List).collect { it as Map }
    }

    String pushRun(String npub, Map body) {
        push(npub, body)
    }

    /** @return a reply string when the box sends one, otherwise null. A missed push stays on the poll. */
    private String push(String npub, Map body) {
        String url = companyConfigService.getString(npub, KEY_BASE_URL, null)
        if (!url || !companyConfigService.getBoolean(npub, KEY_LIVE, false)) return null
        String target = normalizeUrl(url).replaceAll(/\/$/, '') + '/api/steakos/aic'
        HttpURLConnection conn = null
        try {
            conn = (HttpURLConnection) new URL(target).openConnection()
            conn.requestMethod = 'POST'
            conn.doOutput = true
            conn.connectTimeout = PUSH_TIMEOUT_MS
            conn.readTimeout = PUSH_TIMEOUT_MS
            conn.setRequestProperty('Content-Type', 'application/json')
            conn.setRequestProperty('Accept', 'application/json')
            byte[] bytes = JsonOutput.toJson(body).getBytes('UTF-8')
            conn.outputStream.withCloseable { it.write(bytes) }
            int code = conn.responseCode
            if (code < 200 || code >= 300) return null
            String raw = conn.inputStream?.getText('UTF-8')
            if (!raw) return null
            Object parsed = new groovy.json.JsonSlurper().parseText(raw)
            return (parsed instanceof Map) ? (parsed as Map).reply?.toString() : null
        } catch (Exception e) {
            log.info('AIC push missed; the box can poll /api/agent/aic/mirror ({})', e.message)
            return null
        } finally {
            conn?.disconnect()
        }
    }

    private static String normalizeUrl(String raw) {
        String s = raw?.toString()?.trim()
        if (!s) return null
        if (!(s.startsWith('http://') || s.startsWith('https://'))) return null
        s
    }
}
