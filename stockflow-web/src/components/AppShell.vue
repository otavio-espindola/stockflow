<script setup lang="ts">
import {
  ArrowLeftRight,
  Boxes,
  ExternalLink,
  LayoutDashboard,
  LogOut,
  Menu,
  Package,
  PanelLeftClose,
  PanelLeftOpen,
  Search,
  Sparkles,
  Tags,
  Truck,
  Users,
  Warehouse,
} from '@lucide/vue'
import { computed, onBeforeUnmount, onMounted, ref, watch, type Component } from 'vue'
import { RouterLink, RouterView, useRoute, useRouter } from 'vue-router'
import AssistantPanel from './AssistantPanel.vue'
import BrandMark from './BrandMark.vue'
import { useAuthStore } from '../stores/auth'
import { initials, roleLabel } from '../lib/format'

interface NavItem {
  to: string
  label: string
  icon: Component
}

interface NavGroup {
  label: string
  items: NavItem[]
}

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const collapsed = ref(localStorage.getItem('stockflow.sidebar') === 'collapsed')
const mobileOpen = ref(false)
const assistantOpen = ref(false)
const search = ref('')
const searchInput = ref<HTMLInputElement | null>(null)

const groups = computed<NavGroup[]>(() => {
  const list: NavGroup[] = [
    {
      label: 'Operação',
      items: [
        { to: '/painel', label: 'Painel', icon: LayoutDashboard },
        { to: '/produtos', label: 'Produtos', icon: Package },
        { to: '/estoques', label: 'Estoques', icon: Boxes },
        { to: '/movimentacoes', label: 'Movimentações', icon: ArrowLeftRight },
      ],
    },
    {
      label: 'Cadastros',
      items: [
        { to: '/categorias', label: 'Categorias', icon: Tags },
        { to: '/fornecedores', label: 'Fornecedores', icon: Truck },
        { to: '/depositos', label: 'Depósitos', icon: Warehouse },
      ],
    },
  ]
  if (auth.isAdmin) {
    list.push({
      label: 'Administração',
      items: [{ to: '/usuarios', label: 'Usuários', icon: Users }],
    })
  }
  return list
})

const swaggerUrl =
  import.meta.env.VITE_SWAGGER_URL ||
  (import.meta.env.DEV ? 'http://localhost:8080/swagger-ui.html' : '/swagger-ui.html')

function toggleSidebar(): void {
  collapsed.value = !collapsed.value
  localStorage.setItem('stockflow.sidebar', collapsed.value ? 'collapsed' : 'expanded')
}

function isActive(path: string): boolean {
  return route.path === path || route.path.startsWith(`${path}/`)
}

function submitSearch(): void {
  const term = search.value.trim()
  if (!term) return
  mobileOpen.value = false
  router.push({ name: 'products', query: { q: term } })
}

function isTyping(target: EventTarget | null): boolean {
  const element = target as HTMLElement | null
  if (!element) return false
  const tag = element.tagName.toLowerCase()
  return tag === 'input' || tag === 'textarea' || tag === 'select' || element.isContentEditable
}

function onGlobalKey(event: KeyboardEvent): void {
  if (event.key === '/' && !isTyping(event.target)) {
    event.preventDefault()
    if (window.innerWidth < 1024) mobileOpen.value = true
    searchInput.value?.focus()
  }
}

function logout(): void {
  assistantOpen.value = false
  auth.logout()
  router.push({ name: 'login' })
}

watch(
  () => route.fullPath,
  () => {
    mobileOpen.value = false
  },
)

onMounted(() => window.addEventListener('keydown', onGlobalKey))
onBeforeUnmount(() => window.removeEventListener('keydown', onGlobalKey))
</script>

