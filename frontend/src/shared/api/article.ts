import request from '@/shared/utils/request'
import type {
  ApiResult,
  Article,
  ArticleDetail,
  PageQuery,
  PageResult,
} from '@/types'

export interface ArticleQuery extends PageQuery {
  category?: string
  tag?: string
  keyword?: string
}

export const fetchArticles = (params: ArticleQuery = {}) =>
  request.get<unknown, ApiResult<PageResult<Article>>>('/articles', { params })

export const fetchArticleDetail = (idOrSlug: string | number) =>
  request.get<unknown, ApiResult<ArticleDetail>>(`/articles/${idOrSlug}`)