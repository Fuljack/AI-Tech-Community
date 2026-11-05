package com.example.techcommunity.llm;

/**
 * LLM 对话消息（role + content），仅承载 OpenAI 兼容协议的 messages 元素。
 *
 * <p>注意：sessionId、IP 等请求元信息一律不进 Prompt（PROJECT_DESIGN §6.4 硬规则 4）。</p>
 */
public record ChatMessage(String role, String content) {

    public static final String ROLE_SYSTEM = "system";
    public static final String ROLE_USER = "user";
    public static final String ROLE_ASSISTANT = "assistant";

    public static ChatMessage system(String content) {
        return new ChatMessage(ROLE_SYSTEM, content);
    }

    public static ChatMessage user(String content) {
        return new ChatMessage(ROLE_USER, content);
    }

    public static ChatMessage assistant(String content) {
        return new ChatMessage(ROLE_ASSISTANT, content);
    }
}
