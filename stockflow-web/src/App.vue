<script setup lang="ts">
import { onBeforeUnmount, onMounted } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import ToastHost from './components/ToastHost.vue'
import { useAuthStore } from './stores/auth'

const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

function onUnauthorized(): void {
  if (!auth.isAuthenticated) return
  auth.logout()
  if (route.name !== 'login') {
    void router.push({ name: 'login', query: { expired: '1' } })
  }
}

onMounted(() => {
  window.addEventListener('stockflow:unauthorized', onUnauthorized)
  if (auth.isAuthenticated) {
    void auth.refreshUser().catch(() => undefined)
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('stockflow:unauthorized', onUnauthorized)
})
</script>

<template>
  <RouterView />
  <ToastHost />
</template>
