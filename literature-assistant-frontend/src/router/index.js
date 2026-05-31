import { createRouter, createWebHistory } from 'vue-router'
import LiteratureListView from '@/views/LiteratureListView.vue'
import LiteratureDetailView from '@/views/LiteratureDetailView.vue'
import AnalyzeView from '@/views/AnalyzeView.vue'

const routes = [
  {
    path: '/',
    name: 'home',
    redirect: '/literature'
  },
  {
    path: '/literature',
    name: 'literature-list',
    component: LiteratureListView,
    meta: { title: '文献库' }
  },
  {
    path: '/literature/:id',
    name: 'literature-detail',
    component: LiteratureDetailView,
    meta: { title: '文献详情' }
  },
  {
    path: '/analyze',
    name: 'analyze',
    component: AnalyzeView,
    meta: { title: '智能分析' }
  },
  {
    path: '/upload',
    name: 'upload',
    component: () => import('@/views/UploadView.vue'),
    meta: { title: '上传文献' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  document.title = `${to.meta.title || '文献助手'} - 文献阅读助手`
  next()
})

export default router