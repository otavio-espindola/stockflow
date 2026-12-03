<script setup lang="ts">
import { Pencil, Plus, Power, PowerOff, Search, X } from '@lucide/vue'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import Badge from '../components/Badge.vue'
import Button from '../components/Button.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import Drawer from '../components/Drawer.vue'
import EmptyState from '../components/EmptyState.vue'
import Pagination from '../components/Pagination.vue'
import PageHeader from '../components/PageHeader.vue'
import TableSkeleton from '../components/TableSkeleton.vue'
import { apiErrorMessage, fieldErrors } from '../lib/api'
import { money, qty } from '../lib/format'
import { toast } from '../lib/toast'
import { useAuthStore } from '../stores/auth'
import { useCatalogStore } from '../stores/catalog'
import { useProductsStore } from '../stores/products'
import { UNITS, type Product, type ProductPayload, type UnitOfMeasure } from '../types/api'

const store = useProductsStore()
const catalog = useCatalogStore()
const auth = useAuthStore()
const route = useRoute()

const drawerOpen = ref(false)
const editing = ref<Product | null>(null)
const saving = ref(false)
const errors = ref<Record<string, string>>({})
const formError = ref('')

const deactivateTarget = ref<Product | null>(null)
const deactivating = ref(false)

const form = reactive({
  sku: '',
  name: '',
  description: '',
  unit: 'UN' as UnitOfMeasure,
  categoryId: '',
  minStock: '0',
  lastUnitCost: '0',
})

const activeCategories = computed(() => catalog.categories.filter((item) => item.active))
const hasActiveCategory = computed(() => activeCategories.value.length > 0)
const drawerSubtitle = computed(() =>
  editing.value
    ? `${editing.value.sku} · saldo atual ${qty(editing.value.totalStock)} ${editing.value.unit}`
    : 'Preencha os dados do item. Categoria e unidade são obrigatórias.',
)

function resetForm(): void {
  errors.value = {}
  formError.value = ''
}

function openCreate(): void {
  editing.value = null
  resetForm()
  Object.assign(form, {
    sku: '',
    name: '',
    description: '',
    unit: 'UN',
    categoryId: String(activeCategories.value[0]?.id ?? ''),
    minStock: '0',
    lastUnitCost: '0',
  })
  drawerOpen.value = true
}

function openEdit(product: Product): void {
  editing.value = product
  resetForm()
  Object.assign(form, {
    sku: product.sku,
    name: product.name,
    description: product.description ?? '',
    unit: product.unit,
    categoryId: String(product.categoryId),
    minStock: String(product.minStock),
    lastUnitCost: String(product.lastUnitCost),
  })
  drawerOpen.value = true
}

async function submit(): Promise<void> {
  resetForm()
  saving.value = true
  try {
    const payload: ProductPayload = {
      sku: form.sku.trim(),
      name: form.name.trim(),
      description: form.description.trim() || null,
      unit: form.unit,
      categoryId: Number(form.categoryId),
      minStock: Number(form.minStock || 0),
      lastUnitCost: Number(form.lastUnitCost || 0),
    }
    await store.save(editing.value?.id ?? null, payload)
    toast.success(editing.value ? 'Produto atualizado.' : 'Produto cadastrado.')
    drawerOpen.value = false
    await Promise.all([store.load(), catalog.refresh()])
  } catch (error) {
    errors.value = fieldErrors(error)
    formError.value = Object.keys(errors.value).length
      ? 'Revise os campos destacados.'
      : apiErrorMessage(error)
  } finally {
    saving.value = false
  }
}

function askDeactivate(product: Product): void {
  deactivateTarget.value = product
}

async function confirmDeactivate(): Promise<void> {
  if (!deactivateTarget.value) return
  deactivating.value = true
  try {
    await store.deactivate(deactivateTarget.value.id)
    toast.success('Produto desativado.')
  } catch (error) {
    toast.error(apiErrorMessage(error))
  } finally {
    deactivating.value = false
    deactivateTarget.value = null
  }
}

async function activate(product: Product): Promise<void> {
  try {
    await store.activate(product.id)
    toast.success('Produto reativado.')
  } catch (error) {
    toast.error(apiErrorMessage(error))
  }
}

function submitSearch(): void {
  store.applyFilters()
}

onMounted(async () => {
  if (typeof route.query.q === 'string') store.filters.q = route.query.q
  if (route.query.lowStock === '1') store.filters.lowStock = true
  await catalog.ensure()
  await store.load()
})

watch(
  () => [route.query.q, route.query.lowStock],
  () => {
    const q = typeof route.query.q === 'string' ? route.query.q : ''
    const lowStock = route.query.lowStock === '1'
    if (q === store.filters.q && lowStock === store.filters.lowStock) return
    store.filters.q = q
    store.filters.lowStock = lowStock
    store.applyFilters()
  },
)
</script>

