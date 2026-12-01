import { reactive } from 'vue'

export type ToastKind = 'success' | 'error' | 'info'

export interface ToastItem {
  id: number
  kind: ToastKind
  message: string
}

export const toasts = reactive<ToastItem[]>([])
let sequence = 0

export function dismissToast(id: number): void {
  const index = toasts.findIndex((item) => item.id === id)
  if (index >= 0) toasts.splice(index, 1)
}

function push(kind: ToastKind, message: string): void {
  if (!message) return
  const id = ++sequence
  toasts.push({ id, kind, message })
  window.setTimeout(() => dismissToast(id), kind === 'error' ? 6500 : 3800)
}

export const toast = {
  success: (message: string) => push('success', message),
  error: (message: string) => push('error', message),
  info: (message: string) => push('info', message),
}
