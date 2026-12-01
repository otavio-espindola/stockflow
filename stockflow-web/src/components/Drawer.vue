<script setup lang="ts">
import { X } from '@lucide/vue'
import { onBeforeUnmount, watch } from 'vue'

const props = withDefaults(
  defineProps<{ open: boolean; title: string; subtitle?: string; wide?: boolean }>(),
  { wide: false },
)
const emit = defineEmits<{ close: [] }>()

function onKey(event: KeyboardEvent): void {
  if (event.key === 'Escape') emit('close')
}

watch(
  () => props.open,
  (open) => {
    document.body.style.overflow = open ? 'hidden' : ''
    if (open) window.addEventListener('keydown', onKey)
    else window.removeEventListener('keydown', onKey)
  },
)

onBeforeUnmount(() => {
  document.body.style.overflow = ''
  window.removeEventListener('keydown', onKey)
})
</script>

<template>
  <Teleport to="body">
    <Transition name="fade">
      <div v-if="open" class="fixed inset-0 z-50 bg-ink/30" @mousedown.self="emit('close')">
        <Transition name="drawer" appear>
          <aside
            v-if="open"
            class="absolute inset-y-0 right-0 flex w-full flex-col border-l border-line bg-surface shadow-2xl"
            :class="wide ? 'max-w-[620px]' : 'max-w-[460px]'"
            role="dialog"
            aria-modal="true"
          >
            <header class="flex items-start justify-between gap-4 border-b border-line px-5 py-4">
              <div class="min-w-0">
                <h2 class="text-[15px] font-semibold tracking-tight text-ink">{{ title }}</h2>
                <p v-if="subtitle" class="mt-0.5 text-[12px] text-muted">{{ subtitle }}</p>
              </div>
              <button
                type="button"
                class="-mr-1 -mt-0.5 rounded p-1.5 text-muted transition-colors hover:bg-raised hover:text-ink"
                aria-label="Fechar"
                @click="emit('close')"
              >
                <X :size="16" />
              </button>
            </header>

            <div class="flex-1 overflow-y-auto px-5 py-5">
              <slot />
            </div>

            <footer v-if="$slots.footer" class="border-t border-line bg-raised/60 px-5 py-3">
              <slot name="footer" />
            </footer>
          </aside>
        </Transition>
      </div>
    </Transition>
  </Teleport>
</template>
