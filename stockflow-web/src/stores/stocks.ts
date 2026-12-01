import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import { api, apiErrorMessage } from '../lib/api'
import { toast } from '../lib/toast'
import type { PageResponse, Stock } from '../types/api'

export const useStocksStore = defineStore('stocks', () => {
  const items = ref<Stock[]>([])
  const page = ref(0)
  const size = ref(20)
  const totalElements = ref(0)
  const totalPages = ref(0)
  const loading = ref(false)
  const filters = reactive({
    q: '',
    warehouseId: '',
    lowStock: false,
  })

  async function load(): Promise<void> {
    loading.value = true
    try {
      const params: Record<string, unknown> = {
        page: page.value,
        size: size.value,
        sort: 'product.name,asc',
      }
      if (filters.q.trim()) params.q = filters.q.trim()
      if (filters.warehouseId) params.warehouseId = Number(filters.warehouseId)
      if (filters.lowStock) params.lowStock = true

      const { data } = await api.get<PageResponse<Stock>>('/stocks', { params })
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
    filters.warehouseId = ''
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

  async function exportCsv(): Promise<void> {
    const { downloadCsv } = await import('../lib/api')
    const params: Record<string, unknown> = {}
    if (filters.q.trim()) params.q = filters.q.trim()
    if (filters.warehouseId) params.warehouseId = Number(filters.warehouseId)
    if (filters.lowStock) params.lowStock = true
    await downloadCsv('/reports/stock.csv', params, 'estoque.csv')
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
    exportCsv,
  }
})
