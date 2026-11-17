package com.fuljack.community.stats.vo;

import java.util.List;
import lombok.Data;

/**
 * 访问统计概览（管理端 GET /api/admin/stats/overview）。
 */
@Data
public class StatsOverviewVO {

    /** 统计日期 yyyy-MM-dd */
    private String date;

    /** 当日 PV */
    private long todayPv;

    /** 当日 UV */
    private long todayUv;

    /** 昨日 PV */
    private long yesterdayPv;

    /** 昨日 UV */
    private long yesterdayUv;

    /** 近 N 日 PV 序列（从早到晚），用于趋势图 */
    private List<DailyCount> trend;

    /** 当日页面访问分布（按 PV 倒序） */
    private List<PageCount> topPages;

    /** 单日计数 */
    @Data
    public static class DailyCount {
        /** 日期 yyyy-MM-dd */
        private String date;
        private long pv;
        private long uv;

        public DailyCount() {
        }

        public DailyCount(String date, long pv, long uv) {
            this.date = date;
            this.pv = pv;
            this.uv = uv;
        }
    }

    /** 单页面计数 */
    @Data
    public static class PageCount {
        /** 页面路径 */
        private String path;
        private long pv;
        private long uv;

        public PageCount() {
        }

        public PageCount(String path, long pv, long uv) {
            this.path = path;
            this.pv = pv;
            this.uv = uv;
        }
    }
}
