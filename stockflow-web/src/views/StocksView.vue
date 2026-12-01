<script setup lang="ts">
import { Download, Search, X } from '@lucide/vue'
import { onMounted, ref } from 'vue'
import Badge from '../components/Badge.vue'
import Button from '../components/Button.vue'
import EmptyState from '../components/EmptyState.vue'
import PageHeader from '../components/PageHeader.vue'
import Pagination from '../components/Pagination.vue'
import TableSkeleton from '../components/TableSkeleton.vue'
import { apiErrorMessage } from '../lib/api'
import { dateTime, money, qty } from '../lib/format'
import { toast } from '../lib/toast'
import { useCatalogStore } from '../stores/catalog'
import { useStocksStore } from '../stores/stocks'

const store = useStocksStore()
const catalog = useCatalogStore()
const exporting = ref(false)

async function exportCsv(): Promise<void> {
  exporting.value = true
  try {
    await store.exportCsv()
  } catch (error) {
    toast.error(apiErrorMessage(error))
  } finally {
    exporting.value = false
  }
}

onMounted(async () => {
  await catalog.ensure()
  await store.load()
})
</script>

<template>
  <PageHeader
    eyebrow="Operação"
    title="Estoques"
    description="Saldo por produto e depósito, com custo médio ponderado e valor total calculados pela API."
  >
    <template #actions>
      <Button variant="secondary" :loading="exporting" @click="exportCsv">
        <Download :size="14" />
        Exportar CSV
      </Button>
    </template>
  </PageHeader>

  <form
    class="flex flex-wrap items-center gap-2 rounded-lg border border-line bg-surface p-2.5"
    @submit.prevent="store.applyFilters()"
  >
    <div class="relative min-w-[200px] flex-1 sm:max-w-[300px]">
      <Search :size="14" class="pointer-events-none absolute left-2.5 top-1/2 -translate-y-1/2 text-faint" />
      <input
        v-model="store.filters.q"
        class="control pl-8 pr-8"
        type="search"
        placeholder="Produto ou SKU"
        aria-label="Buscar saldo"
      />
      <button
        v-if="store.filters.q"
        type="button"
        class="absolute right-1 top-1/2 -translate-y-1/2 rounded p-1.5 text-faint hover:text-ink"
        aria-label="Limpar busca"
        @click="store.filters.q = ''; store.applyFilters()"
      >
        <X :size="13" />
      </button>
    </div>

    <select
      v-model="store.filters.warehouseId"
      class="control w-auto min-w-[180px]"
      aria-label="Depósito"
      @change="store.applyFilters()"
    >
      <option value="">Todos os depósitos</option>
      <option v-for="warehouse in catalog.warehouses" :key="warehouse.id" :value="String(warehouse.id)">
        {{ warehouse.code }} · {{ warehouse.name }}
      </option>
    </select>

    <button
      type="button"
      class="inline-flex h-9 items-center gap-1.5 rounded-md border px-2.5 text-[12px] font-medium transition-colors"
      :class="
        store.filters.lowStock
          ? 'border-warn/30 bg-warn-soft text-warn'
          : 'border-line-strong bg-surface text-muted hover:bg-raised hover:text-ink'
      "
      @click="store.filters.lowStock = !store.filters.lowStock; store.applyFilters()"
    >
      Abaixo do mínimo
    </button>

    <button
      v-if="store.filters.q || store.filters.warehouseId || store.filters.lowStock"
      type="button"
      class="ml-auto text-[11.5px] text-muted transition-colors hover:text-ink"
      @click="store.clearFilters()"
    >
      Limpar filtros
    </button>
  </form>

  <div class="mt-3 overflow-hidden rounded-lg border border-line bg-surface">
    <div class="overflow-x-auto">
      <table class="tbl">
        <thead>
          <tr>
            <th>Produto</th>
            <th>Depósito</th>
            <th class="text-right">Saldo</th>
            <th class="text-right">Custo médio</th>
            <th class="text-right">Valor</th>
            <th>Situação</th>
            <th>Atualizado</th>
          </tr>
        </thead>

        <TableSkeleton v-if="store.loading" :cols="7" />
        <tbody v-else-if="store.items.length">
          <tr v-for="stock in store.items" :key="stock.id">
            <td>
              <p class="font-medium text-ink">{{ stock.productName }}</p>
              <p class="mono text-faint">{{ stock.sku }}</p>
            </td>
            <td>
              <p class="text-ink-soft">{{ stock.warehouseName }}</p>
              <p class="mono text-faint">{{ stock.warehouseCode }}</p>
            </td>
            <td class="text-right">
              <p class="num font-medium" :class="stock.lowStock ? 'text-warn' : 'text-ink'">
                {{ qty(stock.quantity) }}
              </p>
              <p class="num text-[10.5px] text-faint">mín. {{ qty(stock.minStock) }}</p>
            </td>
            <td class="num text-right text-ink-soft">{{ money(stock.averageCost) }}</td>
            <td class="num text-right font-medium text-ink">{{ money(stock.totalValue) }}</td>
            <td>
              <Badge :tone="stock.lowStock ? 'warn' : 'success'" dot>
                {{ stock.lowStock ? 'Abaixo do mínimo' : 'Normal' }}
              </Badge>
            </td>
            <td class="num whitespace-nowrap text-[11.5px] text-muted">{{ dateTime(stock.updatedAt) }}</td>
          </tr>
        </tbody>
        <tbody v-else>
          <tr>
            <td colspan="7">
              <EmptyState
                title="Nenhum saldo para os filtros atuais"
                message="Saldos são criados pelas movimentações de entrada, transferência ou ajuste."
              >
                <template #icon>
                  <Search :size="15" />
                </template>
              </EmptyState>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="border-t border-line">
      <Pagination
        :page="store.page"
        :size="store.size"
        :total-elements="store.totalElements"
        :total-pages="store.totalPages"
        @update:page="store.setPage"
        @update:size="store.setSize"
      />
    </div>
  </div>
</template>