<template>
  <div class="min-h-screen bg-canvas">
    <div
      v-if="mobileOpen"
      class="fixed inset-0 z-30 bg-ink/35 lg:hidden"
      @click="mobileOpen = false"
    />

    <aside
      class="fixed inset-y-0 left-0 z-40 flex flex-col border-r border-line bg-surface transition-[width,transform] duration-200"
      :class="[
        collapsed ? 'w-[64px]' : 'w-[236px]',
        mobileOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0',
      ]"
    >
      <div class="flex h-[52px] items-center gap-2.5 border-b border-line px-3.5">
        <BrandMark :size="26" class="shrink-0 text-accent" />
        <div v-if="!collapsed" class="min-w-0 flex-1 leading-tight">
          <p class="truncate text-[13.5px] font-semibold tracking-tight text-ink">StockFlow</p>
          <p class="truncate text-[10px] uppercase tracking-[0.12em] text-faint">Controle de estoque</p>
        </div>
        <button
          type="button"
          class="ml-auto hidden rounded p-1.5 text-faint transition-colors hover:bg-raised hover:text-ink lg:block"
          :aria-label="collapsed ? 'Expandir menu' : 'Recolher menu'"
          @click="toggleSidebar"
        >
          <PanelLeftOpen v-if="collapsed" :size="15" />
          <PanelLeftClose v-else :size="15" />
        </button>
      </div>

      <nav class="flex-1 overflow-y-auto px-2 pb-4">
        <div v-for="group in groups" :key="group.label" class="mt-4">
          <p
            v-if="!collapsed"
            class="mb-1 px-2.5 text-[10px] font-medium uppercase tracking-[0.12em] text-faint"
          >
            {{ group.label }}
          </p>
          <div class="space-y-0.5">
            <RouterLink
              v-for="item in group.items"
              :key="item.to"
              :to="item.to"
              :title="collapsed ? item.label : undefined"
              class="flex h-8 items-center gap-2.5 rounded-md px-2.5 text-[12.5px] font-medium transition-colors"
              :class="
                isActive(item.to)
                  ? 'bg-accent-soft text-accent'
                  : 'text-ink-soft hover:bg-raised hover:text-ink'
              "
            >
              <component :is="item.icon" :size="15" class="shrink-0" :stroke-width="1.8" />
              <span v-if="!collapsed" class="truncate">{{ item.label }}</span>
            </RouterLink>
          </div>
        </div>
      </nav>

      <div class="border-t border-line p-2.5">
        <div class="flex items-center gap-2.5 rounded-md px-1 py-1">
          <div
            class="flex size-7 shrink-0 items-center justify-center rounded-md bg-ink text-[10.5px] font-semibold text-white"
            :title="auth.user?.name"
          >
            {{ initials(auth.user?.name) }}
          </div>
          <div v-if="!collapsed" class="min-w-0 flex-1 leading-tight">
            <p class="truncate text-[12px] font-medium text-ink">{{ auth.user?.name }}</p>
            <p class="truncate text-[10.5px] text-muted">{{ roleLabel(auth.user?.role ?? '') }}</p>
          </div>
          <button
            type="button"
            class="rounded p-1.5 text-faint transition-colors hover:bg-raised hover:text-danger"
            title="Sair"
            aria-label="Sair"
            @click="logout"
          >
            <LogOut :size="14" />
          </button>
        </div>
      </div>
    </aside>

    <div
      class="flex min-h-screen flex-col transition-[padding] duration-200"
      :class="collapsed ? 'lg:pl-[64px]' : 'lg:pl-[236px]'"
    >
      <header
        class="sticky top-0 z-20 flex h-[52px] items-center gap-3 border-b border-line bg-surface/90 px-4 backdrop-blur sm:px-6"
      >
        <button
          type="button"
          class="rounded p-1.5 text-muted transition-colors hover:bg-raised hover:text-ink lg:hidden"
          aria-label="Abrir menu"
          @click="mobileOpen = true"
        >
          <Menu :size="17" />
        </button>

        <form class="relative w-full max-w-[300px]" @submit.prevent="submitSearch">
          <Search :size="14" class="pointer-events-none absolute left-2.5 top-1/2 -translate-y-1/2 text-faint" />
          <input
            ref="searchInput"
            v-model="search"
            class="control h-8 pl-8 pr-8 text-[12.5px]"
            type="search"
            placeholder="Buscar produto por SKU ou nome"
            aria-label="Buscar produto"
          />
          <kbd
            class="pointer-events-none absolute right-2 top-1/2 hidden -translate-y-1/2 rounded border border-line bg-raised px-1 font-mono text-[10px] text-faint sm:block"
          >
            /
          </kbd>
        </form>

        <div class="ml-auto flex items-center gap-2">
          <button
            type="button"
            class="inline-flex items-center gap-1.5 rounded-md px-2 py-1.5 text-[12px] font-medium text-muted transition-colors hover:bg-raised hover:text-ink"
            aria-label="Abrir assistente"
            @click="assistantOpen = true"
          >
            <Sparkles :size="14" class="text-accent" />
            <span class="hidden sm:inline">Assistente</span>
          </button>
          <a
            :href="swaggerUrl"
            target="_blank"
            rel="noreferrer"
            class="hidden items-center gap-1.5 rounded-md px-2 py-1.5 text-[12px] font-medium text-muted transition-colors hover:bg-raised hover:text-ink sm:inline-flex"
          >
            API
            <ExternalLink :size="12" />
          </a>
          <span class="hidden h-4 w-px bg-line sm:block" />
          <RouterLink
            to="/movimentacoes"
            class="rounded-md px-2 py-1.5 text-[12px] font-medium text-muted transition-colors hover:bg-raised hover:text-ink"
          >
            Histórico
          </RouterLink>
        </div>
      </header>

      <main class="mx-auto w-full max-w-[1480px] flex-1 px-4 py-5 sm:px-6 lg:px-7 lg:py-6">
        <RouterView />
      </main>

      <footer class="border-t border-line/70 px-6 py-3 text-[11px] text-faint">
        StockFlow · interface operacional
      </footer>
    </div>

    <AssistantPanel :open="assistantOpen" @close="assistantOpen = false" />
  </div>
</template>
