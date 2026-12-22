import { createRouter, createWebHashHistory } from 'vue-router'

const LOGIN = '/login'

function guard() {
  router.beforeEach((to) => {
    const token = localStorage.getItem('site_token')
    if (to.path === LOGIN) return true
    if (!token) return { path: LOGIN }
    return true
  })
}

const router = createRouter({
  // 管理端用 hash 模式，避免与前台 history 路由的 nginx 冲突配置
  history: createWebHashHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    { path: LOGIN, name: 'login', component: () => import('@/views/LoginView.vue') },
    {
      path: '/',
      component: () => import('@/layouts/AdminLayout.vue'),
      children: [
        { path: '', redirect: '/dashboard' },
        { path: 'dashboard', name: 'dashboard', component: () => import('@/views/DashboardView.vue'), meta: { title: '仪表盘' } },
        { path: 'articles', name: 'articles', component: () => import('@/views/ArticlesView.vue'), meta: { title: '文章管理' } },
        { path: 'articles/editor', name: 'article-new', component: () => import('@/views/ArticleEditView.vue'), meta: { title: '新建文章' } },
        { path: 'articles/:id/edit', name: 'article-edit', component: () => import('@/views/ArticleEditView.vue'), meta: { title: '编辑文章' } },
        { path: 'projects', name: 'projects', component: () => import('@/views/ProjectsView.vue'), meta: { title: '项目管理' } },
        { path: 'projects/editor', name: 'project-new', component: () => import('@/views/ProjectEditView.vue'), meta: { title: '新建项目' } },
        { path: 'projects/:id/edit', name: 'project-edit', component: () => import('@/views/ProjectEditView.vue'), meta: { title: '编辑项目' } },
        { path: 'skill-icons', name: 'skill-icons', component: () => import('@/views/SkillIconsView.vue'), meta: { title: '技能图标' } },
        { path: 'honors', name: 'honors', component: () => import('@/views/HonorsView.vue'), meta: { title: '荣誉证书' } },
        { path: 'experiences', name: 'experiences', component: () => import('@/views/ExperiencesView.vue'), meta: { title: '经历管理' } },
        { path: 'skills', name: 'skills', component: () => import('@/views/SkillsView.vue'), meta: { title: '技能管理' } },
        { path: 'career', name: 'career', component: () => import('@/views/CareerView.vue'), meta: { title: '规划' } },
        { path: 'config', name: 'config', component: () => import('@/views/ConfigView.vue'), meta: { title: '站点配置' } },
        { path: 'footer-links', name: 'footer-links', component: () => import('@/views/FooterLinksView.vue'), meta: { title: '底部链接' } },
        { path: 'account', name: 'account', component: () => import('@/views/AccountView.vue'), meta: { title: '账号设置' } },
      ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
  ],
})

guard()

router.afterEach((to) => {
  document.title = to.meta.title ? `${String(to.meta.title)} - 内容管理后台` : '内容管理后台'
})

export default router
