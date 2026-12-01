<script setup lang="ts">
defineProps<{ title: string; message?: string }>()
</script>

<template>
  <div class="flex flex-col items-center justify-center px-6 py-12 text-center">
    <div class="mb-3 flex size-9 items-center justify-center rounded-full border border-line bg-raised text-faint">
      <slot name="icon" />
    </div>
    <p class="text-[13px] font-medium text-ink">{{ title }}</p>
    <p v-if="message" class="mt-1 max-w-sm text-[12px] leading-relaxed text-muted">{{ message }}</p>
    <div v-if="$slots.action" class="mt-4">
      <slot name="action" />
    </div>
  </div>
</template>
