<script setup lang="ts">
import { Pencil, Plus, Power, PowerOff, Search, Tags, X } from '@lucide/vue'
import { onMounted, reactive, ref } from 'vue'
import Badge from '../components/Badge.vue'
import Button from '../components/Button.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import Drawer from '../components/Drawer.vue'
import EmptyState from '../components/EmptyState.vue'
import Pagination from '../components/Pagination.vue'
import PageHeader from '../components/PageHeader.vue'
import TableSkeleton from '../components/TableSkeleton.vue'
import { apiErrorMessage, fieldErrors } from '../lib/api'
import { dateTime } from '../lib/format'
import { toast } from '../lib/toast'
import { useAuthStore } from '../stores/auth'
import { useCatalogStore } from '../stores/catalog'
import { useCategoriesStore } from '../stores/registries'
import type { Category, CategoryPayload } from '../types/api'

const store = useCategoriesStore()
const catalog = useCatalogStore()
const auth = useAuthStore()

const drawerOpen = ref(false)
const editing = ref<Category | null>(null)
const saving = ref(false)
const errors = ref<Record<string, string>>({})
const formError = ref('')

const deactivateTarget = ref<Category | null>(null)
const deactivating = ref(false)

const form = reactive({ name: '', description: '' })

function openCreate(): void {
  editing.value = null
  errors.value = {}
  formError.value = ''
  form.name = ''
  form.description = ''
  drawerOpen.value = true
}

function openEdit(category: Category): void {
  editing.value = category
  errors.value = {}
  formError.value = ''
  form.name = category.name
  form.description = category.description ?? ''
  drawerOpen.value = true
}

