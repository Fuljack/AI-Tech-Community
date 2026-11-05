package com.example.techcommunity.llm;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * LLM 配置项（Task-D015）：对应 application.yml 的 {@code llm.*}。
 *
 * <p>安全约定（PROJECT_DESIGN §6.9）：api-key 只允许来自环境变量 {@code LLM_API_KEY}，
 * yml 中写作 {@code ${LLM_API_KEY:}}，禁止硬编码真实 key。</p>
 *
 * <p>超时分层（§6.8）：connect-timeout 建连 / first-token-timeout 首 token / timeout 整体。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    /** 总开关：false 时 isAvailable() 恒为 false，等价于未配置 key */
    private boolean enabled = true;

    /** API Key（仅从环境变量注入，默认空串） */
    private String apiKey = "";

    /** OpenAI 兼容协议的 base-url，如 https://api.deepseek.com */
    private String baseUrl = "https://api.deepseek.com";

    /** 模型名 */
    private String model = "deepseek-chat";

    /** 温度：问答场景 0.5（TECH_STACK §4.2） */
    private double temperature = 0.5D;

    /** 建连超时（秒） */
    private int connectTimeout = 5;

    /** 首 token 超时（秒），超过即判定失败并关闭上游连接 */
    private int firstTokenTimeout = 20;

    /** 整体超时（秒） */
    private int timeout = 60;

    /** 失败重试次数（不含首次调用）；仅在尚未输出任何增量时重试 */
    private int maxRetries = 1;

    /** 重试退避（毫秒） */
    private long retryBackoff = 500L;

    /** 是否已配置 key（仅判断非空白，不校验格式） */
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
