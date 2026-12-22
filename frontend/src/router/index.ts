import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    {
      path: '/',
      component: () => import('@/layouts/DefaultLayout.vue'),
      children: [
        { path: '', name: 'home', component: () => import('@/views/HomeView.vue'), meta: { title: '首页' } },
        { path: 'project', name: 'projects', component: () => import('@/views/ProjectsView.vue'), meta: { title: '项目' } },
        { path: 'project/:id', name: 'project-detail', component: () => import('@/views/ProjectDetailView.vue'), meta: { title: '项目详情' } },
        { path: 'blog', name: 'blog', component: () => import('@/views/BlogView.vue'), meta: { title: '博客' } },
        { path: 'blog/:id', name: 'blog-detail', component: () => import('@/views/BlogDetailView.vue'), meta: { title: '文章详情' } },
        { path: 'honor', name: 'honors', component: () => import('@/views/HonorsView.vue'), meta: { title: '荣誉' } },
        { path: 'career', name: 'career', component: () => import('@/views/CareerView.vue'), meta: { title: '规划' } },
        { path: ':pathMatch(.*)*', redirect: '/' },
      ],
    },
  ],
})

router.afterEach((to) => {
  const base = '个人网站'
  document.title = to.meta.title ? `${String(to.meta.title)} - ${base}` : base
})

export default router
