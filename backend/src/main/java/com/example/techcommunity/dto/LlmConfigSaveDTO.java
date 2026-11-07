package com.example.techcommunity.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 管理端保存 LLM 配置（Task-D018）。
 *
 * <p><b>apiKey 语义</b>：为 null / 空白表示「保持原值不变」，避免每次改模型都要重填 key；
 * 需要清空时显式传 {@code clearApiKey=true}。提交上来的 key 只在内存中流转，
 * 加密后落库，绝不写日志。</p>
 */
@Data
@Schema(description = "保存 LLM 配置")
public class LlmConfigSaveDTO {

    @Schema(description = "AI 能力总开关")
    private Boolean enabled;

    @Schema(description = "新的 API Key；留空表示不修改")
    private String apiKey;

    @Schema(description = "是否清空已保存的 key")
    private Boolean clearApiKey;

    @Schema(description = "OpenAI 兼容 base-url")
    private String baseUrl;

    @Schema(description = "模型名")
    private String model;

    @Schema(description = "温度（0~2）")
    private Double temperature;
}
