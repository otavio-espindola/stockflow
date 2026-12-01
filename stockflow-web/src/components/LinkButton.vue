<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, type RouteLocationRaw } from 'vue-router'

type Variant = 'primary' | 'secondary' | 'ghost'

const props = withDefaults(
  defineProps<{ to: RouteLocationRaw; variant?: Variant }>(),
  { variant: 'secondary' },
)

const variants: Record<Variant, string> = {
  primary: 'bg-accent text-white hover:bg-accent-hover',
  secondary:
    'border border-line-strong bg-surface text-ink-soft hover:border-muted/50 hover:bg-raised hover:text-ink',
  ghost: 'text-muted hover:bg-raised hover:text-ink',
}

const classes = computed(() => [
  'inline-flex h-8 shrink-0 items-center justify-center gap-1.5 rounded-md px-3 text-[12.5px] font-medium transition-colors focus:outline-none focus-visible:ring-2 focus-visible:ring-accent/25',
  variants[props.variant],
])
</script>

<template>
  <RouterLink :to="to" :class="classes">
    <slot />
  </RouterLink>
</template>
