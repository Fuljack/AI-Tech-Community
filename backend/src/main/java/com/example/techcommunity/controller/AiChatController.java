package com.example.techcommunity.controller;

import com.example.techcommunity.dto.AiChatRequestDTO;
import com.example.techcommunity.llm.ChatMessage;
import com.example.techcommunity.llm.LLMClient;
import com.example.techcommunity.llm.LLMException;
import com.example.techcommunity.llm.LLMStreamResult;
import com.example.techcommunity.llm.PromptTemplates;
import com.example.techcommunity.service.RagService;
import com.example.techcommunity.utils.IpUtils;
import com.example.techcommunity.utils.RedisUtil;
import com.example.techcommunity.vo.RagContextVO;
import com.example.techcommunity.vo.RagReferenceVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * AI 个人助手 SSE 接口（Task-D017-2，对应 PROJECT_DESIGN § 六 6.5~6.9、API_DOCUMENT § 四 4.1）。
 *
 * <p><b>链路</b>：前置校验（参数 → L1/L2/L3 限流）→ 开启 SSE → 首帧 sessionId →
 * {@link RagService} 检索 → 零命中直接回流固定话术 / 有命中拼 Prompt 调 {@link LLMClient} 流式 →
 * references 帧 → {@code [DONE]} → 归档会话上下文。</p>
 *
 * <p><b>三条硬约束</b>：</p>
 * <ol>
 *   <li><b>失败不进流</b>：所有前置校验失败一律 HTTP 200 + {@code application/json} 业务码
 *       （400 / 42902 / 42903），前端按响应头 {@code Content-Type} 分流（§6.6）；</li>
 *   <li><b>不暴露上游错误</b>：LLM 未配置 / 异常 / 首 token 超时统一输出兜底话术
 *       「AI 助手这会儿有点忙，你可以先看看[项目列表](/projects)」（§6.8）；</li>
 *   <li><b>断连即停</b>：写帧抛 {@link IOException} 会穿透到 {@link LLMClient.DeltaListener}，
 *       触发上游流关闭，避免访客关页面后继续烧 token（§6.7）。</li>
 * </ol>
 *
 * <p>本接口无需 {@code Authorization}：{@code WebConfig} 仅对 {@code /api/admin/**} 注册
 * {@code AuthInterceptor}，{@code /api/ai/**} 不在拦截范围（§6.9 前后台完全隔离）。</p>
 */
@Slf4j
@Tag(name = "AI 助手", description = "P2 · 公开接口（无需登录）：SSE 流式问答 + 三级限流 + 会话上下文")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiChatController {

    // ===== 话术常量（§6.3.4 / §6.8，逐字对应设计文档） =====

    /** 检索零命中话术（此时不调用 LLM，token 成本为零） */
    public static final String NO_HIT_REPLY =
            "这个暂时没有提到。你可以看看我的[项目列表](/projects)或[博客](/blog)，也可以直接在[留言板](/#message-board)留言问我。";

    /** LLM 未配置 / 异常 / 首 token 超时的兜底话术 */
    public static final String FALLBACK_REPLY = "小小袁这会儿有点忙，你可以先看看[项目列表](/projects)";

    /** SSE 结束标记（字面量，非 JSON） */
    public static final String DONE_FRAME = "[DONE]";

    // ===== SSE 参数（§6.6） =====

    /** SseEmitter 超时 60s */
    private static final long SSE_TIMEOUT_MILLIS = 60_000L;

    /** 心跳注释帧间隔 15s（防止代理 / 网关掐断空闲连接） */
    private static final long HEARTBEAT_SECONDS = 15L;

    /** 固定话术的分片长度（码点），保留打字机观感 */
    private static final int FIXED_REPLY_CHUNK = 12;

    // ===== 会话上下文（§6.5） =====

    /** sessionId 合法形态：UUID v4 或同类十六进制串 */
    private static final Pattern SESSION_ID_PATTERN = Pattern.compile("^[0-9a-fA-F-]{16,64}$");

    /** Redis 上下文 Key 前缀 */
    private static final String KEY_CONTEXT = "ai:chat:ctx:";

    /** 上下文只保留最近 3 轮 = 6 条消息（user / assistant 各 3） */
    private static final int CONTEXT_KEEP_LAST = 6;

    /** 上下文 TTL：30 分钟，每次续期 */
    private static final Duration CONTEXT_TTL = Duration.ofSeconds(1800);

    /** 历史总预算 600 字（§6.3.3） */
    private static final int HISTORY_MAX_CHARS = 600;

    /** 历史单条上限 200 字（§6.3.3） */
    private static final int HISTORY_ENTRY_MAX_CHARS = 200;

    // ===== 三级限流（§6.7） =====

    private static final String KEY_LOCK = "ai:chat:lock:";
    private static final String KEY_QUOTA = "ai:chat:quota:";
    private static final String KEY_BUDGET = "ai:chat:budget:";

    /** L1：1 IP / 5 秒 1 次 */
    private static final long L1_WINDOW_SECONDS = 5L;

    /** L2：30 次 / IP / 日 */
    private static final long L2_DAILY_PER_IP = 30L;

    /** L3：500 次 / 全站 / 日 */
    private static final long L3_DAILY_TOTAL = 500L;

    /** L4：问题长度上限（§6.7） */
    private static final int MAX_QUESTION_LENGTH = PromptTemplates.MAX_QUESTION_LENGTH;

    private final RagService ragService;

    private final LLMClient llmClient;

    private final RedisUtil redisUtil;

    private final ObjectMapper objectMapper;

    /** 对话工作线程池：阻塞式检索 + 上游流读取都在这里跑，不能占用 Tomcat 请求线程 */
    private final ExecutorService chatExecutor = Executors.newFixedThreadPool(8, runnable -> {
        Thread thread = new Thread(runnable, "ai-chat-worker");
        thread.setDaemon(true);
        return thread;
    });

    /** 心跳调度线程池：每 15s 给活跃连接发一次 {@code : ping} */
    private final ScheduledExecutorService heartbeatExecutor = Executors.newScheduledThreadPool(2, runnable -> {
        Thread thread = new Thread(runnable, "ai-chat-heartbeat");
        thread.setDaemon(true);
        return thread;
    });

    @PreDestroy
    void shutdown() {
        chatExecutor.shutdownNow();
        heartbeatExecutor.shutdownNow();
    }

    // ------------------------------------------------------------------
    // 接口入口：前置校验 → 开流
    // ------------------------------------------------------------------

    /**
     * AI 助手提问（SSE）。
     *
     * <p>{@code produces} 同时声明 {@code text/event-stream} 与 {@code application/json}：
     * 成功走流，前置校验失败直接写 JSON，避免客户端 {@code Accept} 差异导致 406。</p>
     */
    @PostMapping(value = "/chat",
            produces = {MediaType.TEXT_EVENT_STREAM_VALUE, MediaType.APPLICATION_JSON_VALUE})
    @Operation(summary = "AI 助手流式问答（SSE）",
            description = "无需 Authorization。前置校验失败返回 HTTP 200 + JSON 业务码"
                    + "（400 参数 / 42902 提问太快 / 42903 额度用尽）；成功返回 text/event-stream，"
                    + "帧序为 sessionId → content 增量 → references → [DONE]，每 15s 一次 : ping 心跳")
    public SseEmitter chat(@RequestBody(required = false) AiChatRequestDTO body,
                           HttpServletRequest request,
                           HttpServletResponse response) {
        String ip = IpUtils.getClientIp(request);
        String rawQuestion = body == null ? null : body.getQuestion();
        String question = normalizeQuestion(rawQuestion);

        // L4：长度与空值校验（最先做，避免无意义地消耗限流配额）
        if (question.isEmpty()) {
            log.debug("AI 提问参数非法：question 为空 ip={}", ip);
            writeJson(response, 400, "question: 问题不能为空");
            return null;
        }
        int questionLength = question.codePointCount(0, question.length());
        if (questionLength > MAX_QUESTION_LENGTH) {
            log.debug("AI 提问参数非法：question 超长 {} 字 ip={}", questionLength, ip);
            writeJson(response, 400, "question: 问题不能超过 " + MAX_QUESTION_LENGTH + " 字");
            return null;
        }

        // sessionId：非法或缺失由服务端重新生成，并通过首帧回传（§6.5）
        String rawSessionId = body == null ? null : body.getSessionId();
        String sessionId = resolveSessionId(rawSessionId);
        boolean regenerated = rawSessionId == null || !sessionId.equals(rawSessionId.trim());

        // L1：单 IP 5 秒 1 次
        if (!redisUtil.acquireLock(KEY_LOCK + ip, L1_WINDOW_SECONDS)) {
            log.info("AI 限流 L1 命中（5 秒内重复提问）ip={}", ip);
            writeJson(response, 42902, "提问太快了，请 5 秒后再试");
            return null;
        }

        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        Instant tomorrow = tomorrowStart();

        // L2：单 IP 日配额 30 次
        long ipUsed = redisUtil.incrementWithExpireAt(KEY_QUOTA + ip + ":" + date, tomorrow);
        if (ipUsed > L2_DAILY_PER_IP) {
            log.info("AI 限流 L2 命中（单 IP 日配额用尽）ip={} 已用={}", ip, ipUsed);
            writeJson(response, 42903, "小小袁今天的提问次数用完了，明天再来试试");
            return null;
        }

        // L3：全站日预算 500 次（防账单失控的兜底闸门）
        long siteUsed = redisUtil.incrementWithExpireAt(KEY_BUDGET + date, tomorrow);
        if (siteUsed > L3_DAILY_TOTAL) {
            log.warn("AI 限流 L3 命中（全站日预算用尽）已用={} 上限={}", siteUsed, L3_DAILY_TOTAL);
            writeJson(response, 42903, "小小袁今日额度已用完");
            return null;
        }

        // 前置校验全部通过 → 开启 SSE
        prepareSseResponse(response);
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MILLIS);
        ChatSession session = new ChatSession(emitter, sessionId, question, ip);

        emitter.onCompletion(() -> session.close("completion"));
        emitter.onTimeout(() -> {
            session.close("timeout");
            completeQuietly(emitter);
            log.warn("SSE 超时（{}s）已关闭 sessionId={}", SSE_TIMEOUT_MILLIS / 1000, sessionId);
        });
        emitter.onError(error -> {
            session.close("error:" + error.getClass().getSimpleName());
            log.info("SSE 连接异常关闭 sessionId={}：{}", sessionId, error.getMessage());
        });

        session.heartbeat = heartbeatExecutor.scheduleAtFixedRate(
                () -> heartbeat(session), HEARTBEAT_SECONDS, HEARTBEAT_SECONDS, TimeUnit.SECONDS);

        log.info("AI 提问受理 sessionId={}{} ip={} 长度={}字 今日该IP第{}次 全站第{}次",
                sessionId, regenerated ? "（服务端重新生成）" : "（沿用客户端）",
                ip, questionLength, Math.max(ipUsed, 0), Math.max(siteUsed, 0));

        chatExecutor.execute(() -> handle(session));
        return emitter;
    }

    // ------------------------------------------------------------------
    // 对话编排（工作线程）
    // ------------------------------------------------------------------

    /** 完整对话流程：首帧 → 检索 → LLM 流式 / 零命中 → references → [DONE] → 归档 */
    private void handle(ChatSession session) {
        long start = System.currentTimeMillis();
        try {
            // ① 首帧：回传会话 ID（前端以其为准覆盖本地）
            Map<String, Object> first = new LinkedHashMap<>();
            first.put("sessionId", session.sessionId);
            sendJson(session, first);

            // ② 未配置 key：不调 LLM，直接流式回兜底话术（§6.8）
            if (!llmClient.isAvailable()) {
                log.error("AI 助手未配置 llm.api-key（key={}），不调用 LLM，直接返回兜底话术 sessionId={}",
                        llmClient.maskKey(), session.sessionId);
                replyFixedAndFinish(session, FALLBACK_REPLY, false);
                return;
            }

            // ③ 会话历史（Redis 不可用时静默退化为单轮）
            List<ChatMessage> history = loadHistory(session.sessionId);

            // ④ 简易 RAG 检索；当前问题零命中但有历史时，用「上一轮提问 + 当前问题」
            //    补检一次，让「第一个的难点是什么」这类指代式追问也能命中资料
            RagContextVO rag = retrieveSafely(session);
            if (rag.isEmpty() && !history.isEmpty()) {
                String previous = lastUserQuestion(history);
                if (previous != null && !previous.isBlank()) {
                    RagContextVO merged = retrieveSafely(session, previous + " " + session.question);
                    if (!merged.isEmpty()) {
                        log.info("多轮指代：当前问题零命中，已用上一轮提问补检命中 sessionId={} 上一轮=\"{}\" 关键词={}",
                                session.sessionId, previous, merged.getKeywords());
                        rag = merged;
                    }
                }
            }

            // 零命中：不调 LLM，回流固定话术（§6.3.4）
            if (rag.isEmpty()) {
                log.info("RAG 零命中，不调用 LLM sessionId={} 关键词={}",
                        session.sessionId, rag.getKeywords());
                replyFixedAndFinish(session, NO_HIT_REPLY, true);
                return;
            }

            // ⑤ 拼历史 + 调 LLM 流式
            StringBuilder answer = new StringBuilder();
            LLMStreamResult result;
            try {
                result = llmClient.streamAnswer(rag.getContext(), history, session.question, delta -> {
                    // 写帧失败 → IOException 穿透到 LLMClient，触发上游流关闭（断连即停）
                    sendContent(session, delta);
                    answer.append(delta);
                });
            } catch (LLMException e) {
                if (e.getReason() == LLMException.Reason.DOWNSTREAM_CLOSED) {
                    log.info("访客已断开，已中断 LLM 读取（不再继续消耗 token）sessionId={} 已产出={}字 耗时={}ms",
                            session.sessionId, answer.length(), System.currentTimeMillis() - start);
                    session.close("downstream-closed");
                    return;
                }
                log.error("LLM 调用失败，转为兜底话术 sessionId={} reason={} status={} 已产出={}字 key={} detail={}",
                        session.sessionId, e.getReason(), e.getHttpStatus(), answer.length(),
                        llmClient.maskKey(), e.getMessage());
                if (answer.length() == 0) {
                    replyFixedAndFinish(session, FALLBACK_REPLY, false);
                } else {
                    // 已输出部分内容：保留已输出内容，直接结束
                    sendDone(session);
                    session.complete();
                }
                return;
            }

            if (answer.length() == 0) {
                log.warn("LLM 返回空内容，转为兜底话术 sessionId={}", session.sessionId);
                replyFixedAndFinish(session, FALLBACK_REPLY, false);
                return;
            }

            // ⑤ 引用帧 + 结束帧
            if (rag.getReferences() != null && !rag.getReferences().isEmpty()) {
                sendReferences(session, rag.getReferences());
            }
            sendDone(session);
            session.complete();

            // ⑥ 归档会话上下文（Redis 不可用时静默退化为单轮）
            archiveContext(session.sessionId, session.question, answer.toString());

            log.info("AI 回答完成 sessionId={} 耗时={}ms 字符数={} 首token={}ms 引用={}条 上下文={}字 历史={}条",
                    session.sessionId, System.currentTimeMillis() - start, answer.length(),
                    result.getFirstTokenMillis(), rag.getReferences() == null ? 0 : rag.getReferences().size(),
                    rag.getContextLength(), history.size());
        } catch (IOException e) {
            // 写帧失败：访客已断开（关页面 / 点停止），停止后续一切推送
            log.info("SSE 写入中断，停止推送并释放资源 sessionId={} 耗时={}ms：{}",
                    session.sessionId, System.currentTimeMillis() - start, e.getMessage());
            session.close("client-gone");
        } catch (Exception e) {
            log.error("AI 助手处理异常，输出兜底话术 sessionId={}", session.sessionId, e);
            try {
                replyFixedAndFinish(session, FALLBACK_REPLY, false);
            } catch (Exception ignored) {
                session.close("error");
            }
        }
    }

    /** 检索兜底：RagService 异常时按零命中处理，避免把 DB 错误暴露给访客 */
    private RagContextVO retrieveSafely(ChatSession session) {
        return retrieveSafely(session, session.question);
    }

    /** 指定检索语句的检索兜底（用于多轮指代补检） */
    private RagContextVO retrieveSafely(ChatSession session, String query) {
        try {
            RagContextVO rag = ragService.retrieve(query);
            if (rag == null) {
                RagContextVO empty = new RagContextVO();
                empty.setEmpty(true);
                return empty;
            }
            return rag;
        } catch (Exception e) {
            log.error("RAG 检索失败，本次降级为零命中 sessionId={}", session.sessionId, e);
            RagContextVO empty = new RagContextVO();
            empty.setEmpty(true);
            return empty;
        }
    }

    /** 取历史中最近一条用户提问（多轮指代补检用），没有则返回 null */
    private String lastUserQuestion(List<ChatMessage> history) {
        for (int i = history.size() - 1; i >= 0; i--) {
            ChatMessage message = history.get(i);
            if (ChatMessage.ROLE_USER.equals(message.role())) {
                return message.content();
            }
        }
        return null;
    }

    // ------------------------------------------------------------------
    // 帧发送
    // ------------------------------------------------------------------

    /** 发送 JSON 帧（content / references / sessionId） */
    private void sendJson(ChatSession session, Object payload) throws IOException {
        if (session.closed) {
            throw new IOException("SSE 连接已关闭");
        }
        try {
            session.emitter.send(SseEmitter.event().data(payload, MediaType.APPLICATION_JSON));
        } catch (IOException | IllegalStateException e) {
            session.close("send-failed");
            throw new IOException("SSE 写帧失败：" + e.getMessage(), e);
        }
    }

    /** 发送纯文本帧（仅 {@code [DONE]}） */
    private void sendText(ChatSession session, String text) throws IOException {
        if (session.closed) {
            throw new IOException("SSE 连接已关闭");
        }
        try {
            session.emitter.send(SseEmitter.event().data(text, MediaType.TEXT_PLAIN));
        } catch (IOException | IllegalStateException e) {
            session.close("send-failed");
            throw new IOException("SSE 写帧失败：" + e.getMessage(), e);
        }
    }

    /** 内容增量帧：{@code data: {"content":"..."}} */
    private void sendContent(ChatSession session, String delta) throws IOException {
        if (delta == null || delta.isEmpty()) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("content", delta);
        sendJson(session, payload);
    }

    /** 引用帧：{@code data: {"references":[...]}} */
    private void sendReferences(ChatSession session, List<RagReferenceVO> references) throws IOException {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("references", references);
        sendJson(session, payload);
    }

    /** 结束帧：{@code data: [DONE]} */
    private void sendDone(ChatSession session) throws IOException {
        sendText(session, DONE_FRAME);
    }

    /** 心跳注释帧：{@code : ping}（前端解析时忽略冒号开头的帧） */
    private void heartbeat(ChatSession session) {
        if (session.closed) {
            return;
        }
        try {
            session.emitter.send(SseEmitter.event().comment("ping"));
        } catch (Exception e) {
            session.close("heartbeat-failed");
            log.debug("心跳发送失败，连接已断开 sessionId={}：{}", session.sessionId, e.getMessage());
        }
    }

    /** 输出固定话术（分片模拟打字机）→ [DONE] → 可选归档 → 关闭连接 */
    private void replyFixedAndFinish(ChatSession session, String text, boolean archive) throws IOException {
        streamText(session, text);
        sendDone(session);
        if (archive) {
            archiveContext(session.sessionId, session.question, text);
        }
        session.complete();
    }

    /** 把固定话术按码点切片，逐帧推送，保持与 LLM 增量一致的观感 */
    private void streamText(ChatSession session, String text) throws IOException {
        if (text == null || text.isEmpty()) {
            return;
        }
        int total = text.codePointCount(0, text.length());
        int index = 0;
        while (index < total) {
            int end = Math.min(index + FIXED_REPLY_CHUNK, total);
            sendContent(session, text.substring(text.offsetByCodePoints(0, index), text.offsetByCodePoints(0, end)));
            index = end;
        }
    }

    // ------------------------------------------------------------------
    // 会话上下文（Redis LIST，失败退化为单轮）
    // ------------------------------------------------------------------

    /** 读取最近 3 轮对话（≤ 600 字，单条 ≤ 200 字） */
    private List<ChatMessage> loadHistory(String sessionId) {
        List<String> raw = redisUtil.range(KEY_CONTEXT + sessionId, -CONTEXT_KEEP_LAST, -1);
        if (raw.isEmpty()) {
            return new ArrayList<>();
        }
        List<ChatMessage> selected = new ArrayList<>(raw.size());
        int budget = HISTORY_MAX_CHARS;
        // 从最新一条往回取，超出预算就丢弃更早的内容
        for (int i = raw.size() - 1; i >= 0; i--) {
            JsonNode node = readNode(raw.get(i));
            if (node == null) {
                continue;
            }
            String role = node.path("role").asText("");
            String content = node.path("content").asText("");
            if (!ChatMessage.ROLE_USER.equals(role) && !ChatMessage.ROLE_ASSISTANT.equals(role)) {
                continue;
            }
            content = truncate(content, HISTORY_ENTRY_MAX_CHARS);
            if (content.isEmpty()) {
                continue;
            }
            if (content.length() > budget) {
                break;
            }
            budget -= content.length();
            selected.add(new ChatMessage(role, content));
        }
        Collections.reverse(selected);
        return selected;
    }

    /** 归档本轮问答：RPUSH 两条 + LTRIM -6 -1 + TTL 1800s（Redis 不可用则静默退化） */
    private void archiveContext(String sessionId, String question, String answer) {
        if (answer == null || answer.isBlank()) {
            return;
        }
        List<String> items = new ArrayList<>(2);
        items.add(toJson(ChatMessage.ROLE_USER, truncate(question, HISTORY_ENTRY_MAX_CHARS)));
        items.add(toJson(ChatMessage.ROLE_ASSISTANT, truncate(answer, HISTORY_ENTRY_MAX_CHARS)));
        redisUtil.pushCapped(KEY_CONTEXT + sessionId, items, CONTEXT_KEEP_LAST, CONTEXT_TTL);
    }

    private String toJson(String role, String content) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("role", role);
        node.put("content", content == null ? "" : content);
        return node.toString();
    }

    private JsonNode readNode(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(raw);
        } catch (IOException e) {
            log.debug("忽略无法解析的上下文条目：{}", raw);
            return null;
        }
    }

    // ------------------------------------------------------------------
    // 校验 / 响应工具
    // ------------------------------------------------------------------

    /**
     * 问题清洗（§6.4 硬规则 2）：控制字符与零宽字符转空格、压缩空白、去首尾。
     * 不做截断，长度校验在调用处完成。
     */
    static String normalizeQuestion(String question) {
        if (question == null || question.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(question.length());
        for (int i = 0; i < question.length(); i++) {
            char c = question.charAt(i);
            if (Character.isISOControl(c) || c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\uFEFF') {
                sb.append(' ');
            } else {
                sb.append(c);
            }
        }
        return sb.toString().replaceAll("\\s+", " ").trim();
    }

    /**
     * sessionId 校验：合法则沿用，非法 / 缺失则服务端重新生成 UUID v4（不可枚举）。
     */
    static String resolveSessionId(String rawSessionId) {
        if (rawSessionId != null) {
            String trimmed = rawSessionId.trim();
            if (SESSION_ID_PATTERN.matcher(trimmed).matches()) {
                return trimmed;
            }
        }
        return UUID.randomUUID().toString();
    }

    /** 前置校验失败：HTTP 200 + 显式 JSON（绕开内容协商，前端靠 Content-Type 分流） */
    private void writeJson(HttpServletResponse response, int code, String message) {
        try {
            response.setStatus(HttpServletResponse.SC_OK);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE + ";charset=UTF-8");
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
            ObjectNode node = objectMapper.createObjectNode();
            node.put("code", code);
            node.put("message", message);
            node.putNull("data");
            node.put("ts", System.currentTimeMillis());
            response.getWriter().write(node.toString());
            response.getWriter().flush();
        } catch (IOException e) {
            log.debug("写入 JSON 响应失败（客户端已断开）code={}", code);
        }
    }

    /** 成功响应的 SSE 响应头（§6.6） */
    private void prepareSseResponse(HttpServletResponse response) {
        response.setStatus(HttpServletResponse.SC_OK);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE + ";charset=UTF-8");
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache");
        response.setHeader(HttpHeaders.CONNECTION, "keep-alive");
        response.setHeader("X-Accel-Buffering", "no");
    }

    private static void completeQuietly(SseEmitter emitter) {
        try {
            emitter.complete();
        } catch (Exception ignored) {
            // 连接可能已由容器关闭
        }
    }

    /** 次日 0 点（限流计数器过期时间点） */
    private static Instant tomorrowStart() {
        return LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
    }

    /** 按码点截断，避免切断 emoji / 生僻字 */
    private static String truncate(String text, int maxCodePoints) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        if (text.codePointCount(0, text.length()) <= maxCodePoints) {
            return text;
        }
        return text.substring(0, text.offsetByCodePoints(0, maxCodePoints));
    }

    // ------------------------------------------------------------------
    // 会话运行时状态
    // ------------------------------------------------------------------

    /** 单次请求的运行时状态：连接引用 + 关闭标志 + 心跳句柄 */
    private static final class ChatSession {

        private final SseEmitter emitter;

        private final String sessionId;

        private final String question;

        private final String ip;

        private volatile boolean closed;

        private volatile ScheduledFuture<?> heartbeat;

        private ChatSession(SseEmitter emitter, String sessionId, String question, String ip) {
            this.emitter = emitter;
            this.sessionId = sessionId;
            this.question = question;
            this.ip = ip;
        }

        /** 标记关闭并取消心跳；可重复调用 */
        private void close(String reason) {
            if (closed) {
                return;
            }
            closed = true;
            ScheduledFuture<?> task = heartbeat;
            if (task != null) {
                task.cancel(false);
            }
            log.debug("会话关闭 sessionId={} ip={} reason={}", sessionId, ip, reason);
        }

        /** 正常结束：先标记关闭（阻断后续写帧），再关闭连接 */
        private void complete() {
            close("complete");
            completeQuietly(emitter);
        }
    }
}
