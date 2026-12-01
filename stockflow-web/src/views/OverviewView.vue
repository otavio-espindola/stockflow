<script setup lang="ts">
import {
  ArrowDownToLine,
  ArrowLeftRight,
  ArrowUpFromLine,
  ChevronRight,
  CircleCheck,
  Plus,
  SlidersHorizontal,
  TriangleAlert,
} from '@lucide/vue'
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import Badge from '../components/Badge.vue'
import LinkButton from '../components/LinkButton.vue'
import PageHeader from '../components/PageHeader.vue'
import Button from '../components/Button.vue'
import { api, apiErrorMessage } from '../lib/api'
import {
  count,
  dateShort,
  money,
  movementLabel,
  qty,
  signed,
  startOfTodayParam,
  timeShort,
} from '../lib/format'
import { useAuthStore } from '../stores/auth'
import type { Movement, MovementType, PageResponse, Product, Stock } from '../types/api'

type Tone = 'neutral' | 'success' | 'warn' | 'danger' | 'info'

interface WarehouseValue {
  code: string
  name: string
  value: number
}

const auth = useAuthStore()
const loading = ref(true)
const error = ref('')
const lowStockProducts = ref<Product[]>([])
const recentMovements = ref<Movement[]>([])
const warehouseValues = ref<WarehouseValue[]>([])
const stats = reactive({
  products: 0,
  active: 0,
  lowStock: 0,
  stockValue: 0,
  today: 0,
})

const todayLabel = computed(() =>
  new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: 'long' }).format(new Date()),
)

const totalWarehouseValue = computed(() =>
  warehouseValues.value.reduce((sum, item) => sum + item.value, 0),
)

const maxWarehouseValue = computed(() =>
  Math.max(1, ...warehouseValues.value.map((item) => item.value)),
)

function barTone(type: MovementType): Tone {
  switch (type) {
    case 'ENTRY':
      return 'success'
    case 'EXIT':
      return 'danger'
    case 'ADJUSTMENT':
      return 'warn'
    default:
      return 'info'
  }
}

function lowStockWidth(product: Product): string {
  const min = Number(product.minStock)
  if (min <= 0) return '0%'
  const ratio = Math.min(1, Number(product.totalStock) / min)
  return `${Math.max(4, Math.round(ratio * 100))}%`
}

