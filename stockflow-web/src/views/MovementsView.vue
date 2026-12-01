<script setup lang="ts">
import {
  ArrowDownToLine,
  ArrowLeftRight,
  ArrowUpFromLine,
  Download,
  Eye,
  Search,
  SlidersHorizontal,
  X,
} from '@lucide/vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import Badge from '../components/Badge.vue'
import Button from '../components/Button.vue'
import Drawer from '../components/Drawer.vue'
import EmptyState from '../components/EmptyState.vue'
import PageHeader from '../components/PageHeader.vue'
import Pagination from '../components/Pagination.vue'
import TableSkeleton from '../components/TableSkeleton.vue'
import { api, apiErrorMessage, fieldErrors } from '../lib/api'
import {
  dateShort,
  dateTime,
  money,
  movementLabel,
  qty,
  signed,
  timeShort,
} from '../lib/format'
import { toast } from '../lib/toast'
import { useAuthStore } from '../stores/auth'
import { useCatalogStore } from '../stores/catalog'
import { useMovementsStore } from '../stores/movements'
import {
  MOVEMENT_TYPES,
  type Movement,
  type MovementType,
  type PageResponse,
  type Product,
  type Stock,
} from '../types/api'

type ActionKind = 'entry' | 'exit' | 'transfer' | 'adjustment'
type Tone = 'neutral' | 'success' | 'warn' | 'danger' | 'info'

const store = useMovementsStore()
const catalog = useCatalogStore()
const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const drawerOpen = ref(false)
const action = ref<ActionKind>('entry')
const saving = ref(false)
const exporting = ref(false)
const errors = ref<Record<string, string>>({})
const formError = ref('')

const products = ref<Product[]>([])
const balance = ref<Stock | null>(null)
const balanceLoading = ref(false)
let balanceSequence = 0

const detail = ref<Movement | null>(null)

const form = reactive({
  productId: '',
  warehouseId: '',
  destinationWarehouseId: '',
  quantity: '',
  unitCost: '',
  supplierId: '',
  note: '',
  reason: '',
  newQuantity: '',
})

const actionMeta: Record<ActionKind, { label: string; title: string; subtitle: string; success: string }> = {
  entry: {
    label: 'Entrada',
    title: 'Registrar entrada',
    subtitle: 'Compra ou devolução. Recalcula o custo médio ponderado do depósito.',
    success: 'Entrada registrada.',
  },
  exit: {
    label: 'Saída',
    title: 'Registrar saída',
    subtitle: 'Venda, consumo ou perda. O saldo não pode ficar negativo.',
    success: 'Saída registrada.',
  },
  transfer: {
    label: 'Transferir',
    title: 'Transferir entre depósitos',
    subtitle: 'Gera dois lançamentos vinculados pelo mesmo identificador de transferência.',
    success: 'Transferência registrada nos dois depósitos.',
  },
  adjustment: {
    label: 'Ajustar',
    title: 'Ajustar inventário',
    subtitle: 'Define o saldo final do depósito. A diferença fica registrada como delta.',
    success: 'Ajuste registrado.',
  },
}

const activeProducts = computed(() => products.value.filter((product) => product.active))
const activeWarehouses = computed(() => catalog.warehouses.filter((warehouse) => warehouse.active))
const activeSuppliers = computed(() => catalog.suppliers.filter((supplier) => supplier.active))
const selectedProduct = computed(
  () => activeProducts.value.find((product) => String(product.id) === form.productId) ?? null,
)
const destinationOptions = computed(() =>
  activeWarehouses.value.filter((warehouse) => String(warehouse.id) !== form.warehouseId),
)

