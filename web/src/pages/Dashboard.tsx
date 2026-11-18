import { useEffect, useState, useCallback, useRef } from 'react'
import { getOrders, getOrderSummary } from '../services/api'
import type { Order, OrderSummary } from '../types/order'
import { Tabs, TabsList, TabsTrigger, TabsContent } from '../components/ui/tabs'
import { Button } from '../components/ui/button'
import { Link } from 'react-router-dom'
import { Card, CardContent, CardHeader, CardTitle } from '../components/ui/card'
import { OrderCard } from '../components/OrderCard'
import { QuickOrderForm } from '../components/QuickOrderForm'
import { Plus, Filter, X, ChevronLeft, ChevronRight } from 'lucide-react'
import { colors } from '../lib/colors'

const STATUS_OPTIONS = [
  { value: '', label: 'Todos los estados' },
  { value: 'PENDING', label: 'Pendiente' },
  { value: 'IN_PROGRESS', label: 'En progreso' },
  { value: 'READY', label: 'Listo' },
  { value: 'DELIVERED', label: 'Entregado' },
  { value: 'CANCELLED', label: 'Cancelado' },
]

const PAGE_SIZE = 20

export function Dashboard() {
  const [orders, setOrders] = useState<Order[]>([])
  const [totalCount, setTotalCount] = useState(0)
  const [currentPage, setCurrentPage] = useState(0)
  const [loading, setLoading] = useState(true)
  const [activeTab, setActiveTab] = useState('today')
  const [summary, setSummary] = useState<OrderSummary | null>(null)
  const [statusFilter, setStatusFilter] = useState('')
  const [dateFrom, setDateFrom] = useState('')
  const [dateTo, setDateTo] = useState('')
  const [showFilters, setShowFilters] = useState(false)
  const refreshCounter = useRef(0)

  // Refs para acceder a valores actuales sin causar re-renders
  const activeTabRef = useRef(activeTab)
  const statusFilterRef = useRef(statusFilter)
  const dateFromRef = useRef(dateFrom)
  const dateToRef = useRef(dateTo)
  const currentPageRef = useRef(currentPage)

  activeTabRef.current = activeTab
  statusFilterRef.current = statusFilter
  dateFromRef.current = dateFrom
  dateToRef.current = dateTo
  currentPageRef.current = currentPage

  const hasFilters = statusFilter || dateFrom || dateTo
  const totalPages = Math.ceil(totalCount / PAGE_SIZE)

  const clearFilters = useCallback(() => {
    setStatusFilter('')
    setDateFrom('')
    setDateTo('')
  }, [])

  // Función de refresh estable que usa refs para acceder a valores actuales
  const refreshAll = useCallback(async (tab?: string, page?: number) => {
    const targetTab = tab ?? activeTabRef.current
    const targetPage = page ?? currentPageRef.current
    refreshCounter.current += 1
    const counter = refreshCounter.current

    const params: Record<string, string> = {}
    if (targetTab === 'today') params.today = 'true'
    else if (targetTab === 'tomorrow') params.tomorrow = 'true'
    else if (targetTab === 'nextDays') params.nextDays = 'true'

    // Apply status and date filters
    if (statusFilterRef.current) params.status = statusFilterRef.current
    if (dateFromRef.current) params.from = dateFromRef.current
    if (dateToRef.current) params.to = dateToRef.current

    // Pagination
    params.page = String(targetPage)
    params.size = String(PAGE_SIZE)

    try {
      const summaryParams: Record<string, string> = {}
      if (params.today) summaryParams.today = params.today
      if (params.tomorrow) summaryParams.tomorrow = params.tomorrow
      if (params.nextDays) summaryParams.nextDays = params.nextDays
      if (params.from) summaryParams.from = params.from
      if (params.to) summaryParams.to = params.to

      const [ordersData, summaryData] = await Promise.all([
        getOrders(Object.keys(params).length > 0 ? params : undefined),
        getOrderSummary(Object.keys(summaryParams).length > 0 ? summaryParams : undefined),
      ])
      console.log('Dashboard data loaded:', {
        tab: targetTab,
        ordersCount: ordersData.content?.length ?? 0,
        ordersTotal: ordersData.totalCount ?? 0,
        summary: summaryData,
        summaryParams,
      })
      if (refreshCounter.current === counter) {
        setOrders(ordersData.content ?? [])
        setTotalCount(ordersData.totalCount ?? 0)
        setSummary(summaryData)
        setLoading(false)
      }
    } catch (err) {
      console.error('Error loading orders:', err)
      if (refreshCounter.current === counter) {
        setOrders([])
        setTotalCount(0)
        setSummary(null)
        setLoading(false)
      }
    }
  }, [])

  const handleQuickOrderCreated = useCallback(() => {
    setCurrentPage(0)
    refreshAll(activeTabRef.current, 0)
  }, [refreshAll])

  // Reset to page 0 when tab or filters change
  useEffect(() => {
    setCurrentPage(0)
  }, [activeTab, statusFilter, dateFrom, dateTo])

  // Refresh when page, tab, or filters change
  useEffect(() => {
    setLoading(true)
    refreshAll(activeTab, currentPage)
  }, [currentPage, activeTab, statusFilter, dateFrom, dateTo, refreshAll])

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
      <div className="grid gap-3 sm:grid-cols-4">
        <Card>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium">Total</CardTitle>
          </CardHeader>
          <CardContent>
            <div className="text-2xl font-bold">{summary?.totalCount ?? 0}</div>
          </CardContent>
        </Card>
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
          <OrderList orders={orders} loading={loading} pendingCount={summary?.pendingCount} onRefresh={(page?: number) => refreshAll('today', page)} currentPage={currentPage} totalPages={totalPages} />
        </TabsContent>
        <TabsContent value="tomorrow">
          <OrderList orders={orders} loading={loading} pendingCount={summary?.pendingCount} onRefresh={(page?: number) => refreshAll('tomorrow', page)} currentPage={currentPage} totalPages={totalPages} />
        </TabsContent>
        <TabsContent value="nextDays">
          <OrderList orders={orders} loading={loading} pendingCount={summary?.pendingCount} onRefresh={(page?: number) => refreshAll('nextDays', page)} currentPage={currentPage} totalPages={totalPages} />
        </TabsContent>
        <TabsContent value="all">
          <OrderList orders={orders} loading={loading} pendingCount={summary?.pendingCount} onRefresh={(page?: number) => refreshAll('all', page)} currentPage={currentPage} totalPages={totalPages} />
        </TabsContent>
      </Tabs>
    </div>
  )
}