<template>
  <PageHeader
    eyebrow="Operação"
    title="Produtos"
    description="Catálogo com SKU, unidade e nível mínimo. O saldo é alterado apenas por movimentações."
  >
    <template #actions>
      <Button v-if="auth.canWrite" variant="primary" @click="openCreate">
        <Plus :size="14" />
        Novo produto
      </Button>
    </template>
  </PageHeader>

  <form
    class="flex flex-wrap items-center gap-2 rounded-lg border border-line bg-surface p-2.5"
    @submit.prevent="submitSearch"
  >
    <div class="relative min-w-[200px] flex-1 sm:max-w-[300px]">
      <Search :size="14" class="pointer-events-none absolute left-2.5 top-1/2 -translate-y-1/2 text-faint" />
      <input
        v-model="store.filters.q"
        class="control pl-8 pr-8"
        type="search"
        placeholder="SKU ou nome"
        aria-label="Buscar produto"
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
      v-model="store.filters.categoryId"
      class="control w-auto min-w-[168px]"
      aria-label="Categoria"
      @change="store.applyFilters()"
    >
      <option value="">Todas as categorias</option>
      <option v-for="category in catalog.categories" :key="category.id" :value="String(category.id)">
        {{ category.name }}{{ category.active ? '' : ' (inativa)' }}
      </option>
    </select>

    <select
      v-model="store.filters.active"
      class="control w-auto"
      aria-label="Status"
      @change="store.applyFilters()"
    >
      <option value="">Todos os status</option>
      <option value="true">Ativos</option>
      <option value="false">Inativos</option>
    </select>

    <button
      type="button"
      class="inline-flex h-9 items-center gap-1.5 rounded-md border px-2.5 text-[12px] font-medium transition-colors"
      :class="
        store.filters.lowStock
          ? 'border-warn/30 bg-warn-soft text-warn'
          : 'border-line-strong bg-surface text-muted hover:bg-raised hover:text-ink'
      "
      @click="store.filters.lowStock = !store.filters.lowStock; store.applyFilters()"
    >
      Estoque baixo
    </button>

    <button
      v-if="store.filters.q || store.filters.categoryId || store.filters.active || store.filters.lowStock"
      type="button"
      class="ml-auto text-[11.5px] text-muted transition-colors hover:text-ink"
      @click="store.clearFilters()"
    >
      Limpar filtros
    </button>
  </form>

  <div class="mt-3 overflow-hidden rounded-lg border border-line bg-surface">
    <div class="overflow-x-auto">
      <table class="tbl">
        <thead>
          <tr>
            <th>Produto</th>
            <th>Categoria</th>
            <th class="text-right">Saldo</th>
            <th>Un.</th>
            <th class="text-right">Custo</th>
            <th>Status</th>
            <th v-if="auth.canWrite || auth.isAdmin" class="text-right">Ações</th>
          </tr>
        </thead>

        <TableSkeleton v-if="store.loading" :cols="auth.canWrite || auth.isAdmin ? 7 : 6" />
        <tbody v-else-if="store.items.length">
          <tr v-for="product in store.items" :key="product.id">
            <td>
              <p class="font-medium text-ink">{{ product.name }}</p>
              <p class="mono text-faint">{{ product.sku }}</p>
            </td>
            <td class="text-ink-soft">{{ product.categoryName }}</td>
            <td class="text-right">
              <p class="num font-medium" :class="product.lowStock ? 'text-warn' : 'text-ink'">
                {{ qty(product.totalStock) }}
              </p>
              <p class="num text-[10.5px] text-faint">mín. {{ qty(product.minStock) }}</p>
            </td>
            <td><span class="mono text-muted">{{ product.unit }}</span></td>
            <td class="num text-right text-ink-soft">{{ money(product.lastUnitCost) }}</td>
            <td>
              <div class="flex flex-wrap gap-1">
                <Badge :tone="product.active ? 'success' : 'neutral'" dot>
                  {{ product.active ? 'Ativo' : 'Inativo' }}
                </Badge>
                <Badge v-if="product.lowStock" tone="warn">Baixo</Badge>
              </div>
            </td>
            <td v-if="auth.canWrite || auth.isAdmin" class="text-right">
              <div class="flex items-center justify-end gap-0.5">
                <button
                  v-if="auth.canWrite"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-raised hover:text-ink"
                  title="Editar"
                  @click="openEdit(product)"
                >
                  <Pencil :size="14" />
                </button>
                <button
                  v-if="auth.isAdmin && product.active"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-danger-soft hover:text-danger"
                  title="Desativar"
                  @click="askDeactivate(product)"
                >
                  <PowerOff :size="14" />
                </button>
                <button
                  v-if="auth.isAdmin && !product.active"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-accent-soft hover:text-accent"
                  title="Reativar"
                  @click="activate(product)"
                >
                  <Power :size="14" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr>
            <td :colspan="auth.canWrite || auth.isAdmin ? 7 : 6">
              <EmptyState
                title="Nenhum produto encontrado"
                message="Ajuste os filtros ou cadastre o primeiro item do catálogo."
              >
                <template #icon>
                  <Search :size="15" />
                </template>
                <template v-if="auth.canWrite" #action>
                  <Button variant="primary" size="sm" @click="openCreate">
                    <Plus :size="13" />
                    Novo produto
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

  <Drawer
    :open="drawerOpen"
    :title="editing ? 'Editar produto' : 'Novo produto'"
    :subtitle="drawerSubtitle"
    @close="drawerOpen = false"
  >
    <form id="product-form" class="space-y-4" @submit.prevent="submit">
      <div
        v-if="formError"
        class="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-[12px] leading-relaxed text-danger"
      >
        {{ formError }}
      </div>

      <div class="grid grid-cols-2 gap-3">
        <div>
          <label class="label" for="product-sku">SKU</label>
          <input
            id="product-sku"
            v-model="form.sku"
            class="control font-mono text-[12.5px]"
            maxlength="60"
            placeholder="COCA-2L"
            required
          />
          <p v-if="errors.sku" class="mt-1 text-[11px] text-danger">{{ errors.sku }}</p>
        </div>
        <div>
          <label class="label" for="product-unit">Unidade</label>
          <select id="product-unit" v-model="form.unit" class="control">
            <option v-for="unit in UNITS" :key="unit" :value="unit">{{ unit }}</option>
          </select>
          <p v-if="errors.unit" class="mt-1 text-[11px] text-danger">{{ errors.unit }}</p>
        </div>
      </div>

      <div>
        <label class="label" for="product-name">Nome</label>
        <input
          id="product-name"
          v-model="form.name"
          class="control"
          maxlength="150"
          placeholder="Coca-Cola 2L"
          required
        />
        <p v-if="errors.name" class="mt-1 text-[11px] text-danger">{{ errors.name }}</p>
      </div>

      <div>
        <label class="label" for="product-category">Categoria</label>
        <select id="product-category" v-model="form.categoryId" class="control" required>
          <option value="" disabled>Selecione uma categoria</option>
          <option v-for="category in catalog.categories" :key="category.id" :value="String(category.id)">
            {{ category.name }}{{ category.active ? '' : ' (inativa)' }}
          </option>
        </select>
        <p v-if="errors.categoryId" class="mt-1 text-[11px] text-danger">{{ errors.categoryId }}</p>
        <p v-if="!hasActiveCategory" class="mt-1.5 text-[11.5px] text-warn">
          Nenhuma categoria ativa.
          <RouterLink to="/categorias" class="link">Cadastre uma categoria</RouterLink>
          antes de criar produtos.
        </p>
      </div>

      <div class="grid grid-cols-2 gap-3">
        <div>
          <label class="label" for="product-min">Estoque mínimo</label>
          <input
            id="product-min"
            v-model="form.minStock"
            class="control num"
            type="number"
            min="0"
            step="0.001"
            required
          />
          <p v-if="errors.minStock" class="mt-1 text-[11px] text-danger">{{ errors.minStock }}</p>
        </div>
        <div>
          <label class="label" for="product-cost">Custo unitário (R$)</label>
          <input
            id="product-cost"
            v-model="form.lastUnitCost"
            class="control num"
            type="number"
            min="0"
            step="0.0001"
          />
          <p v-if="errors.lastUnitCost" class="mt-1 text-[11px] text-danger">
            {{ errors.lastUnitCost }}
          </p>
        </div>
      </div>

      <div>
        <label class="label" for="product-description">Descrição</label>
        <textarea
          id="product-description"
          v-model="form.description"
          class="control"
          maxlength="500"
          placeholder="Opcional"
        />
        <p v-if="errors.description" class="mt-1 text-[11px] text-danger">{{ errors.description }}</p>
      </div>

      <p class="border-t border-line pt-3 text-[11px] leading-relaxed text-faint">
        O saldo e o custo médio são recalculados pelas movimentações. A unidade não pode ser alterada
        enquanto o produto tiver saldo.
      </p>
    </form>

    <template #footer>
      <div class="flex items-center justify-end gap-2">
        <Button variant="secondary" :disabled="saving" @click="drawerOpen = false">Cancelar</Button>
        <Button type="submit" form="product-form" variant="primary" :loading="saving">
          {{ editing ? 'Salvar alterações' : 'Cadastrar produto' }}
        </Button>
      </div>
    </template>
  </Drawer>

  <ConfirmDialog
    :open="Boolean(deactivateTarget)"
    title="Desativar produto"
    :message="`O produto ${deactivateTarget?.name ?? ''} ficará inativo e não poderá ser movimentado. A desativação é bloqueada se houver saldo em algum depósito.`"
    confirm-label="Desativar"
    :loading="deactivating"
    danger
    @close="deactivateTarget = null"
    @confirm="confirmDeactivate"
  />
</template>
