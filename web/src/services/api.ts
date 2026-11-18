import axios from 'axios'
import type { Order, OrderSummary, OrderCalendarEvent, ClientSuggestion, PaginatedOrders, ClientPurchaseHistory, ClientSummary, CreateOrderRequest, UpdateOrderRequest } from '../types/order'

export interface LinkedCalendar {
  id: string
  calendarId: string
  calendarName: string
  userId: string
  createdAt: string
}

const TOKEN_KEY = 'alba_jwt_token'

const api = axios.create({
  baseURL: '/api',
  headers: {
    'Content-Type': 'application/json',
  },
})

// Request interceptor to add JWT token to every request
// Use X-Alba-Token header because Vercel rewrites strip the Authorization header
api.interceptors.request.use(config => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers['X-Alba-Token'] = token
  }
  return config
})

// Response interceptor for global error handling
api.interceptors.response.use(
  response => response,
  error => {
    // If the response is HTML (not JSON), it means we got redirected to login page
    if (error.response?.data && typeof error.response?.data === 'string' && error.response.data.includes('<!DOCTYPE')) {
      // Not authenticated - redirect to login
      window.location.href = '/login'
      return Promise.reject(new Error('Not authenticated'))
    } else if (error.response?.status === 401) {
      // Redirect to login on unauthorized
      window.location.href = '/login'
    } else if (error.response?.status === 403) {
      console.error('Forbidden access:', error.config?.url)
    } else if (error.response?.status === 500) {
      console.error('Server error:', error.config?.url)
    }
    return Promise.reject(error)
  }
)

// Orders
export const getOrders = (params?: Record<string, string>) =>
  api.get<PaginatedOrders>('/orders', { params }).then(r => r.data)

export const getOrderSummary = (params?: Record<string, string>) =>
  api.get<OrderSummary>('/orders/summary', { params }).then(r => r.data)

export const getCalendarEvents = (params?: Record<string, string>) =>
  api.get<OrderCalendarEvent[]>('/orders/calendar', { params }).then(r => r.data)

export const createOrder = (data: CreateOrderRequest) =>
  api.post<Order>('/orders', data).then(r => r.data)

export const createQuickOrder = (data: Partial<CreateOrderRequest> & { title?: string }) =>
  api.post<Order>('/orders/quick', data).then(r => r.data)

export const updateOrder = (id: string, data: UpdateOrderRequest) =>
  api.put<Order>(`/orders/${id}`, data).then(r => r.data)

export const patchOrderStatus = (id: string, status: string) =>
  api.patch<Order>(`/orders/${id}/status`, { status }).then(r => r.data)

export const patchPaymentStatus = (id: string, paymentStatus: string) =>
  api.patch<Order>(`/orders/${id}/payment`, { paymentStatus }).then(r => r.data)

export const cancelOrder = (id: string) =>
  api.patch<Order>(`/orders/${id}/cancel`).then(r => r.data)

export const deleteOrder = (id: string) =>
  api.delete(`/orders/${id}`)

export const getOrder = (id: string) =>
  api.get<Order>(`/orders/${id}`).then(r => r.data)

// Auth
export const getMe = () =>
  api.get('/me').then(r => r.data)

// Calendars
export const getCalendars = () =>
  api.get<LinkedCalendar[]>('/calendars').then(r => r.data)

export const linkCalendar = () =>
  api.post('/calendars/link').then(r => r.data)

export const unlinkCalendar = (id: string) =>
  api.delete(`/calendars/${id}`).then(r => r.data)

// Clients
export const searchClients = (query: string) =>
  api.get<ClientSuggestion[]>('/clients', { params: { q: query } }).then(r => r.data)

export const getClients = () =>
  api.get<ClientSuggestion[]>('/clients').then(r => r.data)

export const createClient = (data: { name: string; phone?: string; defaultAddress?: string }) =>
  api.post<ClientSuggestion>('/clients', data).then(r => r.data)

export const updateClient = (id: string, data: { name: string; phone?: string; defaultAddress?: string }) =>
  api.put<ClientSuggestion>(`/clients/${id}`, data).then(r => r.data)

export const deleteClient = (id: string) =>
  api.delete(`/clients/${id}`)

export const getClientPurchaseHistory = (clientId: string) =>
  api.get<ClientPurchaseHistory>(`/clients/${clientId}/purchase-history`).then(r => r.data)

export const getClientSummary = () =>
  api.get<ClientSummary[]>('/clients/summary').then(r => r.data)

export default api
