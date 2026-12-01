export type Role = 'ADMIN' | 'OPERATOR' | 'VIEWER'

export const ROLES: Role[] = ['ADMIN', 'OPERATOR', 'VIEWER']

export const UNITS = ['UN', 'KG', 'G', 'L', 'ML', 'M', 'CM', 'BOX', 'PACK'] as const
export type UnitOfMeasure = (typeof UNITS)[number]

export type MovementType = 'ENTRY' | 'EXIT' | 'TRANSFER_OUT' | 'TRANSFER_IN' | 'ADJUSTMENT'

export const MOVEMENT_TYPES: MovementType[] = [
  'ENTRY',
  'EXIT',
  'TRANSFER_OUT',
  'TRANSFER_IN',
  'ADJUSTMENT',
]

export interface User {
  id: number
  name: string
  email: string
  role: Role
  active: boolean
  createdAt: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: string
  expiresIn: number
  user: User
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  first: boolean
  last: boolean
}

export interface Category {
  id: number
  name: string
  description: string | null
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface Supplier {
  id: number
  name: string
  document: string
  email: string | null
  phone: string | null
  address: string | null
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface Warehouse {
  id: number
  name: string
  code: string
  address: string | null
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface Product {
  id: number
  sku: string
  name: string
  description: string | null
  unit: UnitOfMeasure
  categoryId: number
  categoryName: string
  minStock: number
  lastUnitCost: number
  totalStock: number
  lowStock: boolean
  active: boolean
  createdAt: string
  updatedAt: string
}

export interface Stock {
  id: number
  productId: number
  sku: string
  productName: string
  warehouseId: number
  warehouseCode: string
  warehouseName: string
  quantity: number
  averageCost: number
  totalValue: number
  minStock: number
  lowStock: boolean
  updatedAt: string
}

export interface Movement {
  id: number
  type: MovementType
  transferId: string | null
  productId: number
  sku: string
  productName: string
  warehouseId: number
  warehouseCode: string
  warehouseName: string
  quantity: number
  delta: number
  balanceAfter: number
  unitCost: number
  totalCost: number
  supplierId: number | null
  supplierName: string | null
  reason: string | null
  createdBy: string
  createdAt: string
}

export interface TransferResult {
  transferId: string
  source: Movement
  destination: Movement
}

export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
  errors?: Record<string, string>
}

export interface ProductPayload {
  sku: string
  name: string
  description: string | null
  unit: UnitOfMeasure
  categoryId: number
  minStock: number
  lastUnitCost: number
}

export interface CategoryPayload {
  name: string
  description: string | null
}

export interface SupplierPayload {
  name: string
  document: string
  email: string | null
  phone: string | null
  address: string | null
}

export interface WarehousePayload {
  name: string
  code: string
  address: string | null
}

export interface UserPayload {
  name: string
  email: string
  password: string
  role: Role
}

export interface EntryPayload {
  productId: number
  warehouseId: number
  quantity: number
  unitCost: number | null
  supplierId: number | null
  note: string | null
}

export interface ExitPayload {
  productId: number
  warehouseId: number
  quantity: number
  reason: string
}

export interface TransferPayload {
  productId: number
  sourceWarehouseId: number
  destinationWarehouseId: number
  quantity: number
  note: string | null
}

export interface AdjustmentPayload {
  productId: number
  warehouseId: number
  newQuantity: number
  reason: string
}

export interface AssistantLink {
  label: string
  route: string
}

export interface AssistantResponse {
  answer: string
  links: AssistantLink[]
  tool: string
  aiUsed: boolean
}
