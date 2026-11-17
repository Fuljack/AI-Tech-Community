package com.fuljack.community.article.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fuljack.community.article.dto.ArticleQuery;
import com.fuljack.community.article.dto.ArticleSaveDTO;
import com.fuljack.community.article.entity.Article;
import com.fuljack.community.article.mapper.ArticleMapper;
import com.fuljack.community.article.service.ArticleService;
import com.fuljack.community.article.vo.ArticleDetailVO;
import com.fuljack.community.article.vo.ArticleListVO;
import com.fuljack.community.common.BusinessException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * 文章 Service 实现。
 * 关键点：
 *  - tags 是 List<String>，列表 / 详情反序列化为 List；保存时序列化为逗号分隔字符串。
 *  - 详情接口触发 Redis 浏览量计数（key=article:view:{id}）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ArticleServiceImpl implements ArticleService {

    private final ArticleMapper articleMapper;
    private final StringRedisTemplate redis;

    @Override
    public IPage<ArticleListVO> listArticles(ArticleQuery query) {
        return pageArticles(query, true);
    }

    @Override
    public IPage<ArticleListVO> adminList(ArticleQuery query) {
        return pageArticles(query, false);
    }

    private IPage<ArticleListVO> pageArticles(ArticleQuery query, boolean onlyPublished) {
        Page<Article> page = new Page<>(
                query.getCurrent() == null ? 1 : query.getCurrent(),
                query.getSize() == null ? 10 : query.getSize()
        );

        QueryWrapper<Article> wrapper = new QueryWrapper<>();
        if (onlyPublished) {
            wrapper.eq("status", 1);
        }
        if (query.getStatus() != null && !onlyPublished) {
            wrapper.eq("status", query.getStatus());
        }
        if (StrUtil.isNotBlank(query.getCategory())) {
            wrapper.eq("category", query.getCategory());
        }
        if (StrUtil.isNotBlank(query.getTag())) {
            wrapper.and(w -> w.eq("tags", query.getTag())
                    .or().like("tags", query.getTag() + ",")
                    .or().like("tags", "," + query.getTag())
                    .or().like("tags", "," + query.getTag() + ","));
        }
        if (StrUtil.isNotBlank(query.getKeyword())) {
            String kw = query.getKeyword().trim();
            wrapper.and(w -> w.like("title", kw)
                    .or().like("summary", kw)
                    .or().like("tags", kw));
        }

        wrapper.orderByDesc("top")
                .orderByDesc("sort")
                .orderByDesc("create_time");

        IPage<Article> result = articleMapper.selectPage(page, wrapper);
        List<ArticleListVO> records = result.getRecords().stream().map(this::toListVO).toList();
        return result.convert(r -> (ArticleListVO) null).setRecords(records);
    }

    @Override
    public ArticleDetailVO getArticle(String idOrSlug) {
        Article article = findByIdOrSlug(idOrSlug, true);
        if (article == null) {
            throw new BusinessException(404, "文章不存在");
        }
        return withView(article);
    }

    @Override
    public ArticleDetailVO adminGet(Long id) {
        Article article = articleMapper.selectById(id);
        if (article == null) {
            throw new BusinessException(404, "文章不存在");
        }
        return toDetailVO(article);
    }

    @Override
    public Long createArticle(ArticleSaveDTO dto) {
        if (StrUtil.isBlank(dto.getSlug())) {
            throw new BusinessException(400, "slug 不能为空");
        }
        Long sameSlug = articleMapper.selectCount(
                new LambdaQueryWrapper<Article>().eq(Article::getSlug, dto.getSlug())
        );
        if (sameSlug != null && sameSlug > 0) {
            throw new BusinessException(400, "slug 已存在");
        }
        Article entity = new Article();
        applyDto(entity, dto);
        entity.setId(null);
        entity.setViewCount(0);
        articleMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public void updateArticle(Long id, ArticleSaveDTO dto) {
        Article exist = articleMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "文章不存在");
        }
        // slug 唯一性（排除自己）
        if (StrUtil.isNotBlank(dto.getSlug()) && !dto.getSlug().equals(exist.getSlug())) {
            Long sameSlug = articleMapper.selectCount(
                    new LambdaQueryWrapper<Article>()
                            .eq(Article::getSlug, dto.getSlug())
                            .ne(Article::getId, id)
            );
            if (sameSlug != null && sameSlug > 0) {
                throw new BusinessException(400, "slug 已存在");
            }
        }
        applyDto(exist, dto);
        exist.setId(id);
        articleMapper.updateById(exist);
    }

    @Override
    public void deleteArticle(Long id) {
        Article exist = articleMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "文章不存在");
        }
        articleMapper.deleteById(id);
        // 同步清浏览量 Redis
        try {
            redis.delete(viewKey(id));
        } catch (Exception ignored) {
        }
    }

    // ===== 内部工具 =====

    private Article findByIdOrSlug(String idOrSlug, boolean onlyPublished) {
        if (StrUtil.isBlank(idOrSlug)) return null;
        Article article;
        try {
            Long id = Long.parseLong(idOrSlug.trim());
            LambdaQueryWrapper<Article> w = new LambdaQueryWrapper<Article>().eq(Article::getId, id);
            if (onlyPublished) w.eq(Article::getStatus, 1);
            article = articleMapper.selectOne(w);
            if (article != null) return article;
        } catch (NumberFormatException ignored) {
        }
        LambdaQueryWrapper<Article> w = new LambdaQueryWrapper<Article>().eq(Article::getSlug, idOrSlug);
        if (onlyPublished) w.eq(Article::getStatus, 1);
        return articleMapper.selectOne(w);
    }

    private ArticleDetailVO withView(Article article) {
        long displayView = article.getViewCount() == null ? 0L : article.getViewCount();
        try {
            Long incr = redis.opsForValue().increment(viewKey(article.getId()));
            if (incr != null) {
                displayView = article.getViewCount() + (incr - 1);
            }
        } catch (Exception e) {
            log.warn("Redis view counter failed, fallback to DB value: {}", e.getMessage());
        }
        ArticleDetailVO vo = toDetailVO(article);
        vo.setViewCount((int) displayView);
        return vo;
    }

    private static String viewKey(Long id) {
        return "article:view:" + id;
    }

    private void applyDto(Article entity, ArticleSaveDTO dto) {
        entity.setTitle(dto.getTitle());
        entity.setSlug(dto.getSlug());
        entity.setSummary(dto.getSummary());
        entity.setContent(dto.getContent());
        entity.setCover(dto.getCover());
        entity.setCategory(dto.getCategory());
        entity.setTags(serializeTags(dto.getTags()));
        entity.setReadingTime(dto.getReadingTime() == null ? 0 : dto.getReadingTime());
        entity.setAiSummary(dto.getAiSummary());
        entity.setTop(dto.getTop() == null ? 0 : dto.getTop());
        entity.setSort(dto.getSort() == null ? 0 : dto.getSort());
        entity.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
    }

    private static String serializeTags(List<String> tags) {
        if (tags == null || tags.isEmpty()) return null;
        return tags.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .collect(Collectors.joining(","));
    }

    private ArticleListVO toListVO(Article a) {
        ArticleListVO vo = new ArticleListVO();
        BeanUtils.copyProperties(a, vo, "tags", "content", "aiSummary");
        vo.setTags(parseTags(a.getTags()));
        return vo;
    }

    private ArticleDetailVO toDetailVO(Article a) {
        ArticleDetailVO vo = new ArticleDetailVO();
        BeanUtils.copyProperties(a, vo, "tags");
        vo.setTags(parseTags(a.getTags()));
        return vo;
    }

    private List<String> parseTags(String csv) {
        if (StrUtil.isBlank(csv)) return Collections.emptyList();
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }
}
