package com.example.techcommunity.controller;

import com.example.techcommunity.common.Result;
import com.example.techcommunity.dto.LlmConfigSaveDTO;
import com.example.techcommunity.llm.LLMClient;
import com.example.techcommunity.service.LlmConfigService;
import com.example.techcommunity.vo.LlmConfigVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 管理端 · LLM 配置（Task-D018）：GET/PUT /api/admin/llm/config、POST /api/admin/llm/test。
 *
 * <p>受 {@code AuthInterceptor} 统一保护（/api/admin/** 需要 JWT），只对已登录管理员开放。</p>
 *
 * <p><b>安全</b>：GET 只返回脱敏 key；PUT 收到的明文 key 不写日志、只在内存中加密后落库；
 * 连通性自测不返回上游原始错误体，仅返回我方概括文案。</p>
 */
@Slf4j
@Tag(name = "Admin · LLM", description = "管理端 · LLM 配置")
@RestController
@RequestMapping("/api/admin/llm")
@RequiredArgsConstructor
public class AdminLlmConfigController {

    private final LlmConfigService llmConfigService;

    private final LLMClient llmClient;

    @GetMapping("/config")
    @Operation(summary = "读取 LLM 运行配置（key 脱敏）")
    public Result<LlmConfigVO> get() {
        return Result.ok(llmConfigService.current());
    }

    @PutMapping("/config")
    @Operation(summary = "保存 LLM 配置（apiKey 留空表示不修改）")
    public Result<LlmConfigVO> save(@RequestBody LlmConfigSaveDTO dto) {
        return Result.ok("配置已保存", llmConfigService.save(dto));
    }

    @PostMapping("/test")
    @Operation(summary = "连通性自测：用当前生效配置向上游发一次极短请求")
    public Result<Map<String, Object>> test() {
        LlmConfigVO config = llmConfigService.current();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("model", config.getModel());
        data.put("baseUrl", config.getBaseUrl());
        if (!config.isApiKeyConfigured()) {
            data.put("ok", false);
            data.put("elapsedMs", 0);
            data.put("message", "尚未配置 API Key，无法自测");
            return Result.ok(data);
        }
        if (!config.isEnabled()) {
            data.put("ok", false);
            data.put("elapsedMs", 0);
            data.put("message", "AI 能力总开关已关闭，无法自测");
            return Result.ok(data);
        }
        long start = System.currentTimeMillis();
        boolean ok = llmClient.ping();
        data.put("ok", ok);
        data.put("elapsedMs", System.currentTimeMillis() - start);
        data.put("message", ok ? "上游连通，鉴权通过" : "自测失败：上游不可达、鉴权不通过或响应超时");
        return Result.ok(data);
    }
}
