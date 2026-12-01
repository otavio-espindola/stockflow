<script setup lang="ts">
import { ArrowLeft } from '@lucide/vue'
import LinkButton from '../components/LinkButton.vue'
</script>

<template>
  <div class="flex min-h-[60vh] flex-col items-center justify-center text-center">
    <p class="mono text-[12px] uppercase tracking-[0.14em] text-faint">Erro 404</p>
    <h1 class="mt-2 text-[22px] font-semibold tracking-tight text-ink">Página não encontrada</h1>
    <p class="mt-1.5 max-w-sm text-[12.5px] leading-relaxed text-muted">
      O endereço acessado não existe nesta interface. Volte ao painel para continuar.
    </p>
    <LinkButton to="/painel" variant="primary" class="mt-5">
      <ArrowLeft :size="14" />
      Voltar ao painel
    </LinkButton>
  </div>
</template>