function typeTone(type: MovementType): Tone {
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

function previousBalance(movement: Movement): number {
  return Number(movement.balanceAfter) - Number(movement.delta)
}

async function loadProducts(): Promise<void> {
  const { data } = await api.get<PageResponse<Product>>('/products', {
    params: { size: 500, sort: 'name,asc' },
  })
  products.value = data.content
}

function isAction(value: unknown): value is ActionKind {
  return value === 'entry' || value === 'exit' || value === 'transfer' || value === 'adjustment'
}

function openAction(kind: ActionKind): void {
  action.value = kind
  errors.value = {}
  formError.value = ''
  balance.value = null
  Object.assign(form, {
    productId: '',
    warehouseId: String(activeWarehouses.value[0]?.id ?? ''),
    destinationWarehouseId: '',
    quantity: '',
    unitCost: '',
    supplierId: '',
    note: '',
    reason: '',
    newQuantity: '',
  })
  drawerOpen.value = true
}

function closeDrawer(): void {
  drawerOpen.value = false
  if (route.query.action) {
    void router.replace({ query: { ...route.query, action: undefined } })
  }
}

function openFromQuery(): void {
  if (isAction(route.query.action)) openAction(route.query.action)
}

async function submit(): Promise<void> {
  errors.value = {}
  formError.value = ''

  const productId = Number(form.productId)
  const warehouseId = Number(form.warehouseId)

  if (!productId || !warehouseId) {
    formError.value = 'Selecione o produto e o depósito.'
    return
  }
  if (action.value === 'transfer' && !form.destinationWarehouseId) {
    formError.value = 'Selecione o depósito de destino.'
    return
  }
  if (action.value === 'transfer' && form.destinationWarehouseId === form.warehouseId) {
    formError.value = 'Origem e destino devem ser depósitos diferentes.'
    return
  }
  if (action.value === 'adjustment' && form.newQuantity === '') {
    formError.value = 'Informe o novo saldo.'
    return
  }

  saving.value = true
  try {
    if (action.value === 'entry') {
      await store.createEntry({
        productId,
        warehouseId,
        quantity: Number(form.quantity || 0),
        unitCost: form.unitCost === '' ? null : Number(form.unitCost),
        supplierId: form.supplierId ? Number(form.supplierId) : null,
        note: form.note.trim() || null,
      })
    } else if (action.value === 'exit') {
      await store.createExit({
        productId,
        warehouseId,
        quantity: Number(form.quantity || 0),
        reason: form.reason.trim(),
      })
    } else if (action.value === 'transfer') {
      await store.createTransfer({
        productId,
        sourceWarehouseId: warehouseId,
        destinationWarehouseId: Number(form.destinationWarehouseId),
        quantity: Number(form.quantity || 0),
        note: form.note.trim() || null,
      })
    } else {
      await store.createAdjustment({
        productId,
        warehouseId,
        newQuantity: Number(form.newQuantity),
        reason: form.reason.trim(),
      })
    }

    toast.success(actionMeta[action.value].success)
    closeDrawer()
    await store.load()
  } catch (error) {
    errors.value = fieldErrors(error)
    formError.value = Object.keys(errors.value).length
      ? 'Revise os campos destacados.'
      : apiErrorMessage(error)
  } finally {
    saving.value = false
  }
}

async function exportCsv(): Promise<void> {
  exporting.value = true
  try {
    await store.exportCsv()
  } catch (error) {
    toast.error(apiErrorMessage(error))
  } finally {
    exporting.value = false
  }
}

watch(
  () => [form.productId, form.warehouseId],
  async () => {
    const productId = Number(form.productId)
    const warehouseId = Number(form.warehouseId)
    if (!productId || !warehouseId) {
      balance.value = null
      return
    }
    const sequence = ++balanceSequence
    balanceLoading.value = true
    try {
      const { data } = await api.get<Stock>(`/stocks/${productId}/${warehouseId}`)
      if (sequence === balanceSequence) balance.value = data
    } catch {
      if (sequence === balanceSequence) balance.value = null
    } finally {
      if (sequence === balanceSequence) balanceLoading.value = false
    }
  },
)

onMounted(async () => {
  try {
    await Promise.all([catalog.ensure(), loadProducts(), store.load()])
    openFromQuery()
  } catch (error) {
    toast.error(apiErrorMessage(error))
  }
})

watch(
  () => route.query.action,
  () => openFromQuery(),
)
</script>

<template>
  <PageHeader
    eyebrow="Operação"
    title="Movimentações"
    description="Razão auditável de entradas, saídas, transferências e ajustes."
  >
    <template #actions>
      <Button variant="secondary" :loading="exporting" @click="exportCsv">
        <Download :size="14" />
        Exportar CSV
      </Button>
      <template v-if="auth.canWrite">
        <Button variant="primary" @click="openAction('entry')">
          <ArrowDownToLine :size="14" />
          Entrada
        </Button>
        <Button variant="secondary" @click="openAction('exit')">
          <ArrowUpFromLine :size="14" />
          Saída
        </Button>
        <Button variant="secondary" @click="openAction('transfer')">
          <ArrowLeftRight :size="14" />
          Transferir
        </Button>
        <Button variant="secondary" @click="openAction('adjustment')">
          <SlidersHorizontal :size="14" />
          Ajustar
        </Button>
      </template>
    </template>
  </PageHeader>

  <form
    class="flex flex-wrap items-center gap-2 rounded-lg border border-line bg-surface p-2.5"
    @submit.prevent="store.applyFilters()"
  >
    <div class="relative min-w-[180px] flex-1 sm:max-w-[240px]">
      <Search :size="14" class="pointer-events-none absolute left-2.5 top-1/2 -translate-y-1/2 text-faint" />
      <input
        v-model="store.filters.q"
        class="control pl-8 pr-8"
        type="search"
        placeholder="Produto, SKU ou motivo"
        aria-label="Buscar movimentação"
      />
      <button
        v-if="store.filters.q"
        type="button"
        class="absolute right-1 top-1/2 -translate-y-1/2 rounded p-1.5 text-faint hover:text-ink"
        aria-label="Limpar busca"
        @click="store.filters.q = ''; store.applyFilters()"
      >
        <X :size="13" />
      </button>
    </div>

    <select
      v-model="store.filters.type"
      class="control w-auto min-w-[140px]"
      aria-label="Tipo"
      @change="store.applyFilters()"
    >
      <option value="">Todos os tipos</option>
      <option v-for="type in MOVEMENT_TYPES" :key="type" :value="type">
        {{ movementLabel(type) }}
      </option>
    </select>

    <select
      v-model="store.filters.productId"
      class="control w-auto min-w-[180px] max-w-[240px]"
      aria-label="Produto"
      @change="store.applyFilters()"
    >
      <option value="">Todos os produtos</option>
      <option v-for="product in products" :key="product.id" :value="String(product.id)">
        {{ product.sku }} · {{ product.name }}
      </option>
    </select>

    <select
      v-model="store.filters.warehouseId"
      class="control w-auto min-w-[170px]"
      aria-label="Depósito"
      @change="store.applyFilters()"
    >
      <option value="">Todos os depósitos</option>
      <option v-for="warehouse in catalog.warehouses" :key="warehouse.id" :value="String(warehouse.id)">
        {{ warehouse.code }} · {{ warehouse.name }}
      </option>
    </select>

    <div class="flex items-center gap-1.5">
      <input
        v-model="store.filters.from"
        class="control w-[132px]"
        type="date"
        aria-label="Data inicial"
        title="Data inicial"
        @change="store.applyFilters()"
      />
      <span class="text-[11px] text-faint">até</span>
      <input
        v-model="store.filters.to"
        class="control w-[132px]"
        type="date"
        aria-label="Data final"
        title="Data final"
        @change="store.applyFilters()"
      />
    </div>

    <div class="ml-auto flex items-center gap-3">
      <span class="num hidden text-[11px] text-faint sm:block">
        {{ store.totalElements }} {{ store.totalElements === 1 ? 'lançamento' : 'lançamentos' }}
      </span>
      <button
        v-if="
          store.filters.q ||
          store.filters.type ||
          store.filters.productId ||
          store.filters.warehouseId ||
          store.filters.from ||
          store.filters.to
        "
        type="button"
        class="text-[11.5px] text-muted transition-colors hover:text-ink"
        @click="store.clearFilters()"
      >
        Limpar filtros
      </button>
    </div>
  </form>

  <div class="mt-3 overflow-hidden rounded-lg border border-line bg-surface">
    <div class="overflow-x-auto">
      <table class="tbl">
        <thead>
          <tr>
            <th>Data</th>
            <th>Tipo</th>
            <th>Produto</th>
            <th>Depósito</th>
            <th class="text-right">Qtd.</th>
            <th class="text-right">Delta</th>
            <th class="text-right">Saldo</th>
            <th>Usuário</th>
            <th>Motivo</th>
            <th class="text-right"></th>
          </tr>
        </thead>

        <TableSkeleton v-if="store.loading" :cols="10" />
        <tbody v-else-if="store.items.length">
          <tr v-for="movement in store.items" :key="movement.id">
            <td class="whitespace-nowrap">
              <p class="num text-[12px] text-ink-soft">{{ dateShort(movement.createdAt) }}</p>
              <p class="num text-[10.5px] text-faint">{{ timeShort(movement.createdAt) }}</p>
            </td>
            <td>
              <Badge :tone="typeTone(movement.type)">{{ movementLabel(movement.type) }}</Badge>
              <p v-if="movement.transferId" class="mono mt-0.5 text-[9.5px] text-faint">
                #{{ movement.transferId.slice(0, 8) }}
              </p>
            </td>
            <td>
              <p class="max-w-[220px] truncate font-medium text-ink">{{ movement.productName }}</p>
              <p class="mono text-faint">{{ movement.sku }}</p>
            </td>
            <td>
              <p class="text-ink-soft">{{ movement.warehouseCode }}</p>
              <p class="max-w-[140px] truncate text-[10.5px] text-faint">{{ movement.warehouseName }}</p>
            </td>
            <td class="num whitespace-nowrap text-right text-ink-soft">{{ qty(movement.quantity) }}</td>
            <td class="text-right">
              <span
                class="num font-medium"
                :class="Number(movement.delta) >= 0 ? 'text-accent' : 'text-danger'"
              >
                {{ signed(movement.delta) }}
              </span>
            </td>
            <td class="num text-right font-medium text-ink">{{ qty(movement.balanceAfter) }}</td>
            <td>
              <p class="max-w-[150px] truncate text-[11.5px] text-muted" :title="movement.createdBy">
                {{ movement.createdBy }}
              </p>
            </td>
            <td>
              <p class="max-w-[170px] truncate text-[11.5px] text-muted" :title="movement.reason ?? ''">
                {{ movement.reason || '—' }}
              </p>
            </td>
            <td class="text-right">
              <button
                type="button"
                class="rounded p-1.5 text-faint transition-colors hover:bg-raised hover:text-ink"
                title="Ver detalhes"
                @click="detail = movement"
              >
                <Eye :size="14" />
              </button>
            </td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr>
            <td colspan="10">
              <EmptyState
                title="Nenhuma movimentação encontrada"
                message="Ajuste o período ou os filtros. Entradas e saídas registradas aparecem aqui em ordem cronológica."
              >
                <template #icon>
                  <Search :size="15" />
                </template>
                <template v-if="auth.canWrite" #action>
                  <Button variant="primary" size="sm" @click="openAction('entry')">
                    <ArrowDownToLine :size="13" />
                    Registrar entrada
                  </Button>
                </template>
              </EmptyState>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="border-t border-line">
      <Pagination
        :page="store.page"
        :size="store.size"
        :total-elements="store.totalElements"
        :total-pages="store.totalPages"
        @update:page="store.setPage"
        @update:size="store.setSize"
      />
    </div>
  </div>

  <Drawer :open="drawerOpen" :title="actionMeta[action].title" :subtitle="actionMeta[action].subtitle" @close="closeDrawer">
    <form id="movement-form" class="space-y-4" @submit.prevent="submit">
      <div class="grid grid-cols-2 gap-1 rounded-md bg-raised p-1 sm:grid-cols-4">
        <button
          v-for="kind in (['entry', 'exit', 'transfer', 'adjustment'] as ActionKind[])"
          :key="kind"
          type="button"
          class="inline-flex h-7 items-center justify-center gap-1 rounded text-[11px] font-medium transition-colors"
          :class="action === kind ? 'bg-surface text-ink shadow-sm' : 'text-muted hover:text-ink'"
          @click="action = kind; errors = {}; formError = ''"
        >
          <ArrowDownToLine v-if="kind === 'entry'" :size="12" />
          <ArrowUpFromLine v-else-if="kind === 'exit'" :size="12" />
          <ArrowLeftRight v-else-if="kind === 'transfer'" :size="12" />
          <SlidersHorizontal v-else :size="12" />
          {{ actionMeta[kind].label }}
        </button>
      </div>

      <div
        v-if="formError"
        class="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-[12px] leading-relaxed text-danger"
      >
        {{ formError }}
      </div>

      <div v-if="activeProducts.length === 0" class="rounded-md border border-warn/25 bg-warn-soft px-3 py-2 text-[12px] text-warn">
        Nenhum produto ativo.
        <RouterLink to="/produtos" class="link">Cadastre um produto</RouterLink>
        antes de movimentar.
      </div>

      <div v-if="activeWarehouses.length === 0" class="rounded-md border border-warn/25 bg-warn-soft px-3 py-2 text-[12px] text-warn">
        Nenhum depósito ativo.
        <RouterLink to="/depositos" class="link">Cadastre um depósito</RouterLink>
        antes de movimentar.
      </div>

      <div>
        <label class="label" for="movement-product">Produto</label>
        <select id="movement-product" v-model="form.productId" class="control" required>
          <option value="" disabled>Selecione um produto</option>
          <option v-for="product in activeProducts" :key="product.id" :value="String(product.id)">
            {{ product.sku }} · {{ product.name }}
          </option>
        </select>
        <p v-if="errors.productId" class="mt-1 text-[11px] text-danger">{{ errors.productId }}</p>
      </div>

      <div class="grid gap-3 sm:grid-cols-2">
        <div>
          <label class="label" for="movement-warehouse">
            {{ action === 'transfer' ? 'Depósito de origem' : 'Depósito' }}
          </label>
          <select id="movement-warehouse" v-model="form.warehouseId" class="control" required>
            <option value="" disabled>Selecione</option>
            <option v-for="warehouse in activeWarehouses" :key="warehouse.id" :value="String(warehouse.id)">
              {{ warehouse.code }} · {{ warehouse.name }}
            </option>
          </select>
          <p v-if="errors.warehouseId || errors.sourceWarehouseId" class="mt-1 text-[11px] text-danger">
            {{ errors.warehouseId || errors.sourceWarehouseId }}
          </p>
        </div>

        <div v-if="action === 'transfer'">
          <label class="label" for="movement-destination">Depósito de destino</label>
          <select id="movement-destination" v-model="form.destinationWarehouseId" class="control" required>
            <option value="" disabled>Selecione</option>
            <option v-for="warehouse in destinationOptions" :key="warehouse.id" :value="String(warehouse.id)">
              {{ warehouse.code }} · {{ warehouse.name }}
            </option>
          </select>
          <p v-if="errors.destinationWarehouseId" class="mt-1 text-[11px] text-danger">
            {{ errors.destinationWarehouseId }}
          </p>
        </div>

        <div v-else>
          <label class="label" for="movement-quantity">
            Quantidade{{ selectedProduct ? ` (${selectedProduct.unit})` : '' }}
          </label>
          <input
            v-if="action !== 'adjustment'"
            id="movement-quantity"
            v-model="form.quantity"
            class="control num"
            type="number"
            min="0.001"
            step="0.001"
            placeholder="0"
            required
          />
          <input
            v-else
            id="movement-quantity"
            v-model="form.newQuantity"
            class="control num"
            type="number"
            min="0"
            step="0.001"
            placeholder="Saldo final"
            required
          />
          <p v-if="errors.quantity || errors.newQuantity" class="mt-1 text-[11px] text-danger">
            {{ errors.quantity || errors.newQuantity }}
          </p>
        </div>
      </div>

      <div v-if="action === 'transfer'" class="grid gap-3 sm:grid-cols-2">
        <div>
          <label class="label" for="movement-quantity-transfer">
            Quantidade{{ selectedProduct ? ` (${selectedProduct.unit})` : '' }}
          </label>
          <input
            id="movement-quantity-transfer"
            v-model="form.quantity"
            class="control num"
            type="number"
            min="0.001"
            step="0.001"
            placeholder="0"
            required
          />
          <p v-if="errors.quantity" class="mt-1 text-[11px] text-danger">{{ errors.quantity }}</p>
        </div>
      </div>

      <div v-if="form.productId && form.warehouseId" class="rounded-md border border-line bg-raised px-3 py-2">
        <div class="flex items-center justify-between gap-2 text-[11.5px]">
          <span class="text-muted">Saldo atual no depósito</span>
          <span v-if="balanceLoading" class="text-faint">consultando…</span>
          <span v-else-if="balance" class="num font-medium text-ink">
            {{ qty(balance.quantity) }} {{ selectedProduct?.unit }} ·
            {{ money(balance.averageCost) }}/un
          </span>
          <span v-else class="text-faint">Sem saldo registrado</span>
        </div>
      </div>

      <div v-if="action === 'entry'" class="grid gap-3 sm:grid-cols-2">
        <div>
          <label class="label" for="movement-cost">Custo unitário (R$)</label>
          <input
            id="movement-cost"
            v-model="form.unitCost"
            class="control num"
            type="number"
            min="0"
            step="0.0001"
            :placeholder="
              selectedProduct ? `Padrão: ${money(selectedProduct.lastUnitCost)}` : 'Opcional'
            "
          />
          <p v-if="errors.unitCost" class="mt-1 text-[11px] text-danger">{{ errors.unitCost }}</p>
        </div>
        <div>
          <label class="label" for="movement-supplier">Fornecedor</label>
          <select id="movement-supplier" v-model="form.supplierId" class="control">
            <option value="">Sem fornecedor</option>
            <option v-for="supplier in activeSuppliers" :key="supplier.id" :value="String(supplier.id)">
              {{ supplier.name }}
            </option>
          </select>
          <p v-if="errors.supplierId" class="mt-1 text-[11px] text-danger">{{ errors.supplierId }}</p>
        </div>
      </div>

      <div v-if="action === 'entry' || action === 'transfer'">
        <label class="label" for="movement-note">Observação</label>
        <input
          id="movement-note"
          v-model="form.note"
          class="control"
          maxlength="255"
          placeholder="Opcional"
        />
        <p v-if="errors.note" class="mt-1 text-[11px] text-danger">{{ errors.note }}</p>
      </div>

      <div v-if="action === 'exit' || action === 'adjustment'">
        <label class="label" for="movement-reason">Motivo</label>
        <input
          id="movement-reason"
          v-model="form.reason"
          class="control"
          maxlength="255"
          :placeholder="action === 'exit' ? 'Venda, consumo, perda…' : 'Inventário físico'"
          required
        />
        <p v-if="errors.reason" class="mt-1 text-[11px] text-danger">{{ errors.reason }}</p>
      </div>

      <p class="border-t border-line pt-3 text-[11px] leading-relaxed text-faint">
        Todo lançamento é imutável e registra usuário, data, saldo anterior e saldo resultante.
      </p>
    </form>

    <template #footer>
      <div class="flex items-center justify-end gap-2">
        <Button variant="secondary" :disabled="saving" @click="closeDrawer">Cancelar</Button>
        <Button type="submit" form="movement-form" variant="primary" :loading="saving">
          {{ actionMeta[action].title }}
        </Button>
      </div>
    </template>
  </Drawer>

  <Drawer
    :open="Boolean(detail)"
    title="Detalhes da movimentação"
    :subtitle="detail ? `#${detail.id} · ${dateTime(detail.createdAt)}` : ''"
    @close="detail = null"
  >
    <div v-if="detail" class="space-y-5">
      <div class="flex items-center justify-between gap-3">
        <Badge :tone="typeTone(detail.type)">{{ movementLabel(detail.type) }}</Badge>
        <span class="mono text-faint">#{{ detail.id }}</span>
      </div>

      <dl class="grid grid-cols-[130px_minmax(0,1fr)] gap-y-2.5 text-[12.5px]">
        <dt class="text-muted">Produto</dt>
        <dd>
          <p class="font-medium text-ink">{{ detail.productName }}</p>
          <p class="mono text-faint">{{ detail.sku }}</p>
        </dd>

        <dt class="text-muted">Depósito</dt>
        <dd class="text-ink-soft">{{ detail.warehouseCode }} · {{ detail.warehouseName }}</dd>

        <dt class="text-muted">Quantidade</dt>
        <dd class="num text-ink">{{ qty(detail.quantity) }}</dd>

        <dt class="text-muted">Custo unitário</dt>
        <dd class="num text-ink">{{ money(detail.unitCost) }}</dd>

        <dt class="text-muted">Valor total</dt>
        <dd class="num text-ink">{{ money(detail.totalCost) }}</dd>

        <dt class="text-muted">Fornecedor</dt>
        <dd class="text-ink-soft">{{ detail.supplierName || '—' }}</dd>

        <dt class="text-muted">Motivo / obs.</dt>
        <dd class="text-ink-soft">{{ detail.reason || '—' }}</dd>

        <dt class="text-muted">Usuário</dt>
        <dd class="break-all text-ink-soft">{{ detail.createdBy }}</dd>

        <dt class="text-muted">Transferência</dt>
        <dd class="mono break-all text-ink-soft">{{ detail.transferId || '—' }}</dd>
      </dl>

      <div class="grid grid-cols-3 divide-x divide-line rounded-md border border-line bg-raised">
        <div class="px-3 py-2.5">
          <p class="text-[10.5px] uppercase tracking-[0.07em] text-muted">Saldo anterior</p>
          <p class="num mt-0.5 text-[15px] font-semibold">{{ qty(previousBalance(detail)) }}</p>
        </div>
        <div class="px-3 py-2.5">
          <p class="text-[10.5px] uppercase tracking-[0.07em] text-muted">Delta</p>
          <p
            class="num mt-0.5 text-[15px] font-semibold"
            :class="Number(detail.delta) >= 0 ? 'text-accent' : 'text-danger'"
          >
            {{ signed(detail.delta) }}
          </p>
        </div>
        <div class="px-3 py-2.5">
          <p class="text-[10.5px] uppercase tracking-[0.07em] text-muted">Saldo após</p>
          <p class="num mt-0.5 text-[15px] font-semibold">{{ qty(detail.balanceAfter) }}</p>
        </div>
      </div>

      <p class="text-[11px] leading-relaxed text-faint">
        Lançamento imutável. Correções devem ser feitas por um novo ajuste de inventário.
      </p>
    </div>

    <template #footer>
      <div class="flex justify-end">
        <Button variant="secondary" @click="detail = null">Fechar</Button>
      </div>
    </template>
  </Drawer>
</template>