function OrderList({ orders, loading, pendingCount, onRefresh, currentPage, totalPages }: {
  orders: Order[]
  loading: boolean
  pendingCount: number | undefined
  onRefresh: (page?: number) => void
  currentPage: number
  totalPages: number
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
      <div className="text-center py-12 text-muted-foreground space-y-1">
        <div>No hay pedidos para este período</div>
        {(pendingCount ?? 0) > 0 && (
          <div className="text-sm">Tenés {pendingCount} pedido(s) pendiente(s) en otros períodos</div>
        )}
      </div>
    )
  }

  return (
    <div>
      <div className="grid gap-3 sm:gap-4">
        {orders.map(order => (
          <OrderCard key={order.id} order={order} onRefresh={onRefresh} />
        ))}
      </div>
      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2 mt-4">
          <Button
            variant="outline"
            size="sm"
            disabled={currentPage === 0}
            onClick={() => onRefresh(currentPage - 1)}
            className="gap-1"
          >
            <ChevronLeft className="h-4 w-4" />
            <span>Anterior</span>
          </Button>
          <span className="text-sm text-muted-foreground">
            {currentPage + 1} / {totalPages}
          </span>
          <Button
            variant="outline"
            size="sm"
            disabled={currentPage >= totalPages - 1}
            onClick={() => onRefresh(currentPage + 1)}
            className="gap-1"
          >
            <span>Siguiente</span>
            <ChevronRight className="h-4 w-4" />
          </Button>
        </div>
      )}
    </div>
  )
}
