import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import { api, apiErrorMessage } from '../lib/api'
import { toast } from '../lib/toast'
import type { PageResponse, Product, ProductPayload } from '../types/api'

export const useProductsStore = defineStore('products', () => {
  const items = ref<Product[]>([])
  const page = ref(0)
  const size = ref(20)
  const totalElements = ref(0)
  const totalPages = ref(0)
  const loading = ref(false)
  const filters = reactive({
    q: '',
    categoryId: '',
    active: '',
    lowStock: false,
  })

  async function load(): Promise<void> {
    loading.value = true
    try {
      const params: Record<string, unknown> = {
        page: page.value,
        size: size.value,
        sort: 'name,asc',
      }
      if (filters.q.trim()) params.q = filters.q.trim()
      if (filters.categoryId) params.categoryId = Number(filters.categoryId)
      if (filters.active) params.active = filters.active === 'true'
      if (filters.lowStock) params.lowStock = true

      const { data } = await api.get<PageResponse<Product>>('/products', { params })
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
    filters.categoryId = ''
    filters.active = ''
    filters.lowStock = false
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

  async function save(id: number | null, payload: ProductPayload): Promise<Product> {
    const { data } = id
      ? await api.put<Product>(`/products/${id}`, payload)
      : await api.post<Product>('/products', payload)
    return data
  }

  async function deactivate(id: number): Promise<void> {
    await api.delete(`/products/${id}`)
    await load()
  }

  async function activate(id: number): Promise<void> {
    await api.patch(`/products/${id}/activate`)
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
