package com.fuljack.community.message.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fuljack.community.common.BusinessException;
import com.fuljack.community.message.dto.MessageQuery;
import com.fuljack.community.message.dto.MessageSaveDTO;
import com.fuljack.community.message.entity.Message;
import com.fuljack.community.message.mapper.MessageMapper;
import com.fuljack.community.message.service.MessageService;
import com.fuljack.community.message.vo.MessageVO;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * 留言 Service 实现（Task-C010 / M9）。
 *
 * <p>关键点：
 *  - IP 限流用 Redis ZSET 做「滑动窗口」：key = message:rate:{ip}，窗口 60s / 1 次。
 *  - Redis 不可用时降级放行（只打日志），避免 Redis 抖动导致站点留言功能整体不可用。
 *  - email / ip 仅管理端可见，前台列表一律抹掉。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl implements MessageService {

    /** 限流窗口：60 秒 */
    private static final long RATE_WINDOW_MILLIS = 60_000L;

    /** 窗口内允许的最大条数 */
    private static final int RATE_LIMIT = 1;

    private final MessageMapper messageMapper;
    private final StringRedisTemplate redis;

    @Override
    public MessageVO createMessage(MessageSaveDTO dto, String ip) {
        checkRateLimit(ip);

        // targetType=article 时必须带 targetId；home 场景强制清空 targetId
        Long targetId = null;
        if ("article".equals(dto.getTargetType())) {
            if (dto.getTargetId() == null) {
                throw new BusinessException(400, "文章留言必须指定文章");
            }
            targetId = dto.getTargetId();
        }

        Message entity = new Message();
        entity.setNickname(dto.getNickname().trim());
        entity.setEmail(StrUtil.isBlank(dto.getEmail()) ? null : dto.getEmail().trim());
        entity.setContent(dto.getContent().trim());
        entity.setTargetType(dto.getTargetType());
        entity.setTargetId(targetId);
        entity.setIp(ip);
        // 新留言默认显示（见 DATABASE_DESIGN §3.4 status DEFAULT 1），管理端可切换隐藏
        entity.setStatus(1);
        messageMapper.insert(entity);
        // create_time 由数据库默认值（datetime('now','localtime')）填充，插入后 Java 侧仍是 null，
        // 回查一次拿服务端权威值，前端乐观更新直接用，避免客户端拼时间导致时区偏差。
        Message saved = messageMapper.selectById(entity.getId());
        return toVO(saved == null ? entity : saved, true);
    }

    @Override
    public IPage<MessageVO> listMessages(MessageQuery query) {
        return pageMessages(query, true);
    }

    @Override
    public IPage<MessageVO> adminList(MessageQuery query) {
        return pageMessages(query, false);
    }

    @Override
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(400, "状态只能是 0（隐藏）或 1（显示）");
        }
        Message exist = messageMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "留言不存在");
        }
        Message update = new Message();
        update.setId(id);
        update.setStatus(status);
        messageMapper.updateById(update);
    }

    // ===== 内部工具 =====

    /**
     * Redis ZSET 滑动窗口限流：窗口内条数超过 RATE_LIMIT 则抛 429。
     */
    private void checkRateLimit(String ip) {
        if (StrUtil.isBlank(ip)) {
            return;
        }
        String key = "message:rate:" + ip;
        long now = System.currentTimeMillis();
        try {
            Set<String> members = redis.opsForZSet().rangeByScore(key, now - RATE_WINDOW_MILLIS, now);
            long count = members == null ? 0 : members.size();
            if (count >= RATE_LIMIT) {
                throw new BusinessException(429, "留言太频繁，请 1 分钟后再试");
            }
            // member 用随机串，兼容同毫秒多次提交
            redis.opsForZSet().add(key, UUID.randomUUID().toString(), now);
            redis.expire(key, Duration.ofSeconds(RATE_WINDOW_MILLIS / 1000 + 10));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            // Redis 不可用 → 降级放行，只记录日志
            log.warn("Redis 限流检查失败，放行本次留言：{}", e.getMessage());
        }
    }

    private IPage<MessageVO> pageMessages(MessageQuery query, boolean onlyVisible) {
        Page<Message> page = new Page<>(
                query.getCurrent() == null ? 1 : query.getCurrent(),
                query.getSize() == null ? 20 : query.getSize()
        );

        QueryWrapper<Message> wrapper = new QueryWrapper<>();
        if (onlyVisible) {
            wrapper.eq("status", 1);
        } else if (query.getStatus() != null) {
            wrapper.eq("status", query.getStatus());
        }
        if (StrUtil.isNotBlank(query.getTargetType())) {
            wrapper.eq("target_type", query.getTargetType());
        }
        if (query.getTargetId() != null) {
            wrapper.eq("target_id", query.getTargetId());
        }
        if (!onlyVisible && StrUtil.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like("nickname", kw).or().like("content", kw));
        }

        wrapper.orderByDesc("create_time").orderByDesc("id");

        IPage<Message> result = messageMapper.selectPage(page, wrapper);
        return result.convert(m -> toVO(m, onlyVisible));
    }

    /**
     * @param stripPrivate true 时抹掉 email / ip（前台公开列表）
     */
    private MessageVO toVO(Message m, boolean stripPrivate) {
        MessageVO vo = new MessageVO();
        BeanUtils.copyProperties(m, vo);
        if (stripPrivate) {
            vo.setEmail(null);
            vo.setIp(null);
        }
        return vo;
    }
}
