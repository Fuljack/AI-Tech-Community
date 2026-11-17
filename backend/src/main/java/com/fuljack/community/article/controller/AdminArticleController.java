package com.fuljack.community.article.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.article.dto.ArticleQuery;
import com.fuljack.community.article.dto.ArticleSaveDTO;
import com.fuljack.community.article.service.ArticleService;
import com.fuljack.community.article.vo.ArticleDetailVO;
import com.fuljack.community.article.vo.ArticleListVO;
import com.fuljack.community.common.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文章 Admin Controller（对齐 API_DOCUMENT.md § 3.3 / 3.4 + 管理端列表 / 详情）。
 * 受 AuthInterceptor 保护（/api/admin/**）。
 */
@Tag(name = "Admin · Article", description = "管理端 · 文章 CRUD")
@RestController
@RequestMapping("/api/admin/articles")
@RequiredArgsConstructor
public class AdminArticleController {

    private final ArticleService articleService;

    @GetMapping
    @Operation(summary = "文章列表（管理端，含草稿 / 隐藏）")
    public Result<IPage<ArticleListVO>> list(ArticleQuery query) {
        return Result.ok(articleService.adminList(query));
    }

    @GetMapping("/{id}")
    @Operation(summary = "文章详情（管理端）")
    public Result<ArticleDetailVO> get(@PathVariable Long id) {
        return Result.ok(articleService.adminGet(id));
    }

    @PostMapping
    @Operation(summary = "新建文章")
    public Result<Map<String, Object>> create(@Valid @RequestBody ArticleSaveDTO dto) {
        Long id = articleService.createArticle(dto);
        Map<String, Object> data = new HashMap<>();
        data.put("id", id);
        return Result.ok("已创建", data);
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新文章")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ArticleSaveDTO dto) {
        articleService.updateArticle(id, dto);
        return Result.ok("已更新", null);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除文章")
    public Result<Void> delete(@PathVariable Long id) {
        articleService.deleteArticle(id);
        return Result.ok("已删除", null);
    }
}
