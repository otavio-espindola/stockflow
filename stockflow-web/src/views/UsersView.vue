<script setup lang="ts">
import { Plus, ShieldCheck, Users } from '@lucide/vue'
import { onMounted, reactive, ref } from 'vue'
import Badge from '../components/Badge.vue'
import Button from '../components/Button.vue'
import Drawer from '../components/Drawer.vue'
import EmptyState from '../components/EmptyState.vue'
import Pagination from '../components/Pagination.vue'
import PageHeader from '../components/PageHeader.vue'
import TableSkeleton from '../components/TableSkeleton.vue'
import { apiErrorMessage, fieldErrors } from '../lib/api'
import { dateTime, initials, roleLabel } from '../lib/format'
import { toast } from '../lib/toast'
import { useUsersStore } from '../stores/users'
import { ROLES, type Role, type UserPayload } from '../types/api'

type Tone = 'neutral' | 'success' | 'warn' | 'danger' | 'info'

const store = useUsersStore()

const drawerOpen = ref(false)
const saving = ref(false)
const errors = ref<Record<string, string>>({})
const formError = ref('')

const form = reactive({
  name: '',
  email: '',
  password: '',
  role: 'VIEWER' as Role,
})

const roleTone: Record<Role, Tone> = {
  ADMIN: 'warn',
  OPERATOR: 'info',
  VIEWER: 'neutral',
}

const roleDescription: Record<Role, string> = {
  ADMIN: 'Administrador — acesso total, incluindo usuários e ativações',
  OPERATOR: 'Operador — cadastros e movimentações',
  VIEWER: 'Consulta — somente leitura e exportações',
}

function openCreate(): void {
  errors.value = {}
  formError.value = ''
  Object.assign(form, { name: '', email: '', password: '', role: 'VIEWER' })
  drawerOpen.value = true
}

async function submit(): Promise<void> {
  errors.value = {}
  formError.value = ''
  saving.value = true
  try {
    const payload: UserPayload = {
      name: form.name.trim(),
      email: form.email.trim().toLowerCase(),
      password: form.password,
      role: form.role,
    }
    await store.create(payload)
    toast.success('Usuário criado.')
    drawerOpen.value = false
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

onMounted(() => {
  void store.load()
})
</script>

<template>
  <PageHeader
    eyebrow="Administração"
    title="Usuários"
    description="Somente administradores gerenciam acessos. O perfil define o que cada pessoa pode executar."
  >
    <template #actions>
      <Button variant="primary" @click="openCreate">
        <Plus :size="14" />
        Novo usuário
      </Button>
    </template>
  </PageHeader>

  <div class="overflow-hidden rounded-lg border border-line bg-surface">
    <div class="flex items-center gap-2.5 border-b border-line bg-raised/60 px-4 py-3">
      <ShieldCheck :size="15" class="text-accent" />
      <p class="text-[12px] text-ink-soft">
        Não há edição de usuários nesta versão. Para trocar um perfil, crie um novo acesso.
      </p>
    </div>

    <div class="overflow-x-auto">
      <table class="tbl">
        <thead>
          <tr>
            <th>Usuário</th>
            <th>Perfil</th>
            <th>Status</th>
            <th>Criado em</th>
          </tr>
        </thead>

        <TableSkeleton v-if="store.loading" :cols="4" />
        <tbody v-else-if="store.items.length">
          <tr v-for="user in store.items" :key="user.id">
            <td>
              <div class="flex items-center gap-2.5">
                <div
                  class="flex size-7 shrink-0 items-center justify-center rounded-md bg-raised text-[10px] font-semibold text-ink-soft"
                >
                  {{ initials(user.name) }}
                </div>
                <div class="min-w-0">
                  <p class="truncate font-medium text-ink">{{ user.name }}</p>
                  <p class="truncate text-[11.5px] text-faint">{{ user.email }}</p>
                </div>
              </div>
            </td>
            <td>
              <Badge :tone="roleTone[user.role]">{{ roleLabel(user.role) }}</Badge>
            </td>
            <td>
              <Badge :tone="user.active ? 'success' : 'neutral'" dot>
                {{ user.active ? 'Ativo' : 'Inativo' }}
              </Badge>
            </td>
            <td class="num whitespace-nowrap text-[11.5px] text-muted">{{ dateTime(user.createdAt) }}</td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr>
            <td colspan="4">
              <EmptyState title="Nenhum usuário encontrado" message="Crie o primeiro acesso da operação.">
                <template #icon>
                  <Users :size="15" />
                </template>
                <template #action>
                  <Button variant="primary" size="sm" @click="openCreate">
                    <Plus :size="13" />
                    Novo usuário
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
    title="Novo usuário"
    subtitle="A senha deve ter entre 8 e 72 caracteres."
    @close="drawerOpen = false"
  >
    <form id="user-form" class="space-y-4" @submit.prevent="submit">
      <div
        v-if="formError"
        class="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-[12px] leading-relaxed text-danger"
      >
        {{ formError }}
      </div>

      <div>
        <label class="label" for="user-name">Nome</label>
        <input
          id="user-name"
          v-model="form.name"
          class="control"
          maxlength="150"
          placeholder="Nome completo"
          required
        />
        <p v-if="errors.name" class="mt-1 text-[11px] text-danger">{{ errors.name }}</p>
      </div>

      <div>
        <label class="label" for="user-email">E-mail</label>
        <input
          id="user-email"
          v-model="form.email"
          class="control"
          type="email"
          maxlength="180"
          autocomplete="off"
          placeholder="pessoa@empresa.com"
          required
        />
        <p v-if="errors.email" class="mt-1 text-[11px] text-danger">{{ errors.email }}</p>
      </div>

      <div>
        <label class="label" for="user-password">Senha inicial</label>
        <input
          id="user-password"
          v-model="form.password"
          class="control"
          type="password"
          minlength="8"
          maxlength="72"
          autocomplete="new-password"
          required
        />
        <p v-if="errors.password" class="mt-1 text-[11px] text-danger">{{ errors.password }}</p>
      </div>

      <div>
        <label class="label" for="user-role">Perfil</label>
        <select id="user-role" v-model="form.role" class="control">
          <option v-for="role in ROLES" :key="role" :value="role">
            {{ roleDescription[role] }}
          </option>
        </select>
        <p v-if="errors.role" class="mt-1 text-[11px] text-danger">{{ errors.role }}</p>
        <p class="mt-1.5 text-[11px] leading-relaxed text-faint">
          O perfil Consulta não vê botões de escrita; as permissões também são validadas pela API.
        </p>
      </div>
    </form>

    <template #footer>
      <div class="flex items-center justify-end gap-2">
        <Button variant="secondary" :disabled="saving" @click="drawerOpen = false">Cancelar</Button>
        <Button type="submit" form="user-form" variant="primary" :loading="saving">
          Criar usuário
        </Button>
      </div>
    </template>
  </Drawer>
</template>
