import { defineStore } from 'pinia'
import { ref } from 'vue'
import { apiErrorMessage, askAssistant } from '../lib/api'
import { useAuthStore } from './auth'
import type { AssistantLink } from '../types/api'

export interface AssistantMessage {
  id: string
  role: 'user' | 'assistant'
  text: string
  links: AssistantLink[]
  aiUsed: boolean
  error: boolean
  createdAt: string
}

const MAX_MESSAGES = 50

function historyKey(email: string): string {
  return `stockflow.assistant.history.${email.toLowerCase()}`
}

function currentKey(): string {
  return historyKey(useAuthStore().user?.email ?? 'anonimo')
}

function newId(): string {
  return `${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
}

function load(key: string): AssistantMessage[] {
  try {
    const raw = localStorage.getItem(key)
    if (!raw) return []
    const parsed = JSON.parse(raw) as AssistantMessage[]
    if (!Array.isArray(parsed)) return []
    return parsed
      .filter((item) => item && typeof item.text === 'string' && (item.role === 'user' || item.role === 'assistant'))
      .slice(-MAX_MESSAGES)
      .map((item) => ({
        id: item.id || newId(),
        role: item.role,
        text: item.text,
        links: Array.isArray(item.links) ? item.links : [],
        aiUsed: Boolean(item.aiUsed),
        error: Boolean(item.error),
        createdAt: item.createdAt || new Date().toISOString(),
      }))
  } catch {
    localStorage.removeItem(key)
    return []
  }
}

export const useAssistantStore = defineStore('assistant', () => {
  const messages = ref<AssistantMessage[]>([])
  const loading = ref(false)
  const loadedKey = ref('')

  function sync(): void {
    const key = currentKey()
    if (key === loadedKey.value) return
    loadedKey.value = key
    messages.value = load(key)
  }

  function persist(): void {
    try {
      localStorage.setItem(currentKey(), JSON.stringify(messages.value.slice(-MAX_MESSAGES)))
    } catch {
      // Histórico é conveniência; falha de armazenamento não impede a conversa atual.
    }
  }

  async function send(question: string): Promise<void> {
    const text = question.trim()
    if (!text || loading.value) return

    const now = new Date().toISOString()
    messages.value = [
      ...messages.value,
      { id: newId(), role: 'user' as const, text, links: [], aiUsed: false, error: false, createdAt: now },
    ].slice(-MAX_MESSAGES)
    loading.value = true

    try {
      const response = await askAssistant(text)
      messages.value = [
        ...messages.value,
        {
          id: newId(),
          role: 'assistant' as const,
          text: response.answer,
          links: response.links ?? [],
          aiUsed: response.aiUsed,
          error: false,
          createdAt: new Date().toISOString(),
        },
      ].slice(-MAX_MESSAGES)
    } catch (error) {
      messages.value = [
        ...messages.value,
        {
          id: newId(),
          role: 'assistant' as const,
          text: apiErrorMessage(error),
          links: [],
          aiUsed: false,
          error: true,
          createdAt: new Date().toISOString(),
        },
      ].slice(-MAX_MESSAGES)
    } finally {
      loading.value = false
      persist()
    }
  }

  function clear(): void {
    messages.value = []
    localStorage.removeItem(currentKey())
  }

  return { messages, loading, sync, send, clear }
})
