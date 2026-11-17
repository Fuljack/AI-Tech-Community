import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAdminStore } from '@/admin/stores/admin'
import { reportPageView } from '@/shared/api/stats'
import { applyDocumentTitle } from '@/shared/utils/seo'

// 路由元信息类型增强（SEO：title / description）
declare module 'vue-router' {
  interface RouteMeta {
    /** 页面标题（SEO 动态 title 的页面部分） */
    title?: string
    /** 页面描述（SEO <meta name="description">） */
    description?: string
    /** 管理端标记 */
    admin?: boolean
    /** 需要登录 */
    requiresAuth?: boolean
  }
}

const routes: RouteRecordRaw[] = [
  // ===== 前台（统一套 SiteLayout：顶部全局导航 + 页脚，保证任意页面都能回首页） =====
  {
    path: '/',
    component: () => import('@/app/layouts/SiteLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        meta: {
          title: '首页',
          description:
            '袁正宇的个人开发者主页——Vue3 + Spring Boot 全栈作品集，专注 AI 应用落地，展示项目、博客与在线简历。',
        },
        component: () => import('@/features/home/views/HomeView.vue'),
      },
      // /about 已并入首页 Section 01（Task-D019），仅保留旧链接重定向，避免外链 404
      {
        path: 'about',
        redirect: { path: '/', hash: '#about' },
      },
      {
        path: 'projects',
        name: 'projects',
        meta: {
          title: '项目作品',
          description: '袁正宇的项目作品集——AI 应用、小程序、全栈工程等完整项目展示与技术栈详解。',
        },
        component: () => import('@/features/project/views/ProjectsView.vue'),
      },
      {
        path: 'projects/:id',
        name: 'project-detail',
        meta: {
          title: '项目详情',
          description: '项目背景、技术栈、架构与实现细节。',
        },
        component: () => import('@/features/project/views/ProjectDetailView.vue'),
      },
      {
        path: 'blog',
        name: 'blog',
        meta: {
          title: '博客文章',
          description: '袁正宇的技术博客——AI、全栈开发、工程实践与学习笔记。',
        },
        component: () => import('@/features/article/views/ArticlesView.vue'),
      },
      {
        path: 'blog/:idOrSlug',
        name: 'article-detail',
        meta: {
          title: '文章详情',
          description: '技术博客文章正文。',
        },
        component: () => import('@/features/article/views/ArticleDetailView.vue'),
      },
      // AI 助手已改为全站悬浮入口（components/business/AiFab.vue），不再占独立页面；
      // 保留 /ai → / 跳转，避免旧链接 / 外部引用 404
      { path: 'ai', redirect: '/' },
      {
        path: 'resume',
        name: 'resume',
        meta: {
          title: '在线简历',
          description: '袁正宇的在线简历——技能栈、工作经历、教育背景与亮点项目，支持导出 PDF。',
        },
        component: () => import('@/features/resume/views/ResumeView.vue'),
      },
      {
        path: 'search',
        name: 'search',
        meta: {
          title: '搜索',
          description: '搜索袁正宇主页中的项目与博客文章。',
        },
        component: () => import('@/features/search/views/SearchView.vue'),
      },
      {
        // 404 也套前台布局，保证出错时仍能导航回首页
        path: ':pathMatch(.*)*',
        name: 'not-found',
        meta: {
          title: '页面不存在',
          description: '您访问的页面不存在或已被移除。',
        },
        component: () => import('@/app/views/NotFoundView.vue'),
      },
    ],
  },
  // ===== 管理端（Task-B008 起启用） =====
  {
    path: '/admin/login',
    name: 'admin-login',
    meta: {
      admin: true,
      title: '管理后台登录',
      description: 'AI-Tech-Community 管理后台登录。',
    },
    component: () => import('@/admin/views/AdminLoginView.vue'),
  },
  // 登录后区域：共享 AdminLayout（侧边栏 + 顶部条）
  {
    path: '/admin',
    component: () => import('@/admin/layouts/AdminLayout.vue'),
    meta: { admin: true, requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/admin/dashboard',
      },
      {
        path: 'dashboard',
        name: 'admin-dashboard',
        meta: { title: '管理后台', description: '站点数据概览与访问统计。' },
        component: () => import('@/admin/views/AdminDashboardView.vue'),
      },
      // 文章
      {
        path: 'articles',
        name: 'admin-articles',
        meta: { title: '文章管理', description: '管理博客文章。' },
        component: () => import('@/admin/views/AdminArticleListView.vue'),
      },
      {
        path: 'articles/new',
        name: 'admin-article-new',
        meta: { title: '新建文章', description: '撰写并发布新博客文章。' },
        component: () => import('@/admin/views/AdminArticleEditorView.vue'),
      },
      {
        path: 'articles/:id/edit',
        name: 'admin-article-edit',
        meta: { title: '编辑文章', description: '编辑博客文章。' },
        component: () => import('@/admin/views/AdminArticleEditorView.vue'),
      },
      // 项目
      {
        path: 'projects',
        name: 'admin-projects',
        meta: { title: '项目管理', description: '管理项目作品。' },
        component: () => import('@/admin/views/AdminProjectListView.vue'),
      },
      {
        path: 'projects/new',
        name: 'admin-project-new',
        meta: { title: '新建项目', description: '创建新项目作品。' },
        component: () => import('@/admin/views/AdminProjectEditorView.vue'),
      },
      {
        path: 'projects/:id/edit',
        name: 'admin-project-edit',
        meta: { title: '编辑项目', description: '编辑项目作品。' },
        component: () => import('@/admin/views/AdminProjectEditorView.vue'),
      },
      // 留言
      {
        path: 'messages',
        name: 'admin-messages',
        meta: { title: '留言管理', description: '管理访客留言。' },
        component: () => import('@/admin/views/AdminMessageListView.vue'),
      },
      // 系统设置（Task-D018：LLM API Key 注入）
      {
        path: 'settings',
        name: 'admin-settings',
        meta: { title: '系统设置', description: '配置 AI 助手使用的 LLM 接入参数与 API Key。' },
        component: () => import('@/admin/views/AdminSettingsView.vue'),
      },
      {
        path: 'profile',
        name: 'admin-profile',
        meta: { title: '个人资料', description: '管理个人头像，支持媒体库选图与当场上传。' },
        component: () => import('@/admin/views/AdminProfileView.vue'),
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior(to, _from, savedPosition) {
    // 浏览器前进/后退：恢复原位置
    if (savedPosition) return savedPosition
    // 锚点跳转（首页单页叙事 + /about 重定向到 /#about）：滚动到对应 section
    if (to.hash) return { el: to.hash, behavior: 'smooth', top: 0 }
    return { top: 0 }
  },
})

