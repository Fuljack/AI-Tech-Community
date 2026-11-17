package com.fuljack.community.article.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.fuljack.community.article.dto.ArticleQuery;
import com.fuljack.community.article.dto.ArticleSaveDTO;
import com.fuljack.community.article.vo.ArticleDetailVO;
import com.fuljack.community.article.vo.ArticleListVO;

/**
 * 文章 Service 接口（前台公开 + 管理端 CRUD）。
 */
public interface ArticleService {

    /** 文章分页列表（前台，仅已发布） */
    IPage<ArticleListVO> listArticles(ArticleQuery query);

    /** 文章详情（前台）；内部会 +1 浏览量 */
    ArticleDetailVO getArticle(String idOrSlug);

    /** 创建文章（管理端） */
    Long createArticle(ArticleSaveDTO dto);

    /** 更新文章（管理端） */
    void updateArticle(Long id, ArticleSaveDTO dto);

    /** 删除文章（管理端） */
    void deleteArticle(Long id);

    /** 管理端列表（包含草稿 / 隐藏） */
    IPage<ArticleListVO> adminList(ArticleQuery query);

    /** 管理端获取详情（含 status=0 等） */
    ArticleDetailVO adminGet(Long id);
}
