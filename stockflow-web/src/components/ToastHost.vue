<script setup lang="ts">
import { CircleAlert, CircleCheck, Info, X } from '@lucide/vue'
import { dismissToast, toasts, type ToastKind } from '../lib/toast'

const icons: Record<ToastKind, typeof CircleCheck> = {
  success: CircleCheck,
  error: CircleAlert,
  info: Info,
}

const tones: Record<ToastKind, string> = {
  success: 'text-accent',
  error: 'text-danger',
  info: 'text-info',
}
</script>

<template>
  <div class="pointer-events-none fixed bottom-4 right-4 z-[70] flex w-[min(360px,calc(100vw-2rem))] flex-col gap-2">
    <TransitionGroup name="toast">
      <div
        v-for="item in toasts"
        :key="item.id"
        class="pointer-events-auto flex items-start gap-2.5 rounded-lg border border-line bg-surface p-3 shadow-lg"
      >
        <component :is="icons[item.kind]" :size="15" class="mt-0.5 shrink-0" :class="tones[item.kind]" />
        <p class="flex-1 text-[12.5px] leading-relaxed text-ink-soft">{{ item.message }}</p>
        <button
          type="button"
          class="-mr-1 rounded p-1 text-faint transition-colors hover:text-ink"
          aria-label="Fechar aviso"
          @click="dismissToast(item.id)"
        >
          <X :size="13" />
        </button>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: all 180ms ease;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translateY(6px);
}
</style>
