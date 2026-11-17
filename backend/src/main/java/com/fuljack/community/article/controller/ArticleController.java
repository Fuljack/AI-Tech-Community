package com.fuljack.community.article.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.article.dto.ArticleQuery;
import com.fuljack.community.article.service.ArticleService;
import com.fuljack.community.article.vo.ArticleDetailVO;
import com.fuljack.community.article.vo.ArticleListVO;
import com.fuljack.community.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文章 Controller（前台公开）。
 * 对齐 API_DOCUMENT.md § 3：GET /api/articles、GET /api/articles/{idOrSlug}
 */
@Tag(name = "Article", description = "博客文章")
@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {

    private final ArticleService articleService;

    @GetMapping
    @Operation(summary = "文章列表")
    public Result<IPage<ArticleListVO>> list(ArticleQuery query) {
        return Result.ok(articleService.listArticles(query));
    }

    @GetMapping("/{idOrSlug}")
    @Operation(summary = "文章详情（id 或 slug）")
    public Result<ArticleDetailVO> detail(@PathVariable String idOrSlug) {
        return Result.ok(articleService.getArticle(idOrSlug));
    }
}