/**
 * 路由守卫：
 *  - meta.admin + meta.requiresAuth → 必须有 token，否则跳 /admin/login?redirect=...
 *  - 已登录访问 /admin/login → 直接跳 /admin/dashboard
 */
router.beforeEach((to) => {
  const adminStore = useAdminStore()
  const requiresAuth = to.matched.some((r) => r.meta?.requiresAuth)
  const isAdminRoute = to.matched.some((r) => r.meta?.admin)

  if (!isAdminRoute) return true

  if (requiresAuth && !adminStore.isAuthenticated()) {
    return {
      path: '/admin/login',
      query: { redirect: to.fullPath },
    }
  }
  if (to.name === 'admin-login' && adminStore.isAuthenticated()) {
    return { path: '/admin/dashboard' }
  }
  return true
})

/**
 * 路由后置钩子（Day 10 / SEO + Task-C011 / M10 访问统计）：
 *  - SEO：按路由元信息改写 document.title 与 <meta name="description">；
 *    项目 / 文章详情页在数据到达后由组件内 applyDocumentTitle 覆盖为具体标题与摘要
 *  - 访问统计：管理端路由不计入前台统计；上报失败静默忽略
 */
router.afterEach((to) => {
  const title = to.meta.title
  if (title) {
    applyDocumentTitle(title, to.meta.description)
  }

  if (to.path.startsWith('/admin')) return
  reportPageView(to.path)
})

export default router
