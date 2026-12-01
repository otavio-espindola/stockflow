<script setup lang="ts">
withDefaults(defineProps<{ cols: number; rows?: number }>(), { rows: 6 })
</script>

<template>
  <tbody>
    <tr v-for="row in rows" :key="row">
      <td v-for="col in cols" :key="col">
        <div
          class="h-3 animate-pulse rounded bg-line/80"
          :class="col === 1 ? 'w-40' : col === cols ? 'ml-auto w-14' : 'w-20'"
        />
      </td>
    </tr>
  </tbody>
</template>
