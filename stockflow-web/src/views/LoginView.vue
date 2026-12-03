<script setup lang="ts">
import { ArrowRight, Eye, EyeOff, ShieldCheck } from '@lucide/vue'
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BrandMark from '../components/BrandMark.vue'
import Button from '../components/Button.vue'
import { apiErrorMessage } from '../lib/api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const email = ref('admin@stockflow.local')
const password = ref('admin123')
const reveal = ref(false)
const loading = ref(false)
const error = ref('')
const sessionExpired = computed(() => route.query.expired === '1')

async function submit(): Promise<void> {
  error.value = ''
  loading.value = true
  try {
    await auth.login(email.value.trim(), password.value)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/painel'
    await router.replace(redirect)
  } catch (err) {
    error.value = apiErrorMessage(err)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="min-h-screen bg-canvas lg:grid lg:grid-cols-[minmax(0,440px)_1fr]">
    <section class="relative hidden flex-col justify-between bg-[#171714] p-10 text-white lg:flex">
      <div class="flex items-center gap-2.5">
        <BrandMark :size="26" class="text-[#2f8b74]" />
        <div class="leading-tight">
          <p class="text-[14px] font-semibold tracking-tight">StockFlow</p>
          <p class="text-[10px] uppercase tracking-[0.14em] text-white/40">Controle de estoque</p>
        </div>
      </div>

      <div class="max-w-[300px]">
        <p class="font-mono text-[11px] uppercase tracking-[0.14em] text-white/35">Operação</p>
        <h2 class="mt-3 text-[24px] font-semibold leading-[1.2] tracking-[-0.015em]">
          Saldo confiável,<br />histórico completo.
        </h2>
        <p class="mt-3 text-[12.5px] leading-relaxed text-white/55">
          Entradas, saídas, transferências e ajustes em um único razão auditável — com saldo por
          depósito e controle de acesso por perfil.
        </p>

        <ul class="mt-8 space-y-3 text-[12px] text-white/60">
          <li class="flex items-center gap-2.5">
            <span class="h-px w-4 bg-white/25" />
            Estoque nunca negativo
          </li>
          <li class="flex items-center gap-2.5">
            <span class="h-px w-4 bg-white/25" />
            Custo médio ponderado
          </li>
          <li class="flex items-center gap-2.5">
            <span class="h-px w-4 bg-white/25" />
            Trilha de auditoria imutável
          </li>
        </ul>
      </div>

      <div class="flex items-center gap-2 text-[10.5px] uppercase tracking-[0.12em] text-white/35">
        <ShieldCheck :size="13" />
        Acesso protegido por JWT
      </div>
    </section>

    <section class="flex min-h-screen items-center justify-center px-5 py-10 sm:px-8">
      <div class="w-full max-w-[340px]">
        <div class="mb-8 flex items-center gap-2.5 lg:hidden">
          <BrandMark :size="28" class="text-accent" />
          <div class="leading-tight">
            <p class="text-[14px] font-semibold tracking-tight">StockFlow</p>
            <p class="text-[10px] uppercase tracking-[0.12em] text-faint">Controle de estoque</p>
          </div>
        </div>

        <h1 class="text-[20px] font-semibold tracking-tight text-ink">Entrar</h1>
        <p class="mt-1 text-[12.5px] text-muted">Use as credenciais da sua operação.</p>

        <div
          v-if="sessionExpired"
          class="mt-5 rounded-md border border-line bg-raised px-3 py-2.5 text-[12px] text-ink-soft"
        >
          A sessão expirou. Entre novamente para continuar.
        </div>

        <form class="mt-6 space-y-3.5" @submit.prevent="submit">
          <div>
            <label class="label" for="email">E-mail</label>
            <input
              id="email"
              v-model="email"
              class="control"
              type="email"
              autocomplete="username"
              inputmode="email"
              required
              autofocus
            />
          </div>

          <div>
            <label class="label" for="password">Senha</label>
            <div class="relative">
              <input
                id="password"
                v-model="password"
                class="control pr-9"
                :type="reveal ? 'text' : 'password'"
                autocomplete="current-password"
                required
              />
              <button
                type="button"
                class="absolute right-1 top-1/2 -translate-y-1/2 rounded p-1.5 text-faint transition-colors hover:text-ink"
                :aria-label="reveal ? 'Ocultar senha' : 'Mostrar senha'"
                @click="reveal = !reveal"
              >
                <EyeOff v-if="reveal" :size="14" />
                <Eye v-else :size="14" />
              </button>
            </div>
          </div>

          <p
            v-if="error"
            class="rounded-md border border-danger/20 bg-danger-soft px-3 py-2 text-[12px] leading-relaxed text-danger"
          >
            {{ error }}
          </p>

          <Button type="submit" variant="primary" class="w-full" :loading="loading">
            Entrar
            <ArrowRight v-if="!loading" :size="14" />
          </Button>
        </form>

        <p class="mt-7 text-[11px] text-faint">
          A API precisa estar em execução em
          <span class="font-mono">localhost:8080</span>.
        </p>
      </div>
    </section>
  </div>
</template>
