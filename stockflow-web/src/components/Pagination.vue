<script setup lang="ts">
import { ChevronLeft, ChevronRight } from '@lucide/vue'
import { computed } from 'vue'

const props = defineProps<{
  page: number
  size: number
  totalElements: number
  totalPages: number
}>()

const emit = defineEmits<{ 'update:page': [value: number]; 'update:size': [value: number] }>()

const from = computed(() =>
  props.totalElements === 0 ? 0 : props.page * props.size + 1,
)
const to = computed(() => Math.min(props.totalElements, (props.page + 1) * props.size))

const sizes = [20, 50, 100]
</script>

<template>
  <div class="flex flex-col gap-3 px-4 py-3 text-[12px] text-muted sm:flex-row sm:items-center sm:justify-between">
    <p class="num">
      <template v-if="totalElements === 0">Nenhum registro</template>
      <template v-else>{{ from }}–{{ to }} de {{ totalElements }}</template>
    </p>
    <div class="flex items-center gap-2">
      <select
        class="control h-7 w-auto py-0 pl-2 pr-7 text-[12px]"
        :value="size"
        aria-label="Registros por página"
        @change="emit('update:size', Number(($event.target as HTMLSelectElement).value))"
      >
        <option v-for="option in sizes" :key="option" :value="option">{{ option }} / página</option>
      </select>
      <button
        type="button"
        class="inline-flex size-7 items-center justify-center rounded-md border border-line-strong bg-surface text-ink-soft transition-colors hover:bg-raised disabled:cursor-not-allowed disabled:opacity-40"
        :disabled="page <= 0"
        aria-label="Página anterior"
        @click="emit('update:page', page - 1)"
      >
        <ChevronLeft :size="14" />
      </button>
      <button
        type="button"
        class="inline-flex size-7 items-center justify-center rounded-md border border-line-strong bg-surface text-ink-soft transition-colors hover:bg-raised disabled:cursor-not-allowed disabled:opacity-40"
        :disabled="page >= totalPages - 1"
        aria-label="Próxima página"
        @click="emit('update:page', page + 1)"
      >
        <ChevronRight :size="14" />
      </button>
    </div>
  </div>
</template>
