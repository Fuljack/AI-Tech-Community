package com.fuljack.community.stats.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fuljack.community.stats.service.StatsService;
import com.fuljack.community.stats.vo.StatsOverviewVO;
import com.fuljack.community.stats.vo.StatsReportVO;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * 访问统计 Service 实现（Task-C011 / M10）。
 *
 * <p>Redis Key 设计：
 * <pre>
 *   pv:counter:{date}            String   当日 PV 计数器（INCR）
 *   pv:uv:{date}:{ip}            String   访客去重标记（SETNX + TTL 86400），TTL 到期即视为新访客
 *   pv:uvset:{date}              Set      当日 UV 访客集合（SADD + SCARD，TTL 8 天以支撑 7 日趋势）
 *   pv:page:{date}:{path}        String   当日单页面 PV（INCR）
 *   pv:page:uvset:{date}:{path}  Set      当日单页面 UV 访客集合
 * </pre>
 *
 * <p>设计取舍：UV 用「每 IP 一个 TTL key」做去重（过期即新访客，符合按天独立计 UV 的语义），
 * 同时写一份当日 Set 便于 O(1) 取 UV 数量与近 7 日趋势 —— 纯 KEYS/SCAN 扫全库在生产环境不可接受。
 *
 * <p>Redis 不可用时降级：记录日志并返回零值，不影响前台页面渲染。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 站点时区（与 application.yml 的 Jackson time-zone 一致） */
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    /** 单访客去重标记 TTL：1 天 */
    private static final Duration UV_MARKER_TTL = Duration.ofSeconds(86_400);

    /** 当日 UV 集合 TTL：8 天，保证近 7 日趋势里前几天的 UV 仍可查 */
    private static final Duration UV_SET_TTL = Duration.ofDays(8);

    /** 趋势序列长度 */
    private static final int TREND_DAYS = 7;

    /** 当日页面分布最多返回条数 */
    private static final int TOP_PAGE_LIMIT = 10;

    private final StringRedisTemplate redis;

    @Override
    public StatsReportVO report(String path, String ip) {
        LocalDate date = LocalDate.now(ZONE);
        String day = date.format(DATE_FMT);
        String normalizedPath = normalizePath(path);

        StatsReportVO vo = new StatsReportVO();
        vo.setDate(day);

        // 管理端自身访问不计入前台统计
        if (normalizedPath == null) {
            return vo;
        }

        try {
            long pv = redis.opsForValue().increment(pvCounterKey(day));
            markUv(day, ip, uvSetKey(day));
            countPagePv(day, normalizedPath);
            countPageUv(day, normalizedPath, ip);

            vo.setPv(pv);
            vo.setUv(countUv(uvSetKey(day)));
        } catch (Exception e) {
            log.warn("统计上报失败，跳过本次计数：{}", e.getMessage());
        }
        return vo;
    }

    @Override
    public StatsOverviewVO overview() {
        LocalDate today = LocalDate.now(ZONE);
        LocalDate yesterday = today.minusDays(1);

        StatsOverviewVO vo = new StatsOverviewVO();
        vo.setDate(today.format(DATE_FMT));

        try {
            String todayKey = today.format(DATE_FMT);
            String yesterdayKey = yesterday.format(DATE_FMT);

            vo.setTodayPv(readCounter(pvCounterKey(todayKey)));
            vo.setTodayUv(countUv(uvSetKey(todayKey)));
            vo.setYesterdayPv(readCounter(pvCounterKey(yesterdayKey)));
            vo.setYesterdayUv(countUv(uvSetKey(yesterdayKey)));

            vo.setTrend(buildTrend(today));
            vo.setTopPages(buildTopPages(todayKey));
        } catch (Exception e) {
            log.warn("读取统计概览失败：{}", e.getMessage());
        }
        return vo;
    }

    // ===== 内部工具 =====

    /**
     * 记录当日 UV：每 IP 一个去重标记 key（TTL 1 天）+ 写入当日访客集合。
     */
    private void markUv(String day, String ip, String uvSetKey) {
        if (StrUtil.isBlank(ip)) {
            return;
        }
        String marker = "pv:uv:" + day + ":" + ip;
        Boolean first = redis.opsForValue().setIfAbsent(marker, "1", UV_MARKER_TTL);
        if (Boolean.TRUE.equals(first)) {
            redis.opsForSet().add(uvSetKey, ip);
            redis.expire(uvSetKey, UV_SET_TTL);
        }
    }

    private void countPagePv(String day, String path) {
        redis.opsForValue().increment(pvPageKey(day, path));
    }

    private void countPageUv(String day, String path, String ip) {
        if (StrUtil.isBlank(ip)) {
            return;
        }
        String setKey = pvPageUvSetKey(day, path);
        Boolean first = redis.opsForValue().setIfAbsent(
                "pv:page:uv:" + day + ":" + path + ":" + ip, "1", UV_MARKER_TTL);
        if (Boolean.TRUE.equals(first)) {
            redis.opsForSet().add(setKey, ip);
            redis.expire(setKey, UV_SET_TTL);
        }
    }

    /**
     * 近 N 日 PV / UV 趋势（从早到晚）。
     */
    private List<StatsOverviewVO.DailyCount> buildTrend(LocalDate today) {
        List<StatsOverviewVO.DailyCount> trend = new ArrayList<>(TREND_DAYS);
        for (int i = TREND_DAYS - 1; i >= 0; i--) {
            String day = today.minusDays(i).format(DATE_FMT);
            trend.add(new StatsOverviewVO.DailyCount(
                    day,
                    readCounter(pvCounterKey(day)),
                    countUv(uvSetKey(day))
            ));
        }
        return trend;
    }

    /**
     * 当日页面访问分布（PV 倒序）。
     * 用 SCAN 游标遍历当日页面计数器，避免 KEYS 阻塞 Redis 主线程。
     */
    private List<StatsOverviewVO.PageCount> buildTopPages(String day) {
        List<StatsOverviewVO.PageCount> pages = new ArrayList<>();
        String pattern = "pv:page:" + day + ":*";
        try (Cursor<String> cursor = redis.scan(ScanOptions.scanOptions().match(pattern).count(100).build())) {
            while (cursor.hasNext()) {
                String key = cursor.next();
                String path = key.substring(("pv:page:" + day + ":").length());
                pages.add(new StatsOverviewVO.PageCount(
                        path,
                        readCounter(key),
                        countUv(pvPageUvSetKey(day, path))
                ));
            }
        }
        pages.sort(Comparator.comparingLong(StatsOverviewVO.PageCount::getPv).reversed());
        return pages.size() > TOP_PAGE_LIMIT ? pages.subList(0, TOP_PAGE_LIMIT) : pages;
    }

    private long readCounter(String key) {
        String value = redis.opsForValue().get(key);
        if (StrUtil.isBlank(value)) {
            return 0L;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private long countUv(String uvSetKey) {
        Long size = redis.opsForSet().size(uvSetKey);
        return size == null ? 0L : size;
    }

    /**
     * 路径归一化：
     *  - 去掉 query string 与 hash
     *  - 去掉末尾斜杠（根路径保留 "/"）
     *  - 拒绝管理端路径（作者自己的后台浏览不计入前台 PV）
     *  - 超长截断
     */
    private String normalizePath(String rawPath) {
        if (StrUtil.isBlank(rawPath)) {
            return null;
        }
        String path = rawPath.trim();
        int cut = path.indexOf('?');
        if (cut > -1) {
            path = path.substring(0, cut);
        }
        cut = path.indexOf('#');
        if (cut > -1) {
            path = path.substring(0, cut);
        }
        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        if (path.startsWith("/admin")) {
            return null;
        }
        return path.length() > 200 ? path.substring(0, 200) : path;
    }

    private String pvCounterKey(String day) {
        return "pv:counter:" + day;
    }

    private String uvSetKey(String day) {
        return "pv:uvset:" + day;
    }

    private String pvPageKey(String day, String path) {
        return "pv:page:" + day + ":" + path;
    }

    private String pvPageUvSetKey(String day, String path) {
        return "pv:page:uvset:" + day + ":" + path;
    }
}
