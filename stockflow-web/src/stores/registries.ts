import { defineStore } from 'pinia'
import { reactive, ref, type Ref } from 'vue'
import { api, apiErrorMessage } from '../lib/api'
import { toast } from '../lib/toast'
import type { Category, PageResponse, Supplier, Warehouse } from '../types/api'

interface RegistryFilters {
  q: string
  active: string
}

function defineRegistry<T>(id: string, endpoint: string) {
  return defineStore(id, () => {
    const items = ref<T[]>([]) as Ref<T[]>
    const page = ref(0)
    const size = ref(20)
    const totalElements = ref(0)
    const totalPages = ref(0)
    const loading = ref(false)
    const filters = reactive<RegistryFilters>({ q: '', active: '' })

    async function load(): Promise<void> {
      loading.value = true
      try {
        const params: Record<string, unknown> = {
          page: page.value,
          size: size.value,
          sort: 'name,asc',
        }
        if (filters.q.trim()) params.q = filters.q.trim()
        if (filters.active) params.active = filters.active === 'true'

        const { data } = await api.get<PageResponse<T>>(endpoint, { params })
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

    function applyFilters(): void {
      page.value = 0
      void load()
    }

    function clearFilters(): void {
      filters.q = ''
      filters.active = ''
      applyFilters()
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

    async function save(payload: unknown, resourceId: number | null): Promise<T> {
      const { data } = resourceId
        ? await api.put<T>(`${endpoint}/${resourceId}`, payload)
        : await api.post<T>(endpoint, payload)
      return data
    }

    async function deactivate(resourceId: number): Promise<void> {
      await api.delete(`${endpoint}/${resourceId}`)
      await load()
    }

    async function activate(resourceId: number): Promise<void> {
      await api.patch(`${endpoint}/${resourceId}/activate`)
      await load()
    }

    return {
      items,
      page,
      size,
      totalElements,
      totalPages,
      loading,
      filters,
      load,
      applyFilters,
      clearFilters,
      setPage,
      setSize,
      save,
      deactivate,
      activate,
    }
  })
}

export const useCategoriesStore = defineRegistry<Category>('categories', '/categories')
export const useSuppliersStore = defineRegistry<Supplier>('suppliers', '/suppliers')
export const useWarehousesStore = defineRegistry<Warehouse>('warehouses', '/warehouses')
