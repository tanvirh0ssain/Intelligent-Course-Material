import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import AppShell from '../layouts/AppShell.vue'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { publicOnly: true }
  },
  {
    path: '/',
    component: AppShell,
    meta: { requiresAuth: true },
    children: [
      { path: '', redirect: '/search' },
      {
        path: 'search',
        name: 'search',
        component: () => import('../views/SearchView.vue'),
        meta: { title: 'Knowledge Search' }
      },
      {
        path: 'faqs',
        name: 'faqs',
        component: () => import('../views/FaqBrowserView.vue'),
        meta: { title: 'Course FAQs' }
      },
      {
        path: 'history',
        name: 'history',
        component: () => import('../views/HistoryView.vue'),
        meta: { title: 'My Query History' }
      },
      {
        path: 'my-documents',
        name: 'my-documents',
        component: () => import('../views/DocumentsView.vue'),
        meta: { title: 'My Documents', roles: ['STUDENT', 'INSTRUCTOR', 'ADMIN'], ownDocuments: true }
      },
      { path: 'instructor/documents', redirect: '/my-documents' },
      {
        path: 'instructor/faqs',
        name: 'manage-faqs',
        component: () => import('../views/FaqManageView.vue'),
        meta: { title: 'Manage FAQs', roles: ['INSTRUCTOR', 'ADMIN'] }
      },
      {
        path: 'admin/categories',
        name: 'categories',
        component: () => import('../views/CategoriesView.vue'),
        meta: { title: 'Course Categories', roles: ['ADMIN'] }
      },
      {
        path: 'admin/documents',
        name: 'repository',
        component: () => import('../views/DocumentsView.vue'),
        meta: { title: 'Site-wide Repository', roles: ['ADMIN'], adminRepository: true }
      },
      {
        path: 'admin/users',
        name: 'users',
        component: () => import('../views/UsersView.vue'),
        meta: { title: 'Users and Roles', roles: ['ADMIN'] }
      },
      {
        path: 'admin/analytics',
        name: 'analytics',
        component: () => import('../views/AnalyticsView.vue'),
        meta: { title: 'Query Analytics', roles: ['ADMIN'] }
      },
      {
        path: 'forbidden',
        name: 'forbidden',
        component: () => import('../views/ForbiddenView.vue'),
        meta: { title: 'Access Denied' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('../views/NotFoundView.vue')
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (!auth.initialized && auth.token) {
    await auth.restore()
  }
  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const allowedRoles = to.meta.roles
  if (allowedRoles && !allowedRoles.includes(auth.role)) {
    return { path: '/forbidden' }
  }
  if (to.meta.publicOnly && auth.isAuthenticated) {
    return { path: '/search' }
  }
  return true
})

export default router