async function submit(): Promise<void> {
  errors.value = {}
  formError.value = ''
  saving.value = true
  try {
    const payload: CategoryPayload = {
      name: form.name.trim(),
      description: form.description.trim() || null,
    }
    await store.save(payload, editing.value?.id ?? null)
    toast.success(editing.value ? 'Categoria atualizada.' : 'Categoria cadastrada.')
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

async function confirmDeactivate(): Promise<void> {
  if (!deactivateTarget.value) return
  deactivating.value = true
  try {
    await store.deactivate(deactivateTarget.value.id)
    toast.success('Categoria desativada.')
    await catalog.refresh()
  } catch (error) {
    toast.error(apiErrorMessage(error))
  } finally {
    deactivating.value = false
    deactivateTarget.value = null
  }
}

async function activate(category: Category): Promise<void> {
  try {
    await store.activate(category.id)
    toast.success('Categoria reativada.')
    await catalog.refresh()
  } catch (error) {
    toast.error(apiErrorMessage(error))
  }
}

onMounted(() => {
  void store.load()
})
</script>

<template>
  <PageHeader
    eyebrow="Cadastros"
    title="Categorias"
    description="Agrupamento dos produtos. Categorias com produtos ativos não podem ser desativadas."
  >
    <template #actions>
      <Button v-if="auth.canWrite" variant="primary" @click="openCreate">
        <Plus :size="14" />
        Nova categoria
      </Button>
    </template>
  </PageHeader>

  <form
    class="flex flex-wrap items-center gap-2 rounded-lg border border-line bg-surface p-2.5"
    @submit.prevent="store.applyFilters()"
  >
    <div class="relative min-w-[200px] flex-1 sm:max-w-[300px]">
      <Search :size="14" class="pointer-events-none absolute left-2.5 top-1/2 -translate-y-1/2 text-faint" />
      <input
        v-model="store.filters.q"
        class="control pl-8 pr-8"
        type="search"
        placeholder="Nome da categoria"
        aria-label="Buscar categoria"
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
      v-model="store.filters.active"
      class="control w-auto"
      aria-label="Status"
      @change="store.applyFilters()"
    >
      <option value="">Todos os status</option>
      <option value="true">Ativas</option>
      <option value="false">Inativas</option>
    </select>

    <button
      v-if="store.filters.q || store.filters.active"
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
            <th>Categoria</th>
            <th>Status</th>
            <th>Atualizada</th>
            <th v-if="auth.canWrite || auth.isAdmin" class="text-right">Ações</th>
          </tr>
        </thead>

        <TableSkeleton v-if="store.loading" :cols="auth.canWrite || auth.isAdmin ? 4 : 3" />
        <tbody v-else-if="store.items.length">
          <tr v-for="category in store.items" :key="category.id">
            <td>
              <p class="font-medium text-ink">{{ category.name }}</p>
              <p class="max-w-[520px] truncate text-[11.5px] text-faint">
                {{ category.description || 'Sem descrição' }}
              </p>
            </td>
            <td>
              <Badge :tone="category.active ? 'success' : 'neutral'" dot>
                {{ category.active ? 'Ativa' : 'Inativa' }}
              </Badge>
            </td>
            <td class="num whitespace-nowrap text-[11.5px] text-muted">{{ dateTime(category.updatedAt) }}</td>
            <td v-if="auth.canWrite || auth.isAdmin" class="text-right">
              <div class="flex items-center justify-end gap-0.5">
                <button
                  v-if="auth.canWrite"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-raised hover:text-ink"
                  title="Editar"
                  @click="openEdit(category)"
                >
                  <Pencil :size="14" />
                </button>
                <button
                  v-if="auth.isAdmin && category.active"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-danger-soft hover:text-danger"
                  title="Desativar"
                  @click="deactivateTarget = category"
                >
                  <PowerOff :size="14" />
                </button>
                <button
                  v-if="auth.isAdmin && !category.active"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-accent-soft hover:text-accent"
                  title="Reativar"
                  @click="activate(category)"
                >
                  <Power :size="14" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr>
            <td :colspan="auth.canWrite || auth.isAdmin ? 4 : 3">
              <EmptyState
                title="Nenhuma categoria encontrada"
                message="Categorias organizam o catálogo e são obrigatórias para cadastrar produtos."
              >
                <template #icon>
                  <Tags :size="15" />
                </template>
                <template v-if="auth.canWrite" #action>
                  <Button variant="primary" size="sm" @click="openCreate">
                    <Plus :size="13" />
                    Nova categoria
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
    :title="editing ? 'Editar categoria' : 'Nova categoria'"
    :subtitle="editing ? 'Alterações valem apenas para o cadastro.' : 'Agrupe produtos com a mesma natureza.'"
    @close="drawerOpen = false"
  >
    <form id="category-form" class="space-y-4" @submit.prevent="submit">
      <div
        v-if="formError"
        class="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-[12px] leading-relaxed text-danger"
      >
        {{ formError }}
      </div>

      <div>
        <label class="label" for="category-name">Nome</label>
        <input
          id="category-name"
          v-model="form.name"
          class="control"
          maxlength="100"
          placeholder="Bebidas"
          required
        />
        <p v-if="errors.name" class="mt-1 text-[11px] text-danger">{{ errors.name }}</p>
      </div>

      <div>
        <label class="label" for="category-description">Descrição</label>
        <textarea
          id="category-description"
          v-model="form.description"
          class="control"
          maxlength="255"
          placeholder="Opcional"
        />
        <p v-if="errors.description" class="mt-1 text-[11px] text-danger">{{ errors.description }}</p>
      </div>

      <p class="border-t border-line pt-3 text-[11px] leading-relaxed text-faint">
        O nome é único (sem diferenciar maiúsculas) e não pode ser alterado em duplicidade.
      </p>
    </form>

    <template #footer>
      <div class="flex items-center justify-end gap-2">
        <Button variant="secondary" :disabled="saving" @click="drawerOpen = false">Cancelar</Button>
        <Button type="submit" form="category-form" variant="primary" :loading="saving">
          {{ editing ? 'Salvar alterações' : 'Cadastrar categoria' }}
        </Button>
      </div>
    </template>
  </Drawer>

  <ConfirmDialog
    :open="Boolean(deactivateTarget)"
    title="Desativar categoria"
    :message="`A categoria ${deactivateTarget?.name ?? ''} ficará inativa. A operação é bloqueada quando existem produtos ativos vinculados.`"
    confirm-label="Desativar"
    :loading="deactivating"
    danger
    @close="deactivateTarget = null"
    @confirm="confirmDeactivate"
  />
</template>
