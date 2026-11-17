package com.fuljack.community.ai.llm;

import com.fuljack.community.ai.controller.AiChatController;

/**
 * LLM 调用异常（Task-D015）。
 *
 * <p>约束（PROJECT_DESIGN §6.8 / §6.9）：</p>
 * <ul>
 *   <li>{@link #getMessage()} 只包含<b>我方</b>编写的概括性文案，<b>绝不</b>携带上游错误原文；</li>
 *   <li>上游响应体只允许在 DEBUG 日志中以脱敏片段形式出现（key 打码 {@code sk-***}）；</li>
 *   <li>上层（AiChatController）捕获本异常后统一输出兜底话术，不允许把异常信息透给访客。</li>
 * </ul>
 */
public class LLMException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 失败原因分类，上层据此决定降级话术与是否重试 */
    public enum Reason {
        /** 未启用 / 未配置 api-key：不调 LLM，走兜底 */
        UNAVAILABLE,
        /** 401 / 403：key 无效或无权限，不重试 */
        UNAUTHORIZED,
        /** 429：被上游限流，可重试 */
        RATE_LIMITED,
        /** 5xx：上游服务异常，可重试 */
        SERVER_ERROR,
        /** 其它 4xx：请求本身有问题，不重试 */
        CLIENT_ERROR,
        /** 首 token 超时 */
        FIRST_TOKEN_TIMEOUT,
        /** 整体超时 */
        TIMEOUT,
        /** 网络 / 连接异常 */
        NETWORK,
        /** 上游返回体无法解析 */
        BAD_RESPONSE,
        /** 下游（SSE 客户端）已断开，主动中止读取 */
        DOWNSTREAM_CLOSED
    }

    private final Reason reason;

    /** 上游 HTTP 状态码；未拿到响应时为 0 */
    private final int httpStatus;

    /** 是否允许重试（仅"上游侧失败且尚未产出内容"时为 true） */
    private final boolean retryable;

    public LLMException(Reason reason, int httpStatus, boolean retryable, String message) {
        this(reason, httpStatus, retryable, message, null);
    }

    public LLMException(Reason reason, int httpStatus, boolean retryable, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
        this.httpStatus = httpStatus;
        this.retryable = retryable;
    }

    public Reason getReason() {
        return reason;
    }

    public int getHttpStatus() {
        return httpStatus;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
