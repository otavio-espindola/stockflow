<script setup lang="ts">
import { Pencil, Plus, Power, PowerOff, Search, Warehouse, X } from '@lucide/vue'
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
import { useWarehousesStore } from '../stores/registries'
import type { Warehouse as WarehouseModel, WarehousePayload } from '../types/api'

const store = useWarehousesStore()
const catalog = useCatalogStore()
const auth = useAuthStore()

const drawerOpen = ref(false)
const editing = ref<WarehouseModel | null>(null)
const saving = ref(false)
const errors = ref<Record<string, string>>({})
const formError = ref('')

const deactivateTarget = ref<WarehouseModel | null>(null)
const deactivating = ref(false)

const form = reactive({ name: '', code: '', address: '' })

function openCreate(): void {
  editing.value = null
  errors.value = {}
  formError.value = ''
  Object.assign(form, { name: '', code: '', address: '' })
  drawerOpen.value = true
}

function openEdit(warehouse: WarehouseModel): void {
  editing.value = warehouse
  errors.value = {}
  formError.value = ''
  Object.assign(form, {
    name: warehouse.name,
    code: warehouse.code,
    address: warehouse.address ?? '',
  })
  drawerOpen.value = true
}

async function submit(): Promise<void> {
  errors.value = {}
  formError.value = ''
  saving.value = true
  try {
    const payload: WarehousePayload = {
      name: form.name.trim(),
      code: form.code.trim(),
      address: form.address.trim() || null,
    }
    await store.save(payload, editing.value?.id ?? null)
    toast.success(editing.value ? 'Depósito atualizado.' : 'Depósito cadastrado.')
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
    toast.success('Depósito desativado.')
    await catalog.refresh()
  } catch (error) {
    toast.error(apiErrorMessage(error))
  } finally {
    deactivating.value = false
    deactivateTarget.value = null
  }
}

async function activate(warehouse: WarehouseModel): Promise<void> {
  try {
    await store.activate(warehouse.id)
    toast.success('Depósito reativado.')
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
    title="Depósitos"
    description="Locais de estocagem. Depósitos com saldo não podem ser desativados."
  >
    <template #actions>
      <Button v-if="auth.canWrite" variant="primary" @click="openCreate">
        <Plus :size="14" />
        Novo depósito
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
        placeholder="Nome ou código"
        aria-label="Buscar depósito"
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
      <option value="true">Ativos</option>
      <option value="false">Inativos</option>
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
            <th>Depósito</th>
            <th>Endereço</th>
            <th>Status</th>
            <th>Atualizado</th>
            <th v-if="auth.canWrite || auth.isAdmin" class="text-right">Ações</th>
          </tr>
        </thead>

        <TableSkeleton v-if="store.loading" :cols="auth.canWrite || auth.isAdmin ? 5 : 4" />
        <tbody v-else-if="store.items.length">
          <tr v-for="warehouse in store.items" :key="warehouse.id">
            <td>
              <p class="font-medium text-ink">{{ warehouse.name }}</p>
              <p class="mono text-faint">{{ warehouse.code }}</p>
            </td>
            <td>
              <p class="max-w-[420px] truncate text-[12px] text-ink-soft" :title="warehouse.address ?? ''">
                {{ warehouse.address || '—' }}
              </p>
            </td>
            <td>
              <Badge :tone="warehouse.active ? 'success' : 'neutral'" dot>
                {{ warehouse.active ? 'Ativo' : 'Inativo' }}
              </Badge>
            </td>
            <td class="num whitespace-nowrap text-[11.5px] text-muted">{{ dateTime(warehouse.updatedAt) }}</td>
            <td v-if="auth.canWrite || auth.isAdmin" class="text-right">
              <div class="flex items-center justify-end gap-0.5">
                <button
                  v-if="auth.canWrite"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-raised hover:text-ink"
                  title="Editar"
                  @click="openEdit(warehouse)"
                >
                  <Pencil :size="14" />
                </button>
                <button
                  v-if="auth.isAdmin && warehouse.active"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-danger-soft hover:text-danger"
                  title="Desativar"
                  @click="deactivateTarget = warehouse"
                >
                  <PowerOff :size="14" />
                </button>
                <button
                  v-if="auth.isAdmin && !warehouse.active"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-accent-soft hover:text-accent"
                  title="Reativar"
                  @click="activate(warehouse)"
                >
                  <Power :size="14" />
                </button>
              </div>
            </td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr>
            <td :colspan="auth.canWrite || auth.isAdmin ? 5 : 4">
              <EmptyState
                title="Nenhum depósito encontrado"
                message="Todo saldo pertence a um depósito. Cadastre ao menos um para iniciar as movimentações."
              >
                <template #icon>
                  <Warehouse :size="15" />
                </template>
                <template v-if="auth.canWrite" #action>
                  <Button variant="primary" size="sm" @click="openCreate">
                    <Plus :size="13" />
                    Novo depósito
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
    :title="editing ? 'Editar depósito' : 'Novo depósito'"
    :subtitle="editing ? 'O código identifica o local nos relatórios.' : 'Nome e código são obrigatórios; o código é único.'"
    @close="drawerOpen = false"
  >
    <form id="warehouse-form" class="space-y-4" @submit.prevent="submit">
      <div
        v-if="formError"
        class="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-[12px] leading-relaxed text-danger"
      >
        {{ formError }}
      </div>

      <div>
        <label class="label" for="warehouse-name">Nome</label>
        <input
          id="warehouse-name"
          v-model="form.name"
          class="control"
          maxlength="120"
          placeholder="Depósito Central"
          required
        />
        <p v-if="errors.name" class="mt-1 text-[11px] text-danger">{{ errors.name }}</p>
      </div>

      <div>
        <label class="label" for="warehouse-code">Código</label>
        <input
          id="warehouse-code"
          v-model="form.code"
          class="control font-mono uppercase"
          maxlength="40"
          placeholder="CENTRAL"
          required
        />
        <p v-if="errors.code" class="mt-1 text-[11px] text-danger">{{ errors.code }}</p>
        <p class="mt-1 text-[11px] text-faint">Letras, números, ponto, hífen ou sublinhado.</p>
      </div>

      <div>
        <label class="label" for="warehouse-address">Endereço</label>
        <input
          id="warehouse-address"
          v-model="form.address"
          class="control"
          maxlength="255"
          placeholder="Rua, número, cidade"
        />
        <p v-if="errors.address" class="mt-1 text-[11px] text-danger">{{ errors.address }}</p>
      </div>
    </form>

    <template #footer>
      <div class="flex items-center justify-end gap-2">
        <Button variant="secondary" :disabled="saving" @click="drawerOpen = false">Cancelar</Button>
        <Button type="submit" form="warehouse-form" variant="primary" :loading="saving">
          {{ editing ? 'Salvar alterações' : 'Cadastrar depósito' }}
        </Button>
      </div>
    </template>
  </Drawer>

  <ConfirmDialog
    :open="Boolean(deactivateTarget)"
    title="Desativar depósito"
    :message="`O depósito ${deactivateTarget?.name ?? ''} ficará inativo. A operação é bloqueada enquanto houver saldo armazenado nele.`"
    confirm-label="Desativar"
    :loading="deactivating"
    danger
    @close="deactivateTarget = null"
    @confirm="confirmDeactivate"
  />
</template>