async function load(): Promise<void> {
  loading.value = true
  error.value = ''
  try {
    const [all, active, low, today, stocks, lowList, recent] = await Promise.all([
      api.get<PageResponse<Product>>('/products', { params: { size: 1 } }),
      api.get<PageResponse<Product>>('/products', { params: { active: true, size: 1 } }),
      api.get<PageResponse<Product>>('/products', { params: { lowStock: true, size: 1 } }),
      api.get<PageResponse<Movement>>('/movements', {
        params: { from: startOfTodayParam(), size: 1 },
      }),
      api.get<PageResponse<Stock>>('/stocks', { params: { size: 2000 } }),
      api.get<PageResponse<Product>>('/products', {
        params: { lowStock: true, size: 6, sort: 'name,asc' },
      }),
      api.get<PageResponse<Movement>>('/movements', {
        params: { size: 7, sort: 'createdAt,desc' },
      }),
    ])

    stats.products = all.data.totalElements
    stats.active = active.data.totalElements
    stats.lowStock = low.data.totalElements
    stats.today = today.data.totalElements
    stats.stockValue = stocks.data.content.reduce((sum, item) => sum + Number(item.totalValue), 0)

    lowStockProducts.value = lowList.data.content
    recentMovements.value = recent.data.content

    const grouped = new Map<string, WarehouseValue>()
    for (const stock of stocks.data.content) {
      const current = grouped.get(stock.warehouseCode) ?? {
        code: stock.warehouseCode,
        name: stock.warehouseName,
        value: 0,
      }
      current.value += Number(stock.totalValue)
      grouped.set(stock.warehouseCode, current)
    }
    warehouseValues.value = [...grouped.values()]
      .sort((a, b) => b.value - a.value)
      .slice(0, 6)
  } catch (err) {
    error.value = apiErrorMessage(err)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <PageHeader
    eyebrow="Operação"
    title="Painel"
    description="Saldo consolidado, reposição pendente e as últimas movimentações registradas."
  >
    <template #actions>
      <LinkButton v-if="auth.canWrite" to="/produtos" variant="secondary">
        <Plus :size="14" />
        Novo produto
      </LinkButton>
      <LinkButton v-if="auth.canWrite" to="/movimentacoes" variant="primary">
        <ArrowLeftRight :size="14" />
        Registrar movimentação
      </LinkButton>
    </template>
  </PageHeader>

  <div v-if="error" class="rounded-lg border border-danger/20 bg-surface p-5">
    <p class="text-[13px] font-medium text-ink">Não foi possível carregar o painel</p>
    <p class="mt-1 text-[12px] text-muted">{{ error }}</p>
    <Button class="mt-3" size="sm" @click="load">Tentar novamente</Button>
  </div>

  <div v-else-if="loading" class="space-y-4">
    <div class="grid gap-px overflow-hidden rounded-lg border border-line bg-line sm:grid-cols-2 lg:grid-cols-4">
      <div v-for="index in 4" :key="index" class="bg-surface p-4">
        <div class="h-2.5 w-24 animate-pulse rounded bg-line" />
        <div class="mt-3 h-6 w-20 animate-pulse rounded bg-line" />
        <div class="mt-2 h-2 w-28 animate-pulse rounded bg-line/70" />
      </div>
    </div>
    <div class="grid gap-4 xl:grid-cols-3">
      <div class="h-[360px] animate-pulse rounded-lg border border-line bg-surface xl:col-span-2" />
      <div class="h-[360px] animate-pulse rounded-lg border border-line bg-surface" />
    </div>
  </div>

  <template v-else>
    <div class="grid gap-px overflow-hidden rounded-lg border border-line bg-line sm:grid-cols-2 lg:grid-cols-4">
      <div class="bg-surface p-4">
        <p class="text-[10.5px] font-medium uppercase tracking-[0.09em] text-muted">Produtos ativos</p>
        <p class="num mt-1 text-[25px] font-semibold leading-none tracking-tight">
          {{ count(stats.active) }}
        </p>
        <p class="mt-2 text-[11px] text-faint">
          {{ count(stats.products) }}
          {{ stats.products === 1 ? 'cadastrado no total' : 'cadastrados no total' }}
        </p>
      </div>
      <div class="bg-surface p-4">
        <p class="text-[10.5px] font-medium uppercase tracking-[0.09em] text-muted">Abaixo do mínimo</p>
        <p
          class="num mt-1 text-[25px] font-semibold leading-none tracking-tight"
          :class="stats.lowStock > 0 ? 'text-warn' : 'text-ink'"
        >
          {{ count(stats.lowStock) }}
        </p>
        <p class="mt-2 text-[11px] text-faint">
          {{
            stats.lowStock === 0
              ? 'nenhum item pendente'
              : stats.lowStock === 1
                ? 'produto precisa de reposição'
                : 'produtos precisam de reposição'
          }}
        </p>
      </div>
      <div class="bg-surface p-4">
        <p class="text-[10.5px] font-medium uppercase tracking-[0.09em] text-muted">Valor em estoque</p>
        <p class="num mt-1 text-[25px] font-semibold leading-none tracking-tight">
          {{ money(stats.stockValue) }}
        </p>
        <p class="mt-2 text-[11px] text-faint">custo médio × saldo atual</p>
      </div>
      <div class="bg-surface p-4">
        <p class="text-[10.5px] font-medium uppercase tracking-[0.09em] text-muted">Movimentações hoje</p>
        <p class="num mt-1 text-[25px] font-semibold leading-none tracking-tight">
          {{ count(stats.today) }}
        </p>
        <p class="mt-2 text-[11px] text-faint">{{ todayLabel }}</p>
      </div>
    </div>

    <div class="mt-4 grid gap-4 xl:grid-cols-3">
      <div class="space-y-4 xl:col-span-2">
        <section class="overflow-hidden rounded-lg border border-line bg-surface">
          <header class="flex items-center justify-between gap-3 border-b border-line px-4 py-3">
            <div class="flex items-center gap-2">
              <TriangleAlert :size="14" class="text-warn" />
              <h2 class="section-title">Reposição pendente</h2>
              <Badge v-if="stats.lowStock > 0" tone="warn">{{ stats.lowStock }}</Badge>
            </div>
            <RouterLink to="/produtos?lowStock=1" class="text-[11.5px] text-muted transition-colors hover:text-ink">
              Ver produtos
            </RouterLink>
          </header>

          <div v-if="lowStockProducts.length === 0" class="flex items-center gap-2.5 px-4 py-6 text-[12px] text-muted">
            <CircleCheck :size="15" class="text-accent" />
            Nenhum produto abaixo do estoque mínimo.
          </div>

          <div v-else>
            <div
              v-for="product in lowStockProducts"
              :key="product.id"
              class="flex items-center gap-4 border-b border-line/70 px-4 py-2.5 last:border-b-0"
            >
              <div class="min-w-0 flex-1">
                <p class="truncate text-[12.5px] font-medium text-ink">{{ product.name }}</p>
                <p class="mono truncate text-faint">{{ product.sku }}</p>
              </div>
              <div class="w-40 shrink-0">
                <div class="flex items-baseline justify-between gap-2 text-[11px]">
                  <span class="num font-medium text-warn">{{ qty(product.totalStock) }}</span>
                  <span class="num text-faint">mín. {{ qty(product.minStock) }}</span>
                </div>
                <div class="mt-1 h-1 overflow-hidden rounded-full bg-raised">
                  <div class="h-full rounded-full bg-warn" :style="{ width: lowStockWidth(product) }" />
                </div>
              </div>
            </div>
          </div>
        </section>

        <section class="overflow-hidden rounded-lg border border-line bg-surface">
          <header class="flex items-center justify-between gap-3 border-b border-line px-4 py-3">
            <h2 class="section-title">Últimas movimentações</h2>
            <RouterLink to="/movimentacoes" class="text-[11.5px] text-muted transition-colors hover:text-ink">
              Histórico completo
            </RouterLink>
          </header>

          <div v-if="recentMovements.length === 0" class="px-4 py-6 text-[12px] text-muted">
            Nenhuma movimentação registrada.
          </div>

          <div v-else>
            <div
              v-for="movement in recentMovements"
              :key="movement.id"
              class="flex items-center gap-3 border-b border-line/70 px-4 py-2.5 last:border-b-0"
            >
              <div class="w-10 shrink-0 text-right">
                <p class="mono text-[11px] leading-tight text-muted">{{ dateShort(movement.createdAt) }}</p>
                <p class="mono text-[10px] leading-tight text-faint">{{ timeShort(movement.createdAt) }}</p>
              </div>
              <Badge :tone="barTone(movement.type)">{{ movementLabel(movement.type) }}</Badge>
              <div class="min-w-0 flex-1">
                <p class="truncate text-[12.5px] text-ink">{{ movement.productName }}</p>
                <p class="truncate text-[10.5px] text-faint">
                  {{ movement.warehouseCode }} · {{ movement.createdBy }}
                </p>
              </div>
              <span
                class="num shrink-0 text-[12px] font-medium"
                :class="Number(movement.delta) >= 0 ? 'text-accent' : 'text-danger'"
              >
                {{ signed(movement.delta) }}
              </span>
            </div>
          </div>
        </section>
      </div>

      <div class="space-y-4">
        <section class="overflow-hidden rounded-lg border border-line bg-surface">
          <header class="flex items-center justify-between gap-3 border-b border-line px-4 py-3">
            <h2 class="section-title">Valor por depósito</h2>
            <span class="num text-[11px] text-muted">{{ money(totalWarehouseValue) }}</span>
          </header>

          <div v-if="warehouseValues.length === 0" class="px-4 py-6 text-[12px] text-muted">
            Nenhum saldo registrado ainda.
          </div>

          <div v-else class="px-4 py-1">
            <div
              v-for="warehouse in warehouseValues"
              :key="warehouse.code"
              class="border-b border-line/60 py-2.5 last:border-b-0"
            >
              <div class="flex items-baseline justify-between gap-2 text-[12px]">
                <span class="min-w-0 truncate">
                  <span class="mono text-[10.5px] text-faint">{{ warehouse.code }}</span>
                  <span class="ml-1 text-ink-soft">{{ warehouse.name }}</span>
                </span>
                <span class="num shrink-0 font-medium text-ink">{{ money(warehouse.value) }}</span>
              </div>
              <div class="mt-1.5 h-1 overflow-hidden rounded-full bg-raised">
                <div
                  class="h-full rounded-full bg-accent/80"
                  :style="{ width: `${Math.max(3, (warehouse.value / maxWarehouseValue) * 100)}%` }"
                />
              </div>
            </div>
          </div>
        </section>

        <section class="overflow-hidden rounded-lg border border-line bg-surface">
          <header class="border-b border-line px-4 py-3">
            <h2 class="section-title">{{ auth.canWrite ? 'Operações rápidas' : 'Consultas' }}</h2>
          </header>

          <div class="p-1.5">
            <template v-if="auth.canWrite">
              <RouterLink
                :to="{ name: 'movements', query: { action: 'entry' } }"
                class="flex items-center gap-2.5 rounded-md px-2.5 py-2 text-[12.5px] text-ink-soft transition-colors hover:bg-raised hover:text-ink"
              >
                <ArrowDownToLine :size="15" class="text-accent" />
                Dar entrada
                <ChevronRight :size="13" class="ml-auto text-faint" />
              </RouterLink>
              <RouterLink
                :to="{ name: 'movements', query: { action: 'exit' } }"
                class="flex items-center gap-2.5 rounded-md px-2.5 py-2 text-[12.5px] text-ink-soft transition-colors hover:bg-raised hover:text-ink"
              >
                <ArrowUpFromLine :size="15" class="text-danger" />
                Dar saída
                <ChevronRight :size="13" class="ml-auto text-faint" />
              </RouterLink>
              <RouterLink
                :to="{ name: 'movements', query: { action: 'transfer' } }"
                class="flex items-center gap-2.5 rounded-md px-2.5 py-2 text-[12.5px] text-ink-soft transition-colors hover:bg-raised hover:text-ink"
              >
                <ArrowLeftRight :size="15" class="text-info" />
                Transferir
                <ChevronRight :size="13" class="ml-auto text-faint" />
              </RouterLink>
              <RouterLink
                :to="{ name: 'movements', query: { action: 'adjustment' } }"
                class="flex items-center gap-2.5 rounded-md px-2.5 py-2 text-[12.5px] text-ink-soft transition-colors hover:bg-raised hover:text-ink"
              >
                <SlidersHorizontal :size="15" class="text-warn" />
                Ajustar saldo
                <ChevronRight :size="13" class="ml-auto text-faint" />
              </RouterLink>
            </template>
            <template v-else>
              <RouterLink
                to="/estoques"
                class="flex items-center gap-2.5 rounded-md px-2.5 py-2 text-[12.5px] text-ink-soft transition-colors hover:bg-raised hover:text-ink"
              >
                <ArrowLeftRight :size="15" class="text-accent" />
                Consultar estoques
                <ChevronRight :size="13" class="ml-auto text-faint" />
              </RouterLink>
              <RouterLink
                to="/movimentacoes"
                class="flex items-center gap-2.5 rounded-md px-2.5 py-2 text-[12.5px] text-ink-soft transition-colors hover:bg-raised hover:text-ink"
              >
                <ArrowDownToLine :size="15" class="text-info" />
                Ver histórico
                <ChevronRight :size="13" class="ml-auto text-faint" />
              </RouterLink>
              <RouterLink
                to="/produtos"
                class="flex items-center gap-2.5 rounded-md px-2.5 py-2 text-[12.5px] text-ink-soft transition-colors hover:bg-raised hover:text-ink"
              >
                <Plus :size="15" class="text-muted" />
                Ver produtos
                <ChevronRight :size="13" class="ml-auto text-faint" />
              </RouterLink>
            </template>
          </div>
        </section>
      </div>
    </div>
  </template>
</template>
