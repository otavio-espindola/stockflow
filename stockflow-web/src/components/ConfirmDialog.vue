<script setup lang="ts">
import { TriangleAlert } from '@lucide/vue'
import { onBeforeUnmount, watch } from 'vue'
import Button from './Button.vue'

const props = withDefaults(
  defineProps<{
    open: boolean
    title: string
    message: string
    confirmLabel?: string
    loading?: boolean
    danger?: boolean
  }>(),
  { confirmLabel: 'Confirmar', loading: false, danger: false },
)

const emit = defineEmits<{ close: []; confirm: [] }>()

function onKey(event: KeyboardEvent): void {
  if (event.key === 'Escape' && !props.loading) emit('close')
}

watch(
  () => props.open,
  (open) => {
    if (open) window.addEventListener('keydown', onKey)
    else window.removeEventListener('keydown', onKey)
  },
)

onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
</script>

<template>
  <Teleport to="body">
    <Transition name="fade">
      <div
        v-if="open"
        class="fixed inset-0 z-[60] flex items-center justify-center bg-ink/35 p-4"
        @mousedown.self="emit('close')"
      >
        <div
          class="w-full max-w-[420px] rounded-lg border border-line bg-surface shadow-2xl"
          role="dialog"
          aria-modal="true"
          :aria-label="title"
        >
          <div class="flex gap-3 px-5 pt-5">
            <div
              class="flex size-8 shrink-0 items-center justify-center rounded-full"
              :class="danger ? 'bg-danger-soft text-danger' : 'bg-warn-soft text-warn'"
            >
              <TriangleAlert :size="16" />
            </div>
            <div class="min-w-0">
              <h2 class="text-[14px] font-semibold text-ink">{{ title }}</h2>
              <p class="mt-1 text-[12.5px] leading-relaxed text-muted">{{ message }}</p>
            </div>
          </div>
          <div class="mt-5 flex justify-end gap-2 border-t border-line px-5 py-3">
            <Button variant="secondary" :disabled="loading" @click="emit('close')">Cancelar</Button>
            <Button :variant="danger ? 'danger' : 'primary'" :loading="loading" @click="emit('confirm')">
              {{ confirmLabel }}
            </Button>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>
