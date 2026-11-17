package com.fuljack.community.infra.utils;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 统一封装（Task-D017-2，对应 PROJECT_DESIGN § 6.5 / § 6.7）。
 *
 * <p><b>设计目标</b>：AI 助手的三级限流与匿名会话上下文都依赖 Redis，
 * 但 Redis 只是「成本控制 + 体验增强」组件，<b>不允许它把接口拖垮</b>（§6.8）。
 * 因此这里对每个操作做统一兜底：</p>
 *
 * <ul>
 *   <li>限流类操作（{@link #acquireLock} / {@link #incrementWithExpireAt}）失败时
 *       <b>降级放行</b>，并用 {@code -1} / {@code true} 这类「无限制」返回值表达，
 *       让调用方无需感知异常；</li>
 *   <li>上下文类操作（{@link #pushCapped} / {@link #range}）失败时退化为空集合，
 *       使会话表现为「单轮问答」（功能可用，只是不能追问）；</li>
 *   <li>告警日志做 60s 抑制，避免 Redis 长时间不可用时刷爆日志。</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisUtil {

    /** 同一类告警的最小间隔（毫秒） */
    private static final long WARN_INTERVAL_MILLIS = 60_000L;

    private final StringRedisTemplate redis;

    /** 上次打 warning 的时间戳（用于抑制重复告警） */
    private final AtomicLong lastWarnAt = new AtomicLong(0L);

    /**
     * L1 短窗限流：{@code SET key 1 NX EX ttl}。
     *
     * @param key        限流 Key
     * @param ttlSeconds 窗口秒数
     * @return {@code true} 表示获得令牌（或 Redis 不可用已降级放行）；{@code false} 表示窗口内已用过
     */
    public boolean acquireLock(String key, long ttlSeconds) {
        try {
            Boolean acquired = redis.opsForValue().setIfAbsent(key, "1", Duration.ofSeconds(ttlSeconds));
            return Boolean.TRUE.equals(acquired);
        } catch (Exception e) {
            warn("L1 限流 SET NX", key, e);
            // 降级放行：Redis 抖动不应让 AI 页面整体不可用（§6.7）
            return true;
        }
    }

    /**
     * 计数器自增，并在首次自增时设置绝对过期时间（当日配额 / 全站预算）。
     *
     * @param key      计数 Key
     * @param expireAt 过期时间点（次日 0 点）
     * @return 自增后的值；<b>Redis 不可用时返回 {@code -1}</b>（调用方按「不限制」处理）
     */
    public long incrementWithExpireAt(String key, Instant expireAt) {
        try {
            Long value = redis.opsForValue().increment(key);
            if (value != null && value == 1L && expireAt != null) {
                redis.expireAt(key, expireAt);
            }
            return value == null ? -1L : value;
        } catch (Exception e) {
            warn("计数器 INCR", key, e);
            return -1L;
        }
    }

    /** 读取计数器当前值；Redis 不可用返回 -1（仅用于日志 / 排查） */
    public long getCounter(String key) {
        try {
            String value = redis.opsForValue().get(key);
            return value == null ? 0L : Long.parseLong(value);
        } catch (Exception e) {
            warn("计数器 GET", key, e);
            return -1L;
        }
    }

    /**
     * 向 LIST 追加元素并裁剪保留尾部 N 条，同时刷新 TTL（会话上下文归档）。
     *
     * @param key      List Key
     * @param values   待追加元素（按顺序 RPUSH）
     * @param keepLast 仅保留末尾多少条（对应 {@code LTRIM -N -1}）
     * @param ttl      过期时间（每次续期）
     * @return {@code true} 表示写入成功；{@code false} 表示 Redis 不可用（退化为单轮问答）
     */
    public boolean pushCapped(String key, List<String> values, long keepLast, Duration ttl) {
        if (values == null || values.isEmpty()) {
            return true;
        }
        try {
            redis.opsForList().rightPushAll(key, values);
            if (keepLast > 0) {
                redis.opsForList().trim(key, -keepLast, -1);
            }
            if (ttl != null) {
                redis.expire(key, ttl);
            }
            return true;
        } catch (Exception e) {
            warn("LIST RPUSH", key, e);
            return false;
        }
    }

    /**
     * 读取 LIST 区间（{@code LRANGE}）。
     *
     * @param key   List Key
     * @param start 起始下标（负数表示从尾部计）
     * @param end   结束下标（含）
     * @return 元素列表；Redis 不可用或 Key 不存在时返回空列表（调用方视为「无历史」）
     */
    public List<String> range(String key, long start, long end) {
        try {
            List<String> values = redis.opsForList().range(key, start, end);
            return values == null ? new ArrayList<>() : values;
        } catch (Exception e) {
            warn("LIST LRANGE", key, e);
            return new ArrayList<>();
        }
    }

    /** 删除 Key（会话重置 / 排查用） */
    public boolean delete(String key) {
        try {
            return Boolean.TRUE.equals(redis.delete(key));
        } catch (Exception e) {
            warn("DEL", key, e);
            return false;
        }
    }

    /**
     * 降级告警：同一 60s 窗口内只打一条 warning，其余降为 debug，避免日志风暴。
     */
    private void warn(String action, String key, Exception e) {
        long now = System.currentTimeMillis();
        long last = lastWarnAt.get();
        if (now - last > WARN_INTERVAL_MILLIS && lastWarnAt.compareAndSet(last, now)) {
            log.warn("Redis {} 失败，本次降级处理（key={}）：{}", action, key, e.getMessage());
        } else {
            log.debug("Redis {} 失败（告警已抑制）key={}：{}", action, key, e.getMessage());
        }
    }
}
