package com.example.techcommunity.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.techcommunity.entity.Article;
import org.apache.ibatis.annotations.Mapper;

/**
 * 文章 Mapper（继承 MyBatis Plus BaseMapper 获得 CRUD）。
 */
@Mapper
public interface ArticleMapper extends BaseMapper<Article> {
}
