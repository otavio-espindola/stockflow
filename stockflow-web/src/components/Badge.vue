<script setup lang="ts">
import { computed } from 'vue'

type Tone = 'neutral' | 'success' | 'warn' | 'danger' | 'info'

const props = withDefaults(defineProps<{ tone?: Tone; dot?: boolean }>(), {
  tone: 'neutral',
  dot: false,
})

const tones: Record<Tone, string> = {
  neutral: 'bg-[#f0f0eb] text-ink-soft',
  success: 'bg-accent-soft text-accent',
  warn: 'bg-warn-soft text-warn',
  danger: 'bg-danger-soft text-danger',
  info: 'bg-info-soft text-info',
}

const classes = computed(() => tones[props.tone])
</script>

<template>
  <span
    class="inline-flex h-5 items-center gap-1.5 whitespace-nowrap rounded px-1.5 text-[11px] font-medium leading-none"
    :class="classes"
  >
    <span v-if="dot" class="size-1.5 rounded-full bg-current opacity-70" />
    <slot />
  </span>
</template>
