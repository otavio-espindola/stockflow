import axios, { AxiosError } from 'axios'
import type { AssistantResponse, ProblemDetail } from '../types/api'

export const TOKEN_KEY = 'stockflow.token'
export const USER_KEY = 'stockflow.user'

export const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api/v1',
  headers: { Accept: 'application/json' },
})

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error: AxiosError<ProblemDetail>) => {
    const url = error.config?.url ?? ''
    if (error.response?.status === 401 && !url.includes('/auth/login')) {
      window.dispatchEvent(new Event('stockflow:unauthorized'))
    }
    return Promise.reject(error)
  },
)

export function problemOf(error: unknown): ProblemDetail | null {
  if (axios.isAxiosError<ProblemDetail>(error)) {
    return error.response?.data ?? null
  }
  return null
}

export function apiErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error)) {
    const problem = error.response?.data as ProblemDetail | undefined
    if (problem?.detail) return problem.detail
    if (problem?.errors) {
      const messages = Object.values(problem.errors).filter(Boolean)
      if (messages.length) return messages.join(' ')
    }
    if (problem?.title) return problem.title
    if (error.code === 'ERR_NETWORK') {
      return 'Não foi possível conectar à API. Verifique se o backend está em execução.'
    }
    if (error.response?.status === 403) {
      return 'Seu perfil não tem permissão para esta operação.'
    }
  }
  if (error instanceof Error && error.message) return error.message
  return 'Ocorreu um erro inesperado.'
}

export function fieldErrors(error: unknown): Record<string, string> {
  const problem = problemOf(error)
  return problem?.errors ?? {}
}

export async function askAssistant(question: string): Promise<AssistantResponse> {
  const { data } = await api.post<AssistantResponse>('/assistant/chat', { question })
  return data
}

export async function downloadCsv(
  path: string,
  params: Record<string, unknown>,
  fallbackName: string,
): Promise<void> {
  const response = await api.get(path, {
    params,
    responseType: 'blob',
    headers: { Accept: 'text/csv' },
  })
  const disposition = response.headers['content-disposition'] as string | undefined
  let filename = fallbackName
  if (disposition) {
    const match = /filename\*?=(?:UTF-8''|")?([^";]+)/i.exec(disposition)
    if (match?.[1]) filename = decodeURIComponent(match[1].replace(/"/g, ''))
  }
  const url = URL.createObjectURL(response.data as Blob)
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename
  document.body.appendChild(anchor)
  anchor.click()
  anchor.remove()
  URL.revokeObjectURL(url)
}
