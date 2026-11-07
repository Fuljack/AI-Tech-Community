package com.example.techcommunity.llm;

import com.example.techcommunity.llm.LLMException.Reason;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

/**
 * LLM 客户端（Task-D015）：OpenAI 兼容协议 {@code POST /v1/chat/completions}。
 *
 * <p><b>能力</b></p>
 * <ul>
 *   <li>{@link #stream} / {@link #streamAnswer}：SSE 流式调用，逐 delta 回调；</li>
 *   <li>{@link #chat}：非流式调用，仅用于连通性自测；</li>
 *   <li>{@link #isAvailable()}：key 是否配置，未配置时上层直接走兜底话术（不抛异常）。</li>
 * </ul>
 *
 * <p><b>超时分层</b>（PROJECT_DESIGN §6.8）：建连 {@code connect-timeout} / 首 token
 * {@code first-token-timeout} / 整体 {@code timeout}；后两者由一个守护调度线程在到点时
 * 关闭上游流实现（JDK HttpClient 的读流没有 per-read 超时）。</p>
 *
 * <p><b>失败处理</b>：401/403、429、5xx、超时、网络异常统一包装为 {@link LLMException}，
 * 消息体只含我方概括文案，<b>不透传上游错误原文</b>；仅"尚未产出任何增量"时才重试，
 * 避免内容重复。日志中 key 一律打码 {@code sk-***}。</p>
 */
@Slf4j
@Component
public class LLMClient {

    /** 日志里 key 的统一马赛克 */
    public static final String MASKED_KEY = "sk-***";

    /** 未配置 key 时的占位文案 */
    public static final String EMPTY_KEY = "<empty>";

    /** 上游错误体里可能出现的 key 形态，日志脱敏用 */
    private static final Pattern KEY_PATTERN = Pattern.compile("sk-[A-Za-z0-9_\\-]{4,}");

    /** 上游错误体在日志中的最大截取长度 */
    private static final int LOG_BODY_LIMIT = 300;

    /** 读上游错误体时的最大字节数（防止异常响应体过大） */
    private static final int READ_BODY_LIMIT = 8192;

    private final LlmProperties properties;

    private final ObjectMapper objectMapper;

    private HttpClient httpClient;

    /** 上游 completions 端点；base-url 可在管理端热改，故读取时按需重建 */
    private volatile URI completionsUri;

    /** 上次构建端点时使用的 base-url（Task-D018 热更新判定） */
    private volatile String endpointBase;

    private ScheduledExecutorService watchdog;

