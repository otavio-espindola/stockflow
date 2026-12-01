import { defineStore } from 'pinia'
import { reactive, ref } from 'vue'
import { api, apiErrorMessage, downloadCsv } from '../lib/api'
import { toast } from '../lib/toast'
import { endOfDayParam, startOfDayParam } from '../lib/format'
import type {
  AdjustmentPayload,
  EntryPayload,
  ExitPayload,
  Movement,
  MovementType,
  PageResponse,
  TransferPayload,
  TransferResult,
} from '../types/api'

export const useMovementsStore = defineStore('movements', () => {
  const items = ref<Movement[]>([])
  const page = ref(0)
  const size = ref(20)
  const totalElements = ref(0)
  const totalPages = ref(0)
  const loading = ref(false)
  const filters = reactive({
    q: '',
    type: '' as MovementType | '',
    productId: '',
    warehouseId: '',
    from: '',
    to: '',
  })

  function queryParams(): Record<string, unknown> {
    const params: Record<string, unknown> = {}
    if (filters.q.trim()) params.q = filters.q.trim()
    if (filters.type) params.type = filters.type
    if (filters.productId) params.productId = Number(filters.productId)
    if (filters.warehouseId) params.warehouseId = Number(filters.warehouseId)
    if (filters.from) params.from = startOfDayParam(filters.from)
    if (filters.to) params.to = endOfDayParam(filters.to)
    return params
  }

  async function load(): Promise<void> {
    loading.value = true
    try {
      const params = {
        ...queryParams(),
        page: page.value,
        size: size.value,
        sort: 'createdAt,desc',
      }
      const { data } = await api.get<PageResponse<Movement>>('/movements', { params })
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
    filters.type = ''
    filters.productId = ''
    filters.warehouseId = ''
    filters.from = ''
    filters.to = ''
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

  async function createEntry(payload: EntryPayload): Promise<Movement> {
    const { data } = await api.post<Movement>('/movements/entry', payload)
    return data
  }

  async function createExit(payload: ExitPayload): Promise<Movement> {
    const { data } = await api.post<Movement>('/movements/exit', payload)
    return data
  }

  async function createTransfer(payload: TransferPayload): Promise<TransferResult> {
    const { data } = await api.post<TransferResult>('/movements/transfer', payload)
    return data
  }

  async function createAdjustment(payload: AdjustmentPayload): Promise<Movement> {
    const { data } = await api.post<Movement>('/movements/adjustment', payload)
    return data
  }

  async function exportCsv(): Promise<void> {
    await downloadCsv('/reports/movements.csv', queryParams(), 'movimentacoes.csv')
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
    createEntry,
    createExit,
    createTransfer,
    createAdjustment,
    exportCsv,
  }
})
