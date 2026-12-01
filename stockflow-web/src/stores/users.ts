import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api, apiErrorMessage } from '../lib/api'
import { toast } from '../lib/toast'
import type { PageResponse, User, UserPayload } from '../types/api'

export const useUsersStore = defineStore('users', () => {
  const items = ref<User[]>([])
  const page = ref(0)
  const size = ref(20)
  const totalElements = ref(0)
  const totalPages = ref(0)
  const loading = ref(false)

  async function load(): Promise<void> {
    loading.value = true
    try {
      const { data } = await api.get<PageResponse<User>>('/users', {
        params: { page: page.value, size: size.value, sort: 'name,asc' },
      })
      items.value = data.content
      totalElements.value = data.totalElements
      totalPages.value = data.totalPages
      page.value = data.page
    } catch (error) {
      toast.error(apiErrorMessage(error))
    } finally {
      loading.value = false
    }
  }

  function setPage(value: number): void {
    page.value = value
    void load()
  }

  function setSize(value: number): void {
    size.value = value
    page.value = 0
    void load()
  }

  async function create(payload: UserPayload): Promise<User> {
    const { data } = await api.post<User>('/users', payload)
    return data
  }

  return { items, page, size, totalElements, totalPages, loading, load, setPage, setSize, create }
})
