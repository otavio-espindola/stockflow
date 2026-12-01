<script setup lang="ts">
import { ArrowRight, LoaderCircle, Send, Sparkles, Trash } from '@lucide/vue'
import { nextTick, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import Drawer from './Drawer.vue'
import { useAssistantStore } from '../stores/assistant'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ close: [] }>()

const store = useAssistantStore()
const router = useRouter()
const draft = ref('')
const list = ref<HTMLElement | null>(null)

const suggestions = [
  'Quais produtos estão abaixo do estoque mínimo?',
  'Qual é o saldo da Água Mineral 500 ml?',
  'Como registro uma entrada de estoque?',
]

function scrollToEnd(): void {
  void nextTick(() => {
    const element = list.value
    if (!element) return
    const scrollable = element.closest('.overflow-y-auto') as HTMLElement | null
    if (scrollable) scrollable.scrollTop = scrollable.scrollHeight
  })
}

watch(
  () => props.open,
  (open) => {
    if (!open) return
    store.sync()
    scrollToEnd()
  },
)

watch(() => store.messages.length, scrollToEnd)

async function submit(): Promise<void> {
  const question = draft.value
  if (!question.trim() || store.loading) return
  draft.value = ''
  await store.send(question)
}

async function useSuggestion(question: string): Promise<void> {
  draft.value = question
  await submit()
}

function openLink(route: string): void {
  emit('close')
  void router.push(route)
}
</script>

<template>
  <Drawer
    :open="open"
    title="Assistente StockFlow"
    subtitle="Dúvidas de uso e consultas sobre os dados reais do estoque"
    @close="emit('close')"
  >
    <div ref="list" class="min-h-full">
      <div v-if="!store.messages.length" class="rounded-md border border-line bg-raised/50 p-4">
        <div class="flex items-center gap-2 text-ink">
          <Sparkles :size="16" class="text-accent" />
          <p class="text-[13px] font-semibold tracking-tight">Como posso ajudar?</p>
        </div>
        <p class="mt-2 text-[12px] leading-relaxed text-muted">
          Pergunte sobre saldos, produtos abaixo do mínimo, movimentações ou como usar cada tela.
          As respostas usam apenas dados do StockFlow — sem acesso de escrita.
        </p>
        <div class="mt-4 space-y-1.5">
          <button
            v-for="question in suggestions"
            :key="question"
            type="button"
            class="flex w-full items-center justify-between gap-2 rounded border border-line bg-surface px-2.5 py-2 text-left text-[12px] text-ink-soft transition-colors hover:border-accent/40 hover:text-ink"
            @click="useSuggestion(question)"
          >
            <span>{{ question }}</span>
            <ArrowRight :size="12" class="shrink-0 text-faint" />
          </button>
        </div>
      </div>

      <div
        v-for="message in store.messages"
        :key="message.id"
        class="flex"
        :class="message.role === 'user' ? 'justify-end' : 'justify-start'"
      >
        <div
          class="max-w-[92%] rounded-md border px-3 py-2.5 text-[12.5px] leading-relaxed"
          :class="
            message.role === 'user'
              ? 'border-ink bg-ink text-white'
              : message.error
                ? 'border-danger/25 bg-danger-soft text-danger'
                : 'border-line bg-surface text-ink-soft'
          "
        >
          <p class="whitespace-pre-wrap break-words">{{ message.text }}</p>

          <div v-if="message.links.length" class="mt-2 flex flex-wrap gap-1.5">
            <button
              v-for="link in message.links"
              :key="link.route"
              type="button"
              class="inline-flex items-center gap-1 rounded border border-line bg-raised px-2 py-1 text-[11px] font-medium text-accent transition-colors hover:border-accent/40"
              @click="openLink(link.route)"
            >
              {{ link.label }}
              <ArrowRight :size="11" />
            </button>
          </div>

          <p v-if="message.role === 'assistant' && !message.error" class="mt-2 text-[10px] text-faint">
            {{ message.aiUsed ? 'Resposta redigida por IA' : 'Resposta direta dos dados consultados' }}
          </p>
        </div>
      </div>

      <div v-if="store.loading" class="flex justify-start">
        <div class="inline-flex items-center gap-2 rounded-md border border-line bg-surface px-3 py-2 text-[12px] text-muted">
          <LoaderCircle :size="13" class="animate-spin" />
          Consultando o estoque...
        </div>
      </div>
    </div>

    <template #footer>
      <form class="space-y-2" @submit.prevent="submit">
        <div class="flex items-end gap-2">
          <textarea
            v-model="draft"
            rows="2"
            maxlength="500"
            class="control min-h-[60px] resize-none leading-relaxed"
            placeholder="Pergunte sobre o estoque ou como usar o sistema"
            aria-label="Pergunta para o assistente"
            :disabled="store.loading"
            @keydown.enter.exact.prevent="submit"
          />
          <button
            type="submit"
            class="flex size-9 shrink-0 items-center justify-center rounded-md bg-accent text-white transition-colors hover:bg-accent/90 disabled:cursor-not-allowed disabled:opacity-50"
            :disabled="store.loading || !draft.trim()"
            aria-label="Enviar pergunta"
          >
            <Send :size="15" />
          </button>
        </div>
        <div class="flex items-center justify-between gap-3">
          <p class="text-[10px] leading-relaxed text-faint">
            Histórico salvo neste navegador. Não use em máquina compartilhada.
          </p>
          <button
            v-if="store.messages.length"
            type="button"
            class="inline-flex shrink-0 items-center gap-1 rounded px-1.5 py-1 text-[10.5px] text-muted transition-colors hover:bg-raised hover:text-danger"
            @click="store.clear"
          >
            <Trash :size="11" />
            Limpar conversa
          </button>
        </div>
      </form>
    </template>
  </Drawer>
</template>
