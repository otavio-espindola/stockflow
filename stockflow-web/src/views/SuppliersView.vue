<script setup lang="ts">
import { Pencil, Plus, Power, PowerOff, Search, Truck, X } from '@lucide/vue'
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
import { documentLabel } from '../lib/format'
import { toast } from '../lib/toast'
import { useAuthStore } from '../stores/auth'
import { useCatalogStore } from '../stores/catalog'
import { useSuppliersStore } from '../stores/registries'
import type { Supplier, SupplierPayload } from '../types/api'

const store = useSuppliersStore()
const catalog = useCatalogStore()
const auth = useAuthStore()

const drawerOpen = ref(false)
const editing = ref<Supplier | null>(null)
const saving = ref(false)
const errors = ref<Record<string, string>>({})
const formError = ref('')

const deactivateTarget = ref<Supplier | null>(null)
const deactivating = ref(false)

const form = reactive({
  name: '',
  document: '',
  email: '',
  phone: '',
  address: '',
})

function openCreate(): void {
  editing.value = null
  errors.value = {}
  formError.value = ''
  Object.assign(form, { name: '', document: '', email: '', phone: '', address: '' })
  drawerOpen.value = true
}

function openEdit(supplier: Supplier): void {
  editing.value = supplier
  errors.value = {}
  formError.value = ''
  Object.assign(form, {
    name: supplier.name,
    document: supplier.document,
    email: supplier.email ?? '',
    phone: supplier.phone ?? '',
    address: supplier.address ?? '',
  })
  drawerOpen.value = true
}

async function submit(): Promise<void> {
  errors.value = {}
  formError.value = ''
  saving.value = true
  try {
    const payload: SupplierPayload = {
      name: form.name.trim(),
      document: form.document.trim(),
      email: form.email.trim() || null,
      phone: form.phone.trim() || null,
      address: form.address.trim() || null,
    }
    await store.save(payload, editing.value?.id ?? null)
    toast.success(editing.value ? 'Fornecedor atualizado.' : 'Fornecedor cadastrado.')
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
    toast.success('Fornecedor desativado.')
    await catalog.refresh()
  } catch (error) {
    toast.error(apiErrorMessage(error))
  } finally {
    deactivating.value = false
    deactivateTarget.value = null
  }
}

