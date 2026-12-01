import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

declare module 'vue-router' {
  interface RouteMeta {
    title?: string
    public?: boolean
    adminOnly?: boolean
  }
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('../views/LoginView.vue'),
      meta: { title: 'Entrar', public: true },
    },
    {
      path: '/',
      component: () => import('../components/AppShell.vue'),
      children: [
        { path: '', redirect: '/painel' },
        {
          path: 'painel',
          name: 'overview',
          component: () => import('../views/OverviewView.vue'),
          meta: { title: 'Painel' },
        },
        {
          path: 'produtos',
          name: 'products',
          component: () => import('../views/ProductsView.vue'),
          meta: { title: 'Produtos' },
        },
        {
          path: 'estoques',
          name: 'stocks',
          component: () => import('../views/StocksView.vue'),
          meta: { title: 'Estoques' },
        },
        {
          path: 'movimentacoes',
          name: 'movements',
          component: () => import('../views/MovementsView.vue'),
          meta: { title: 'Movimentações' },
        },
        {
          path: 'categorias',
          name: 'categories',
          component: () => import('../views/CategoriesView.vue'),
          meta: { title: 'Categorias' },
        },
        {
          path: 'fornecedores',
          name: 'suppliers',
          component: () => import('../views/SuppliersView.vue'),
          meta: { title: 'Fornecedores' },
        },
        {
          path: 'depositos',
          name: 'warehouses',
          component: () => import('../views/WarehousesView.vue'),
          meta: { title: 'Depósitos' },
        },
        {
          path: 'usuarios',
          name: 'users',
          component: () => import('../views/UsersView.vue'),
          meta: { title: 'Usuários', adminOnly: true },
        },
        {
          path: ':pathMatch(.*)*',
          name: 'not-found',
          component: () => import('../views/NotFoundView.vue'),
          meta: { title: 'Página não encontrada' },
        },
      ],
    },
  ],
  scrollBehavior: () => ({ top: 0 }),
})

router.beforeEach((to) => {
  const auth = useAuthStore()

  if (to.meta.public) {
    if (to.name === 'login' && auth.isAuthenticated) {
      return { name: 'overview' }
    }
    return true
  }

  if (!auth.isAuthenticated) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  if (to.meta.adminOnly && !auth.isAdmin) {
    return { name: 'overview' }
  }

  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · StockFlow` : 'StockFlow'
})

export default router
