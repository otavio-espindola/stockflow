const decimal = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 3 })
const integer = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 0 })
const currency = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

export function qty(value: number | string | null | undefined): string {
  if (value === null || value === undefined || value === '') return '—'
  return decimal.format(Number(value))
}

export function count(value: number | null | undefined): string {
  if (value === null || value === undefined) return '—'
  return integer.format(value)
}

export function money(value: number | string | null | undefined): string {
  if (value === null || value === undefined || value === '') return '—'
  return currency.format(Number(value))
}

export function signed(value: number | string): string {
  const n = Number(value)
  if (!Number.isFinite(n)) return '—'
  return `${n > 0 ? '+' : ''}${decimal.format(n)}`
}

function toDate(value: string | null | undefined): Date | null {
  if (!value) return null
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? null : date
}

export function dateTime(value: string | null | undefined): string {
  const date = toDate(value)
  if (!date) return '—'
  return new Intl.DateTimeFormat('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(date)
}

export function dateShort(value: string | null | undefined): string {
  const date = toDate(value)
  if (!date) return '—'
  return new Intl.DateTimeFormat('pt-BR', {
    day: '2-digit',
    month: '2-digit',
  }).format(date)
}

export function timeShort(value: string | null | undefined): string {
  const date = toDate(value)
  if (!date) return '—'
  return new Intl.DateTimeFormat('pt-BR', {
    hour: '2-digit',
    minute: '2-digit',
  }).format(date)
}

export function initials(name: string | null | undefined): string {
  if (!name) return '?'
  const parts = name.trim().split(/\s+/).slice(0, 2)
  return parts.map((part) => part.charAt(0).toUpperCase()).join('') || '?'
}

export function isoDate(value: Date): string {
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${value.getFullYear()}-${pad(value.getMonth() + 1)}-${pad(value.getDate())}`
}

export function startOfTodayParam(): string {
  return `${isoDate(new Date())}T00:00:00`
}

export function endOfDayParam(value: string): string {
  return `${value}T23:59:59`
}

export function startOfDayParam(value: string): string {
  return `${value}T00:00:00`
}

export function roleLabel(role: string): string {
  return { ADMIN: 'Administrador', OPERATOR: 'Operador', VIEWER: 'Consulta' }[role] ?? role
}

export function unitLabel(unit: string): string {
  return unit
}

export function movementLabel(type: string): string {
  return (
    {
      ENTRY: 'Entrada',
      EXIT: 'Saída',
      TRANSFER_OUT: 'Transf. saída',
      TRANSFER_IN: 'Transf. entrada',
      ADJUSTMENT: 'Ajuste',
    }[type] ?? type
  )
}

export function documentLabel(document: string): string {
  const digits = document.replace(/\D/g, '')
  if (digits.length === 14) {
    return digits.replace(/^(\d{2})(\d{3})(\d{3})(\d{4})(\d{2})$/, '$1.$2.$3/$4-$5')
  }
  return document
}
