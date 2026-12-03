import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api } from '../lib/api'
import type { Category, PageResponse, Supplier, Warehouse } from '../types/api'

export const useCatalogStore = defineStore('catalog', () => {
  const categories = ref<Category[]>([])
  const warehouses = ref<Warehouse[]>([])
  const suppliers = ref<Supplier[]>([])
  const loading = ref(false)
  let loaded = false

  async function ensure(force = false): Promise<void> {
    if (loading.value && !force) return
    if (loaded && !force) return
    loading.value = true
    try {
      const params = { size: 500, sort: 'name,asc' }
      const [categoriesPage, warehousesPage, suppliersPage] = await Promise.all([
        api.get<PageResponse<Category>>('/categories', { params }),
        api.get<PageResponse<Warehouse>>('/warehouses', { params }),
        api.get<PageResponse<Supplier>>('/suppliers', { params }),
      ])
      categories.value = categoriesPage.data.content
      warehouses.value = warehousesPage.data.content
      suppliers.value = suppliersPage.data.content
      loaded = true
    } finally {
      loading.value = false
    }
  }

  function refresh(): Promise<void> {
    return ensure(true)
  }

  function categoryName(id: number | null | undefined): string {
    if (id === null || id === undefined) return '—'
    return categories.value.find((item) => item.id === id)?.name ?? `#${id}`
  }

  function warehouseLabel(id: number | null | undefined): string {
    if (id === null || id === undefined) return '—'
    const warehouse = warehouses.value.find((item) => item.id === id)
    return warehouse ? `${warehouse.code} · ${warehouse.name}` : `#${id}`
  }

  return { categories, warehouses, suppliers, loading, ensure, refresh, categoryName, warehouseLabel }
})
