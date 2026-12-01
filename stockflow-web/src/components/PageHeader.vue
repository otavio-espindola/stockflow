<script setup lang="ts">
defineProps<{
  title: string
  description?: string
  eyebrow?: string
}>()
</script>

<template>
  <div class="mb-5 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
    <div class="min-w-0">
      <p v-if="eyebrow" class="mb-1 text-[10.5px] font-medium uppercase tracking-[0.12em] text-faint">
        {{ eyebrow }}
      </p>
      <h1 class="text-[20px] font-semibold leading-tight tracking-[-0.01em] text-ink">
        {{ title }}
      </h1>
      <p v-if="description" class="mt-1 max-w-2xl text-[12.5px] leading-relaxed text-muted">
        {{ description }}
      </p>
    </div>
    <div v-if="$slots.actions" class="flex flex-wrap items-center gap-2">
      <slot name="actions" />
    </div>
  </div>
</template>
