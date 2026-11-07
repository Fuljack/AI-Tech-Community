package com.example.techcommunity.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 管理端 LLM 配置回显（Task-D018）。
 *
 * <p><b>安全</b>：永远不返回明文 key，只返回「是否已配置 + 脱敏串」。
 * 脱敏规则见 {@code LLMClient#maskKey(String)}，形如 {@code sk-***ab12}。</p>
 */
@Data
@Schema(description = "LLM 运行配置（key 脱敏）")
public class LlmConfigVO {

    @Schema(description = "AI 能力总开关")
    private boolean enabled;

    @Schema(description = "是否已配置 key（含环境变量兜底）")
    private boolean apiKeyConfigured;

    @Schema(description = "脱敏后的 key，未配置为空串")
    private String apiKeyMasked;

    @Schema(description = "key 来源：db=管理端注入 / env=环境变量 / none=未配置")
    private String apiKeySource;

    @Schema(description = "OpenAI 兼容 base-url")
    private String baseUrl;

    @Schema(description = "模型名")
    private String model;

    @Schema(description = "温度")
    private Double temperature;

    @Schema(description = "建连超时（秒）")
    private Integer connectTimeout;

    @Schema(description = "首 token 超时（秒）")
    private Integer firstTokenTimeout;

    @Schema(description = "整体超时（秒）")
    private Integer timeout;

    @Schema(description = "配置最后更新时间")
    private String updatedAt;

    @Schema(description = "当前生效的 LLM 通道是否可用")
    private boolean available;
}
