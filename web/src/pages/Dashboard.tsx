import { useEffect, useState, useCallback, useRef } from 'react'
import { getOrders, getOrderSummary } from '../services/api'
import type { Order, OrderSummary } from '../types/order'
import { Tabs, TabsList, TabsTrigger, TabsContent } from '../components/ui/tabs'
import { Button } from '../components/ui/button'
import { Link } from 'react-router-dom'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/card'
import { OrderCard } from '../components/OrderCard'
import { QuickOrderForm } from '../components/QuickOrderForm'
import { Plus, Filter, X } from 'lucide-react'
import { colors } from '../lib/colors'

const STATUS_OPTIONS = [
  { value: '', label: 'Todos los estados' },
  { value: 'PENDING', label: 'Pendiente' },
  { value: 'IN_PROGRESS', label: 'En progreso' },
  { value: 'READY', label: 'Listo' },
  { value: 'DELIVERED', label: 'Entregado' },
  { value: 'CANCELLED', label: 'Cancelado' },
]

export function Dashboard() {
  const [orders, setOrders] = useState<Order[]>([])
  const [loading, setLoading] = useState(true)
  const [activeTab, setActiveTab] = useState('today')
  const [summary, setSummary] = useState<OrderSummary | null>(null)
  const [statusFilter, setStatusFilter] = useState('')
  const [dateFrom, setDateFrom] = useState('')
  const [dateTo, setDateTo] = useState('')
  const [showFilters, setShowFilters] = useState(false)
  const refreshCounter = useRef(0)

  const hasFilters = statusFilter || dateFrom || dateTo

  const clearFilters = useCallback(() => {
    setStatusFilter('')
    setDateFrom('')
    setDateTo('')
  }, [])

  const refreshAll = useCallback(async (tab?: string) => {
    const targetTab = tab ?? activeTab
    refreshCounter.current += 1
    const counter = refreshCounter.current

    const params: Record<string, string> = {}
    if (targetTab === 'today') params.today = 'true'
    else if (targetTab === 'tomorrow') params.tomorrow = 'true'
    else if (targetTab === 'nextDays') params.nextDays = 'true'

    // Apply status and date filters
    if (statusFilter) params.status = statusFilter
    if (dateFrom) params.from = dateFrom
    if (dateTo) params.to = dateTo

    try {
      const [ordersData, summaryData] = await Promise.all([
        getOrders(Object.keys(params).length > 0 ? params : undefined),
        getOrderSummary(),
      ])
      if (refreshCounter.current === counter) {
        setOrders(ordersData)
        setSummary(summaryData)
        setLoading(false)
      }
    } catch {
      if (refreshCounter.current === counter) {
        setLoading(false)
      }
    }
  }, [activeTab, statusFilter, dateFrom, dateTo])

  useEffect(() => {
    setLoading(true)
    refreshAll(activeTab)
  }, [activeTab, refreshAll])

  const handleQuickOrderCreated = useCallback(() => {
    refreshAll()
  }, [refreshAll])

  return (
    <div className="space-y-4">
      {/* Header — title only */}
      <h1 className="text-lg sm:text-xl font-bold text-center">Pedidos</h1>

      {showFilters && (
        <div className="rounded-lg border bg-card p-4 space-y-3">
          <div className="grid gap-3 md:grid-cols-3">
            <div>
              <label className="mb-1 block text-sm font-medium" style={{ color: colors.primary.textLight }}>Estado</label>
              <select
                value={statusFilter}
                onChange={e => setStatusFilter(e.target.value)}
                className="w-full rounded-lg border px-3 py-1.5 text-sm shadow-sm"
                style={{ borderColor: colors.primary.border, color: colors.primary.text, backgroundColor: colors.ui.white }}
              >
                {STATUS_OPTIONS.map(opt => (
                  <option key={opt.value} value={opt.value}>{opt.label}</option>
                ))}
              </select>
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium" style={{ color: colors.primary.textLight }}>Desde</label>
              <input
                type="date"
                value={dateFrom}
                onChange={e => setDateFrom(e.target.value)}
                className="w-full rounded-lg border px-3 py-1.5 text-sm shadow-sm"
                style={{ borderColor: colors.primary.border, color: colors.primary.text }}
              />
            </div>
            <div>
              <label className="mb-1 block text-sm font-medium" style={{ color: colors.primary.textLight }}>Hasta</label>
              <input
                type="date"
                value={dateTo}
                onChange={e => setDateTo(e.target.value)}
                className="w-full rounded-lg border px-3 py-1.5 text-sm shadow-sm"
                style={{ borderColor: colors.primary.border, color: colors.primary.text }}
              />
            </div>
          </div>
        </div>
      )}

      {/* Metrics — grid on all sizes */}
      <div className="grid gap-3 sm:grid-cols-3">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium">Pendientes</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{summary?.pendingCount ?? 0}</div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium">Facturado</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">
              ${(summary?.totalBilled ?? 0).toLocaleString('es-AR', { minimumFractionDigits: 2 })}
            </div>
          </CardContent>
        </Card>
        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium">Saldo</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold" style={{ color: colors.ui.destructive }}>
              ${(summary?.pendingBalance ?? 0).toLocaleString('es-AR', { minimumFractionDigits: 2 })}
            </div>
          </CardContent>
        </Card>
      </div>

      {/* Action bar — filter left, add buttons right */}
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Button
            variant="outline"
            size="sm"
            onClick={() => setShowFilters(!showFilters)}
            className="gap-2 shrink-0"
            style={hasFilters ? { borderColor: colors.primary.DEFAULT, color: colors.primary.DEFAULT } : {}}
          >
            <Filter className="h-4 w-4" />
            {hasFilters && <span className="ml-0.5 rounded-full px-1.5 text-xs text-white" style={{ backgroundColor: colors.primary.DEFAULT }}>!</span>}
          </Button>
          {hasFilters && (
            <Button variant="ghost" size="sm" onClick={clearFilters} className="text-muted-foreground gap-1.5 shrink-0">
              <X className="h-4 w-4" />
              <span className="hidden sm:inline">Limpiar</span>
            </Button>
          )}
        </div>
        <div className="flex gap-2 shrink-0">
          <QuickOrderForm onCreated={handleQuickOrderCreated} />
          <Link to="/orders/new">
            <Button size="sm" className="gap-2">
              <Plus className="h-4 w-4" />
              <span className="hidden sm:inline">Nuevo</span>
            </Button>
          </Link>
        </div>
      </div>

      <Tabs value={activeTab} onValueChange={setActiveTab}>
        <TabsList className="grid w-full grid-cols-4 text-[11px]">
          <TabsTrigger value="today" className="text-[11px]">Hoy</TabsTrigger>
          <TabsTrigger value="tomorrow" className="text-[11px]">Mañana</TabsTrigger>
          <TabsTrigger value="nextDays" className="text-[11px]">7 días</TabsTrigger>
          <TabsTrigger value="all" className="text-[11px]">Todos</TabsTrigger>
        </TabsList>

        <TabsContent value="today">
          <OrderList orders={orders} loading={loading} onRefresh={() => refreshAll('today')} />
        </TabsContent>
        <TabsContent value="tomorrow">
          <OrderList orders={orders} loading={loading} onRefresh={() => refreshAll('tomorrow')} />
        </TabsContent>
        <TabsContent value="nextDays">
          <OrderList orders={orders} loading={loading} onRefresh={() => refreshAll('nextDays')} />
        </TabsContent>
        <TabsContent value="all">
          <OrderList orders={orders} loading={loading} onRefresh={() => refreshAll('all')} />
        </TabsContent>
      </Tabs>
    </div>
  )
}

function OrderList({ orders, loading, onRefresh }: {
  orders: Order[]
  loading: boolean
  onRefresh: () => void
}) {
  if (loading) {
    return (
      <div className="flex justify-center py-12">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-primary" />
      </div>
    )
  }

  if (orders.length === 0) {
    return (
      <div className="text-center py-12 text-muted-foreground">
        No hay pedidos para este período
      </div>
    )
  }

  return (
    <div className="grid gap-3 sm:gap-4">
      {orders.map(order => (
        <OrderCard key={order.id} order={order} onRefresh={onRefresh} />
      ))}
    </div>
  )
}
