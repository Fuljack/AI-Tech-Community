import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAdminStore } from '@/stores/admin'
import { reportPageView } from '@/api/stats'

const routes: RouteRecordRaw[] = [
  // ===== 前台（统一套 SiteLayout：顶部全局导航 + 页脚，保证任意页面都能回首页） =====
  {
    path: '/',
    component: () => import('@/components/layout/SiteLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/HomeView.vue'),
      },
      {
        path: 'about',
        name: 'about',
        component: () => import('@/views/AboutView.vue'),
      },
      {
        path: 'projects',
        name: 'projects',
        component: () => import('@/views/ProjectsView.vue'),
      },
      {
        path: 'projects/:id',
        name: 'project-detail',
        component: () => import('@/views/ProjectDetailView.vue'),
      },
      {
        path: 'blog',
        name: 'blog',
        component: () => import('@/views/ArticlesView.vue'),
      },
      {
        path: 'blog/:idOrSlug',
        name: 'article-detail',
        component: () => import('@/views/ArticleDetailView.vue'),
      },
      {
        path: 'resume',
        name: 'resume',
        component: () => import('@/views/ResumeView.vue'),
      },
      {
        path: 'search',
        name: 'search',
        component: () => import('@/views/SearchView.vue'),
      },
      {
        // 404 也套前台布局，保证出错时仍能导航回首页
        path: ':pathMatch(.*)*',
        name: 'not-found',
        component: () => import('@/views/NotFoundView.vue'),
      },
    ],
  },
  // ===== 管理端（Task-B008 起启用） =====
  {
    path: '/admin/login',
    name: 'admin-login',
    meta: { admin: true, public: true },
    component: () => import('@/views/admin/AdminLoginView.vue'),
  },
  // 登录后区域：共享 AdminLayout（侧边栏 + 顶部条）
  {
    path: '/admin',
    component: () => import('@/components/layout/AdminLayout.vue'),
    meta: { admin: true, requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/admin/dashboard',
      },
      {
        path: 'dashboard',
        name: 'admin-dashboard',
        component: () => import('@/views/admin/AdminDashboardView.vue'),
      },
      // 文章
      {
        path: 'articles',
        name: 'admin-articles',
        component: () => import('@/views/admin/AdminArticleListView.vue'),
      },
      {
        path: 'articles/new',
        name: 'admin-article-new',
        component: () => import('@/views/admin/AdminArticleEditorView.vue'),
      },
      {
        path: 'articles/:id/edit',
        name: 'admin-article-edit',
        component: () => import('@/views/admin/AdminArticleEditorView.vue'),
      },
      // 项目
      {
        path: 'projects',
        name: 'admin-projects',
        component: () => import('@/views/admin/AdminProjectListView.vue'),
      },
      {
        path: 'projects/new',
        name: 'admin-project-new',
        component: () => import('@/views/admin/AdminProjectEditorView.vue'),
      },
      {
        path: 'projects/:id/edit',
        name: 'admin-project-edit',
        component: () => import('@/views/admin/AdminProjectEditorView.vue'),
      },
      // 留言
      {
        path: 'messages',
        name: 'admin-messages',
        component: () => import('@/views/admin/AdminMessageListView.vue'),
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
  scrollBehavior() {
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
 * 访问统计上报（Task-C011 / M10）：每次路由切换上报一次页面访问。
 * - 管理端路由不计入前台统计
 * - 上报是旁路能力，失败静默忽略，不影响页面渲染
 */
router.afterEach((to) => {
  if (to.path.startsWith('/admin')) return
  reportPageView(to.path)
})

export default router
