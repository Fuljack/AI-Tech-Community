package com.fuljack.community.article.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuljack.community.article.entity.Article;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文章 Mapper（继承 MyBatis Plus BaseMapper 获得 CRUD）。
 */
@Mapper
public interface ArticleMapper extends BaseMapper<Article> {
}
