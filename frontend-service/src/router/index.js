import { createRouter, createWebHistory } from 'vue-router';
import { getToken } from '@/utils/auth';

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/',
    name: 'MainApp',
    component: () => import('@/views/MainApp.vue'),
    meta: { requiresAuth: true, title: '智能表格助手' },
    redirect: '/file',
    children: [
      {
        path: 'file',
        name: 'FileManagement',
        component: () => import('@/views/MainApp/FileManagement.vue'),
        meta: { title: '文件管理' },
      },
      {
        path: 'ai',
        name: 'AIAssistant',
        component: () => import('@/views/MainApp/AIAssistant.vue'),
        meta: { title: 'AI助手' },
      },
      {
        path: 'history',
        name: 'History',
        component: () => import('@/views/MainApp/History.vue'),
        meta: { title: '历史记录' },
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/MainApp/Profile.vue'),
        meta: { title: '个人中心' },
      },
    ],
  },
  {
    path: '/preview',
    name: 'FullscreenPreview',
    component: () => import('@/views/MainApp/FullscreenPreview.vue'),
    meta: { requiresAuth: true, title: '文件预览' },
  },
];

const router = createRouter({
  history: createWebHistory(),
  routes,
});

// 路由守卫
router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('authToken');
  
  if (to.meta.requiresAuth && !token) {
    // 需要登录但未登录，跳转到登录页
    next('/login');
  } else if (to.path === '/login' && token) {
    // 已登录访问登录页，跳转到首页
    next('/');
  } else {
    next();
  }
});

export default router;

