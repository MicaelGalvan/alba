export interface Order {
  id: string
  customerId: string
  customerName: string
  customerPhone: string | null
  title: string
  description: string | null
  deliveryAt: string
  deliveryType: 'NO_DELIVERY' | 'WITH_DELIVERY'
  deliveryAddress: string | null
  totalAmount: number
  depositAmount: number
  balanceAmount: number
  paymentStatus: 'UNPAID' | 'DEPOSIT_PAID' | 'PAID'
  status: 'PENDING' | 'IN_PROGRESS' | 'READY' | 'DELIVERED' | 'CANCELLED'
  productionReminder: boolean
  createdAt: string
  updatedAt: string
}

export interface OrderSummary {
  pendingCount: number
  totalBilled: number
  pendingBalance: number
  totalCount: number
  period: {
    from: string | null
    to: string | null
  }
}

export interface PaginatedOrders {
  content: Order[]
  totalCount: number
  page: number
  size: number
  totalPages: number
}

export interface OrderCalendarEvent {
  id: string
  title: string
  start: string
  end: string
  backgroundColor: string
  extendedProps: {
    status: string
    deliveryType: string
  }
}

export interface CreateOrderRequest {
  customerName: string
  title: string
  description?: string
  deliveryAt: string
  deliveryType: 'NO_DELIVERY' | 'WITH_DELIVERY'
  deliveryAddress?: string
  totalAmount: number
  depositAmount: number
  productionReminder?: boolean
}

export interface UpdateOrderRequest {
  customerName: string
  title: string
  description?: string
  deliveryAt: string
  deliveryType: 'NO_DELIVERY' | 'WITH_DELIVERY'
  deliveryAddress?: string
  totalAmount: number
  depositAmount: number
  productionReminder?: boolean
}

export const orderStatusLabels: Record<string, string> = {
  PENDING: 'Pendiente',
  IN_PROGRESS: 'En preparación',
  READY: 'Listo',
  DELIVERED: 'Entregado',
  CANCELLED: 'Cancelado',
}

export const paymentStatusLabels: Record<string, string> = {
  UNPAID: 'Sin señar',
  DEPOSIT_PAID: 'Señado',
  PAID: 'Pagado',
}

export const orderStatusColors: Record<string, string> = {
  PENDING: 'bg-gray-100 text-gray-800',
  IN_PROGRESS: 'bg-blue-100 text-blue-800',
  READY: 'bg-green-100 text-green-800',
  DELIVERED: 'bg-emerald-100 text-emerald-800',
  CANCELLED: 'bg-red-100 text-red-800',
}

export const paymentStatusColors: Record<string, string> = {
  UNPAID: 'bg-red-100 text-red-800',
  DEPOSIT_PAID: 'bg-yellow-100 text-yellow-800',
  PAID: 'bg-green-100 text-green-800',
}

export interface ClientSuggestion {
  id: string
  name: string
  phone: string | null
  defaultAddress: string | null
  createdAt?: string
}

export interface OrderHistoryItem {
  id: string
  title: string
  description: string | null
  deliveryAt: string
  deliveryType: 'NO_DELIVERY' | 'WITH_DELIVERY'
  totalAmount: number
  status: string
  paymentStatus: string
}

export interface ClientPurchaseHistory {
  clientId: string
  clientName: string
  clientPhone: string | null
  recentOrders: OrderHistoryItem[]
  totalOrders: number
  favoriteProducts: string[]
}

export interface ClientSummary {
  id: string
  name: string
  phone: string | null
  orderCount: number
  totalSpent: number
}
