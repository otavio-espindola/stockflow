<script setup lang="ts">
withDefaults(defineProps<{ size?: number }>(), { size: 28 })
</script>

<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 32 32"
    fill="none"
    xmlns="http://www.w3.org/2000/svg"
    aria-hidden="true"
  >
    <rect width="32" height="32" rx="7" fill="currentColor" />
    <rect x="8" y="9" width="16" height="4" rx="1.5" fill="white" fill-opacity="0.95" />
    <rect x="8" y="15" width="11" height="4" rx="1.5" fill="white" fill-opacity="0.72" />
    <rect x="8" y="21" width="14" height="4" rx="1.5" fill="white" fill-opacity="0.5" />
  </svg>
</template>