async function activate(supplier: Supplier): Promise<void> {
  try {
    await store.activate(supplier.id)
    toast.success('Fornecedor reativado.')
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
    title="Fornecedores"
    description="Origem das entradas. O CNPJ é normalizado para apenas dígitos antes de salvar."
  >
    <template #actions>
      <Button v-if="auth.canWrite" variant="primary" @click="openCreate">
        <Plus :size="14" />
        Novo fornecedor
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
        placeholder="Nome, CNPJ ou e-mail"
        aria-label="Buscar fornecedor"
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
            <th>Fornecedor</th>
            <th>Contato</th>
            <th>Endereço</th>
            <th>Status</th>
            <th v-if="auth.canWrite || auth.isAdmin" class="text-right">Ações</th>
          </tr>
        </thead>

        <TableSkeleton v-if="store.loading" :cols="auth.canWrite || auth.isAdmin ? 5 : 4" />
        <tbody v-else-if="store.items.length">
          <tr v-for="supplier in store.items" :key="supplier.id">
            <td>
              <p class="font-medium text-ink">{{ supplier.name }}</p>
              <p class="mono text-faint">{{ documentLabel(supplier.document) }}</p>
            </td>
            <td>
              <p class="text-[12px] text-ink-soft">{{ supplier.email || '—' }}</p>
              <p class="num text-[10.5px] text-faint">{{ supplier.phone || 'Sem telefone' }}</p>
            </td>
            <td>
              <p class="max-w-[260px] truncate text-[11.5px] text-muted" :title="supplier.address ?? ''">
                {{ supplier.address || '—' }}
              </p>
            </td>
            <td>
              <Badge :tone="supplier.active ? 'success' : 'neutral'" dot>
                {{ supplier.active ? 'Ativo' : 'Inativo' }}
              </Badge>
            </td>
            <td v-if="auth.canWrite || auth.isAdmin" class="text-right">
              <div class="flex items-center justify-end gap-0.5">
                <button
                  v-if="auth.canWrite"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-raised hover:text-ink"
                  title="Editar"
                  @click="openEdit(supplier)"
                >
                  <Pencil :size="14" />
                </button>
                <button
                  v-if="auth.isAdmin && supplier.active"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-danger-soft hover:text-danger"
                  title="Desativar"
                  @click="deactivateTarget = supplier"
                >
                  <PowerOff :size="14" />
                </button>
                <button
                  v-if="auth.isAdmin && !supplier.active"
                  type="button"
                  class="rounded p-1.5 text-faint transition-colors hover:bg-accent-soft hover:text-accent"
                  title="Reativar"
                  @click="activate(supplier)"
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
                title="Nenhum fornecedor encontrado"
                message="Fornecedores são opcionais nas entradas, mas ajudam a rastrear a origem da compra."
              >
                <template #icon>
                  <Truck :size="15" />
                </template>
                <template v-if="auth.canWrite" #action>
                  <Button variant="primary" size="sm" @click="openCreate">
                    <Plus :size="13" />
                    Novo fornecedor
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
    :title="editing ? 'Editar fornecedor' : 'Novo fornecedor'"
    :subtitle="editing ? 'Atualize os dados de contato e endereço.' : 'O CNPJ é obrigatório e único.'"
    @close="drawerOpen = false"
  >
    <form id="supplier-form" class="space-y-4" @submit.prevent="submit">
      <div
        v-if="formError"
        class="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-[12px] leading-relaxed text-danger"
      >
        {{ formError }}
      </div>

      <div>
        <label class="label" for="supplier-name">Nome</label>
        <input
          id="supplier-name"
          v-model="form.name"
          class="control"
          maxlength="150"
          placeholder="Distribuidora ABC"
          required
        />
        <p v-if="errors.name" class="mt-1 text-[11px] text-danger">{{ errors.name }}</p>
      </div>

      <div>
        <label class="label" for="supplier-document">CNPJ</label>
        <input
          id="supplier-document"
          v-model="form.document"
          class="control font-mono"
          maxlength="18"
          placeholder="00.000.000/0000-00"
          required
        />
        <p v-if="errors.document" class="mt-1 text-[11px] text-danger">{{ errors.document }}</p>
        <p class="mt-1 text-[11px] text-faint">Aceita pontuação; o valor é salvo apenas com dígitos.</p>
      </div>

      <div class="grid gap-3 sm:grid-cols-2">
        <div>
          <label class="label" for="supplier-email">E-mail</label>
          <input
            id="supplier-email"
            v-model="form.email"
            class="control"
            type="email"
            maxlength="180"
            placeholder="contato@fornecedor.com"
          />
          <p v-if="errors.email" class="mt-1 text-[11px] text-danger">{{ errors.email }}</p>
        </div>
        <div>
          <label class="label" for="supplier-phone">Telefone</label>
          <input
            id="supplier-phone"
            v-model="form.phone"
            class="control"
            maxlength="30"
            placeholder="(11) 99999-0000"
          />
          <p v-if="errors.phone" class="mt-1 text-[11px] text-danger">{{ errors.phone }}</p>
        </div>
      </div>

      <div>
        <label class="label" for="supplier-address">Endereço</label>
        <input
          id="supplier-address"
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
        <Button type="submit" form="supplier-form" variant="primary" :loading="saving">
          {{ editing ? 'Salvar alterações' : 'Cadastrar fornecedor' }}
        </Button>
      </div>
    </template>
  </Drawer>

  <ConfirmDialog
    :open="Boolean(deactivateTarget)"
    title="Desativar fornecedor"
    :message="`O fornecedor ${deactivateTarget?.name ?? ''} ficará inativo e deixará de aparecer nas entradas. O histórico é preservado.`"
    confirm-label="Desativar"
    :loading="deactivating"
    danger
    @close="deactivateTarget = null"
    @confirm="confirmDeactivate"
  />
</template>
