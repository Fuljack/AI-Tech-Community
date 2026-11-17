package com.fuljack.community.stats.controller;

import com.fuljack.community.common.Result;
import com.fuljack.community.stats.service.StatsService;
import com.fuljack.community.stats.vo.StatsOverviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 访问统计 Admin Controller（受 AuthInterceptor 保护：/api/admin/**）。
 * 对齐 API_DOCUMENT.md § 5.5：GET /api/admin/stats/overview
 */
@Tag(name = "Admin · Stats", description = "管理端 · 访问统计")
@RestController
@RequestMapping("/api/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {

    private final StatsService statsService;

    @GetMapping("/overview")
    @Operation(summary = "访问统计概览（当日 / 昨日 PV-UV、7 日趋势、页面分布）")
    public Result<StatsOverviewVO> overview() {
        return Result.ok(statsService.overview());
    }
}