    public LLMClient(LlmProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /** 流式增量回调；抛 IOException 表示下游（SSE 连接）已断开，应立刻停止读取上游 */
    @FunctionalInterface
    public interface DeltaListener {
        void onDelta(String delta) throws IOException;
    }

    @PostConstruct
    void init() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.max(1, properties.getConnectTimeout())))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.endpointBase = currentBaseUrl();
        this.completionsUri = URI.create(resolveEndpoint());
        this.watchdog = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "llm-watchdog");
            thread.setDaemon(true);
            return thread;
        });
        if (isAvailable()) {
            log.info("LLM 已就绪 endpoint={} model={} temperature={} timeout={}s(connect={}s/firstToken={}s) retries={} key={}",
                    completionsUri, properties.getModel(), properties.getTemperature(),
                    properties.getTimeout(), properties.getConnectTimeout(),
                    properties.getFirstTokenTimeout(), properties.getMaxRetries(), maskKey());
        } else {
            log.warn("LLM 未启用（llm.enabled={}）或未配置 api-key，AI 助手将直接走兜底话术；"
                            + "可在管理端「系统设置」页注入 API Key（任务键 {}）key={}",
                    properties.isEnabled(), "D018", maskKey());
        }
    }

    @PreDestroy
    void shutdown() {
        if (watchdog != null) {
            watchdog.shutdownNow();
        }
    }

    /** 通道是否可用：总开关开启且已配置 key */
    public boolean isAvailable() {
        return properties.isEnabled() && properties.hasApiKey();
    }

    /** 当前模型名 */
    public String getModel() {
        return properties.getModel();
    }

    /** 打码后的 key，可安全写入日志 */
    public String maskKey() {
        return maskKey(properties.getApiKey());
    }

    /** 任意 key 打码：统一输出 {@code sk-***}（未配置时输出 {@code <empty>}） */
    public static String maskKey(String apiKey) {
        return (apiKey == null || apiKey.isBlank()) ? EMPTY_KEY : MASKED_KEY;
    }

    // ------------------------------------------------------------------
    // 流式调用
    // ------------------------------------------------------------------

    /**
     * 按 §6.4 模板拼 Prompt 后流式调用：System（含资料）+ 历史 + 当前问题。
     *
     * @param context  检索出的资料正文（已裁剪 / 已剥离标签）
     * @param history  最近 3 轮对话，可为 null
     * @param question 访客问题（内部会做清洗与 {@code <<< >>>} 隔离）
     * @param listener 增量回调
     */
    public LLMStreamResult streamAnswer(String context, List<ChatMessage> history, String question,
                                        DeltaListener listener) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(PromptTemplates.system(context)));
        if (history != null && !history.isEmpty()) {
            messages.addAll(history);
        }
        messages.add(ChatMessage.user(PromptTemplates.user(question)));
        return stream(messages, listener);
    }

    /** 便捷重载：无历史上下文 */
    public LLMStreamResult streamAnswer(String context, String question, DeltaListener listener) {
        return streamAnswer(context, null, question, listener);
    }

    /**
     * 流式调用。
     *
     * <p>未配置 key 时<b>不抛异常</b>，返回 {@code available=false / success=false} 的结果，
     * 由上层输出兜底话术（§6.8）；调用真实上游失败时抛 {@link LLMException}。</p>
     */
    public LLMStreamResult stream(List<ChatMessage> messages, DeltaListener listener) {
        if (!isAvailable()) {
            log.error("LLM 未配置 api-key，跳过调用并交由上层降级 key={}", maskKey());
            return LLMStreamResult.builder()
                    .success(false)
                    .available(false)
                    .failureReason(Reason.UNAVAILABLE)
                    .httpStatus(0)
                    .content("")
                    .charCount(0)
                    .firstTokenMillis(-1L)
                    .build();
        }

        int maxAttempts = Math.max(0, properties.getMaxRetries()) + 1;
        AtomicBoolean emitted = new AtomicBoolean(false);
        LLMException lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return doStream(messages, delta -> {
                    emitted.set(true);
                    listener.onDelta(delta);
                });
            } catch (LLMException e) {
                lastError = e;
                boolean canRetry = e.isRetryable() && !emitted.get() && attempt < maxAttempts;
                log.warn("LLM 流式调用失败 attempt={}/{} reason={} status={} 已产出内容={} 将重试={} detail={}",
                        attempt, maxAttempts, e.getReason(), e.getHttpStatus(), emitted.get(), canRetry, e.getMessage());
                if (!canRetry) {
                    throw e;
                }
                backoff(attempt);
            }
        }
        throw lastError;
    }

    private void backoff(int attempt) {
        long wait = Math.max(0L, properties.getRetryBackoff()) * attempt;
        try {
            Thread.sleep(wait);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new LLMException(Reason.NETWORK, 0, false, "LLM 重试等待被中断", interrupted);
        }
    }

    private LLMStreamResult doStream(List<ChatMessage> messages, DeltaListener listener) {
        long start = System.currentTimeMillis();
        String requestBody = buildRequestBody(messages, true);
        HttpRequest request = newRequest(requestBody, "text/event-stream");

        HttpResponse<InputStream> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
        } catch (HttpConnectTimeoutException e) {
            throw new LLMException(Reason.NETWORK, 0, true,
                    "连接 LLM 服务超时（" + properties.getConnectTimeout() + "s）", e);
        } catch (HttpTimeoutException e) {
            throw new LLMException(Reason.TIMEOUT, 0, true,
                    "等待 LLM 响应头超时（" + properties.getTimeout() + "s）", e);
        } catch (IOException e) {
            throw new LLMException(Reason.NETWORK, 0, true, "调用 LLM 服务失败（网络异常）", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LLMException(Reason.NETWORK, 0, false, "LLM 调用被中断", e);
        }

        int status = response.statusCode();
        if (status != 200) {
            String upstream = readQuietly(response.body(), READ_BODY_LIMIT);
            log.error("LLM 返回非 200 status={} 耗时={}ms key={} upstream={}",
                    status, System.currentTimeMillis() - start, maskKey(), sanitizeForLog(upstream));
            throw new LLMException(mapStatus(status), status, isRetryableStatus(status),
                    "LLM 上游返回状态码 " + status);
        }

        return consumeStream(response.body(), listener, start);
    }

    /** 消费 SSE 流：解析 {@code data: {...}} 帧，逐 delta 回调，并处理两种超时与下游断连 */
    private LLMStreamResult consumeStream(InputStream body, DeltaListener listener, long start) {
        AtomicBoolean firstTokenSeen = new AtomicBoolean(false);
        AtomicReference<String> abortCause = new AtomicReference<>();
        AtomicBoolean downstreamClosed = new AtomicBoolean(false);
        AtomicReference<Integer> promptTokens = new AtomicReference<>();
        AtomicReference<Integer> completionTokens = new AtomicReference<>();
        StringBuilder content = new StringBuilder();
        long[] firstTokenMillis = {-1L};

        long firstTokenDeadline = Math.max(1, properties.getFirstTokenTimeout());
        long overallDeadline = Math.max(firstTokenDeadline, properties.getTimeout());
        ScheduledFuture<?> firstTokenTask = watchdog.schedule(
                () -> abort(abortCause, "first-token", body), firstTokenDeadline, TimeUnit.SECONDS);
        ScheduledFuture<?> overallTask = watchdog.schedule(
                () -> abort(abortCause, "overall", body), overallDeadline, TimeUnit.SECONDS);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith(":")) {
                    continue;
                }
                if (!trimmed.startsWith("data:")) {
                    continue;
                }
                String payload = trimmed.substring("data:".length()).trim();
                if (payload.isEmpty()) {
                    continue;
                }
                if ("[DONE]".equals(payload)) {
                    break;
                }
                JsonNode node = parseFrame(payload);
                if (node == null) {
                    continue;
                }
                JsonNode usage = node.path("usage");
                if (usage.isObject()) {
                    if (usage.hasNonNull("prompt_tokens")) {
                        promptTokens.set(usage.get("prompt_tokens").asInt());
                    }
                    if (usage.hasNonNull("completion_tokens")) {
                        completionTokens.set(usage.get("completion_tokens").asInt());
                    }
                }
                JsonNode choices = node.path("choices");
                if (!choices.isArray() || choices.isEmpty()) {
                    continue;
                }
                String delta = choices.get(0).path("delta").path("content").asText("");
                if (delta.isEmpty()) {
                    continue;
                }
                if (firstTokenSeen.compareAndSet(false, true)) {
                    firstTokenMillis[0] = System.currentTimeMillis() - start;
                    firstTokenTask.cancel(false);
                }
                content.append(delta);
                try {
                    listener.onDelta(delta);
                } catch (IOException e) {
                    // 访客关页面 / 点停止 → 立刻中止读取，避免继续烧 token（§6.7）
                    downstreamClosed.set(true);
                    throw e;
                }
            }
        } catch (IOException e) {
            throw toStreamException(e, abortCause.get(), downstreamClosed.get(), content.length(), firstTokenSeen.get());
        } finally {
            firstTokenTask.cancel(false);
            overallTask.cancel(false);
            closeQuietly(body);
        }

        String cause = abortCause.get();
        if (cause != null) {
            // 流被异常关闭但没走到 IOException 分支时，同样按超时处理
            throw toStreamException(new IOException("stream aborted"), cause, downstreamClosed.get(),
                    content.length(), firstTokenSeen.get());
        }

        long elapsed = System.currentTimeMillis() - start;
        log.info("LLM 流式完成 model={} 耗时={}ms 首token={}ms 字符数={} promptTokens={} completionTokens={} key={}",
                properties.getModel(), elapsed, firstTokenMillis[0], content.length(),
                promptTokens.get(), completionTokens.get(), maskKey());
        return LLMStreamResult.builder()
                .success(true)
                .available(true)
                .httpStatus(200)
                .content(content.toString())
                .charCount(content.length())
                .elapsedMillis(elapsed)
                .firstTokenMillis(firstTokenMillis[0])
                .promptTokens(promptTokens.get())
                .completionTokens(completionTokens.get())
                .build();
    }

    /** 到点关闭上游流，并记录中止原因（关闭会让阻塞中的 read 抛 IOException） */
    private void abort(AtomicReference<String> abortCause, String cause, InputStream body) {
        if (abortCause.compareAndSet(null, cause)) {
            closeQuietly(body);
        }
    }

    private LLMException toStreamException(IOException e, String abortCause, boolean downstreamClosed,
                                           int producedChars, boolean firstTokenSeen) {
        long elapsed = 0L;
        if (downstreamClosed) {
            log.info("LLM 读取因下游断开而中止 已产出字符数={}", producedChars);
            return new LLMException(Reason.DOWNSTREAM_CLOSED, 200, false, "下游已断开，已中止读取上游", e);
        }
        if ("first-token".equals(abortCause) && !firstTokenSeen) {
            log.error("LLM 首 token 超时（{}s）key={}", properties.getFirstTokenTimeout(), maskKey());
            return new LLMException(Reason.FIRST_TOKEN_TIMEOUT, 200, true,
                    "首 token 超时（" + properties.getFirstTokenTimeout() + "s）", e);
        }
        if ("overall".equals(abortCause)) {
            log.error("LLM 整体超时（{}s）已产出字符数={} key={}",
                    properties.getTimeout(), producedChars, maskKey());
            return new LLMException(Reason.TIMEOUT, 200, true,
                    "LLM 流式读取超时（" + properties.getTimeout() + "s）", e);
        }
        log.error("读取 LLM 流失败 已产出字符数={} key={} cause={}", producedChars, maskKey(), e.getMessage());
        return new LLMException(Reason.NETWORK, 200, producedChars == 0, "读取 LLM 流失败", e);
    }

    private JsonNode parseFrame(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (IOException e) {
            log.debug("忽略无法解析的 SSE 帧（前 {} 字）：{}", LOG_BODY_LIMIT, sanitizeForLog(payload));
            return null;
        }
    }

    // ------------------------------------------------------------------
    // 非流式调用（仅连通性自测）
    // ------------------------------------------------------------------

    /**
     * 非流式调用，仅用于连通性自测（§6.11 D015）。
     *
     * @return 模型回复正文；未配置 key 时返回 {@code null}（不抛异常）
     * @throws LLMException 上游失败时抛出（消息体不含上游原文）
     */
    public String chat(String systemPrompt, String userPrompt) {
        if (!isAvailable()) {
            log.warn("LLM 未配置 api-key，跳过非流式调用 key={}", maskKey());
            return null;
        }
        List<ChatMessage> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(ChatMessage.system(systemPrompt));
        }
        messages.add(ChatMessage.user(userPrompt == null ? "" : userPrompt));

        long start = System.currentTimeMillis();
        HttpRequest request = newRequest(buildRequestBody(messages, false), "application/json");
        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpConnectTimeoutException e) {
            throw new LLMException(Reason.NETWORK, 0, true,
                    "连接 LLM 服务超时（" + properties.getConnectTimeout() + "s）", e);
        } catch (HttpTimeoutException e) {
            throw new LLMException(Reason.TIMEOUT, 0, true,
                    "LLM 请求超时（" + properties.getTimeout() + "s）", e);
        } catch (IOException e) {
            throw new LLMException(Reason.NETWORK, 0, true, "调用 LLM 服务失败（网络异常）", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LLMException(Reason.NETWORK, 0, false, "LLM 调用被中断", e);
        }

        int status = response.statusCode();
        long elapsed = System.currentTimeMillis() - start;
        if (status != 200) {
            log.error("LLM 非流式调用失败 status={} 耗时={}ms key={} upstream={}",
                    status, elapsed, maskKey(), sanitizeForLog(response.body()));
            throw new LLMException(mapStatus(status), status, isRetryableStatus(status),
                    "LLM 上游返回状态码 " + status);
        }
        JsonNode root = parseFrame(response.body());
        if (root == null) {
            throw new LLMException(Reason.BAD_RESPONSE, status, false, "LLM 返回体无法解析");
        }
        JsonNode choice = root.path("choices").path(0);
        String content = choice.path("message").path("content").asText("");
        JsonNode usage = root.path("usage");
        log.info("LLM 非流式完成 model={} 耗时={}ms 字符数={} promptTokens={} completionTokens={} key={}",
                properties.getModel(), elapsed, content.length(),
                usage.hasNonNull("prompt_tokens") ? usage.get("prompt_tokens").asInt() : null,
                usage.hasNonNull("completion_tokens") ? usage.get("completion_tokens").asInt() : null,
                maskKey());
        return content;
    }

    /**
     * 连通性自测：key 已配置时发一次极短的非流式请求。
     *
     * @return true 表示上游可达且鉴权通过
     */
    public boolean ping() {
        if (!isAvailable()) {
            log.warn("LLM 连通性自测跳过：未配置 api-key key={}", maskKey());
            return false;
        }
        long start = System.currentTimeMillis();
        try {
            String reply = chat("你是一个连通性测试助手，只回答 OK。", "回复两个字符：OK");
            boolean ok = reply != null && !reply.isBlank();
            log.info("LLM 连通性自测 {} 耗时={}ms model={} key={}",
                    ok ? "通过" : "失败（空回复）", System.currentTimeMillis() - start,
                    properties.getModel(), maskKey());
            return ok;
        } catch (LLMException e) {
            log.warn("LLM 连通性自测失败 耗时={}ms reason={} status={} detail={}",
                    System.currentTimeMillis() - start, e.getReason(), e.getHttpStatus(), e.getMessage());
            return false;
        }
    }

    // ------------------------------------------------------------------
    // 请求构造 / 工具方法
    // ------------------------------------------------------------------

    private HttpRequest newRequest(String jsonBody, String accept) {
        return HttpRequest.newBuilder(currentEndpoint())
                .timeout(Duration.ofSeconds(Math.max(1, properties.getTimeout())))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("Accept", accept)
                .header("Authorization", "Bearer " + properties.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                .build();
    }

    private String buildRequestBody(List<ChatMessage> messages, boolean stream) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", properties.getModel());
        ArrayNode array = root.putArray("messages");
        for (ChatMessage message : messages) {
            ObjectNode item = array.addObject();
            item.put("role", message.role());
            item.put("content", message.content());
        }
        root.put("stream", stream);
        root.put("temperature", properties.getTemperature());
        if (stream) {
            // 流式下只有显式声明才会在最后一帧返回 usage（用于日志记录 token 用量）
            root.putObject("stream_options").put("include_usage", true);
        }
        return root.toString();
    }

    /** 当前生效端点：base-url 被管理端热改时重建 URI（Task-D018，避免必须重启才换供应商） */
    private URI currentEndpoint() {
        String base = currentBaseUrl();
        if (!base.equals(endpointBase)) {
            synchronized (this) {
                if (!base.equals(endpointBase)) {
                    this.completionsUri = URI.create(resolveEndpoint());
                    this.endpointBase = base;
                    log.info("LLM base-url 已变更，重建端点 endpoint={}", this.completionsUri);
                }
            }
        }
        return completionsUri;
    }

    /** 当前 base-url（去除首尾空白） */
    private String currentBaseUrl() {
        return properties.getBaseUrl() == null ? "" : properties.getBaseUrl().trim();
    }

    /** base-url 归一化：兼容 {@code https://host}、{@code https://host/}、{@code https://host/v1}、完整端点 */
    private String resolveEndpoint() {
        String base = currentBaseUrl();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.isEmpty()) {
            // 兜底默认：阿里云百炼 OpenAI 兼容模式（正常由 application.yml 的 llm.base-url 提供）
            base = "https://dashscope.aliyuncs.com/compatible-mode/v1";
        }
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        if (base.endsWith("/v1")) {
            return base + "/chat/completions";
        }
        return base + "/v1/chat/completions";
    }

    private Reason mapStatus(int status) {
        if (status == 401 || status == 403) {
            return Reason.UNAUTHORIZED;
        }
        if (status == 429) {
            return Reason.RATE_LIMITED;
        }
        if (status >= 500) {
            return Reason.SERVER_ERROR;
        }
        return Reason.CLIENT_ERROR;
    }

    private boolean isRetryableStatus(int status) {
        return status == 429 || status >= 500;
    }

    /** 日志脱敏：key 形态一律替换为 {@code sk-***}，压掉换行，限制长度 */
    static String sanitizeForLog(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        String masked = KEY_PATTERN.matcher(raw).replaceAll(MASKED_KEY);
        masked = masked.replaceAll("[\\r\\n\\t]+", " ");
        return masked.length() > LOG_BODY_LIMIT ? masked.substring(0, LOG_BODY_LIMIT) + "..." : masked;
    }

    private static String readQuietly(InputStream in, int limit) {
        if (in == null) {
            return "";
        }
        try (InputStream stream = in) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int total = 0;
            int read;
            while (total < limit && (read = stream.read(buffer)) != -1) {
                out.write(buffer, 0, Math.min(read, limit - total));
                total += read;
            }
            return out.toString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    private static void closeQuietly(InputStream in) {
        if (in == null) {
            return;
        }
        try {
            in.close();
        } catch (IOException ignored) {
            // 关闭上游流失败无需处理
        }
    }
}
