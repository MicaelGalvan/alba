import { useState, useEffect, useCallback } from 'react'
import {
  getClients,
  createClient,
  updateClient,
  deleteClient,
  getClientPurchaseHistory,
} from '../services/api'
import type { ClientSuggestion, ClientPurchaseHistory } from '../types/order'
import { colors } from '../lib/colors'
import { Link } from 'react-router-dom'
import {
  Plus,
  Pencil,
  Trash2,
  X,
  Phone,
  MapPin,
  Package,
  Calendar,
  ChevronLeft,
  ChevronRight,
  Search,
  Star,
  TrendingUp,
} from 'lucide-react'

const PAGE_SIZE = 10

export function Clients() {
  const [clients, setClients] = useState<ClientSuggestion[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [searchQuery, setSearchQuery] = useState('')

  // Form state
  const [showForm, setShowForm] = useState(false)
  const [editingClient, setEditingClient] = useState<ClientSuggestion | null>(null)
  const [formName, setFormName] = useState('')
  const [formPhone, setFormPhone] = useState('')
  const [formAddress, setFormAddress] = useState('')

  // Purchase history modal
  const [selectedHistory, setSelectedHistory] = useState<ClientPurchaseHistory | null>(null)
  const [historyLoading, setHistoryLoading] = useState(false)

  // Pagination
  const [currentPage, setCurrentPage] = useState(0)

  const loadClients = useCallback(async () => {
    setLoading(true)
    try {
      const data = await getClients()
      setClients(data)
      setError(null)
    } catch {
      setError('No se pudieron cargar los clientes')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadClients()
  }, [loadClients])

  const filteredClients = clients.filter(client => {
    if (!searchQuery.trim()) return true
    const q = searchQuery.toLowerCase()
    return (
      client.name.toLowerCase().includes(q) ||
      (client.phone && client.phone.includes(q))
    )
  })

  const totalPages = Math.ceil(filteredClients.length / PAGE_SIZE)
  const paginatedClients = filteredClients.slice(
    currentPage * PAGE_SIZE,
    (currentPage + 1) * PAGE_SIZE
  )

  const resetForm = () => {
    setShowForm(false)
    setEditingClient(null)
    setFormName('')
    setFormPhone('')
    setFormAddress('')
  }

  const openEditForm = (client: ClientSuggestion) => {
    setEditingClient(client)
    setFormName(client.name)
    setFormPhone(client.phone ?? '')
    setFormAddress(client.defaultAddress ?? '')
    setShowForm(true)
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setError(null)
    try {
      if (editingClient) {
        await updateClient(editingClient.id, {
          name: formName.trim(),
          phone: formPhone.trim() || undefined,
          defaultAddress: formAddress.trim() || undefined,
        })
      } else {
        await createClient({
          name: formName.trim(),
          phone: formPhone.trim() || undefined,
          defaultAddress: formAddress.trim() || undefined,
        })
      }
      resetForm()
      await loadClients()
    } catch (err: any) {
      setError(err.response?.data?.error || 'Error al guardar el cliente')
    }
  }

  const handleDelete = async (id: string) => {
    if (!window.confirm('¿Estás seguro de eliminar este cliente?')) return
    try {
      await deleteClient(id)
      await loadClients()
    } catch (err: any) {
      setError(err.response?.data?.error || 'Error al eliminar el cliente')
    }
  }

  const loadPurchaseHistory = async (clientId: string) => {
    setHistoryLoading(true)
    try {
      const history = await getClientPurchaseHistory(clientId)
      setSelectedHistory(history)
    } catch {
      setError('No se pudo cargar el historial de compras')
    } finally {
      setHistoryLoading(false)
    }
  }

  const formatDateTime = (dateStr: string) => {
    try {
      const d = new Date(dateStr)
      return d.toLocaleDateString('es-AR', {
        day: '2-digit',
        month: 'short',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
      })
    } catch {
      return dateStr
    }
  }

  const formatCurrency = (amount: number) => {
    return `$${amount.toFixed(2)}`
  }

  const statusLabel = (status: string) => {
    const labels: Record<string, string> = {
      PENDING: 'Pendiente',
      IN_PROGRESS: 'En preparación',
      READY: 'Listo',
      DELIVERED: 'Entregado',
      CANCELLED: 'Cancelado',
    }
    return labels[status] ?? status
  }

  const statusColor = (status: string) => {
    const colors: Record<string, string> = {
      PENDING: 'bg-yellow-100 text-yellow-800',
      IN_PROGRESS: 'bg-blue-100 text-blue-800',
      READY: 'bg-green-100 text-green-800',
      DELIVERED: 'bg-emerald-100 text-emerald-800',
      CANCELLED: 'bg-red-100 text-red-800',
    }
    return colors[status] ?? 'bg-gray-100 text-gray-800'
  }

  return (
    <div className="min-h-screen" style={{ backgroundColor: colors.primary.bg }}>
      <header style={{ backgroundColor: colors.ui.white }} className="shadow">
        <div className="px-4 py-3 sm:py-4">
          <div className="flex items-center justify-between">
            <h1 className="text-xl font-bold" style={{ color: colors.primary.text }}>
              Clientes
            </h1>
            <div className="flex items-center gap-2">
              <Link
                to="/clients/ranking"
                className="flex items-center gap-1.5 px-3 py-2 rounded-lg text-sm font-medium"
                style={{ color: colors.primary.DEFAULT, border: `1px solid ${colors.primary.border}` }}
              >
                <TrendingUp className="h-4 w-4" />
                <span className="hidden sm:inline">Ranking</span>
              </Link>
              <button
                onClick={() => {
                  resetForm()
                  setShowForm(true)
                }}
                className="flex items-center gap-2 px-3 py-2 rounded-lg text-sm text-white"
                style={{ backgroundColor: colors.primary.DEFAULT }}
                onMouseEnter={e => (e.currentTarget.style.backgroundColor = colors.primary.dark)}
                onMouseLeave={e => (e.currentTarget.style.backgroundColor = colors.primary.DEFAULT)}
              >
                <Plus className="h-4 w-4" />
                <span className="hidden sm:inline">Nuevo Cliente</span>
              </button>
            </div>
          </div>
        </div>
      </header>

      <main className="px-4 py-4 sm:py-6 pb-24 sm:pb-6 max-w-4xl mx-auto">
        {/* Search */}
        <div className="mb-4 relative">
          <Search
            className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4"
            style={{ color: colors.primary.textMuted }}
          />
          <input
            type="text"
            value={searchQuery}
            onChange={e => {
              setSearchQuery(e.target.value)
              setCurrentPage(0)
            }}
            placeholder="Buscar por nombre o teléfono..."
            className="w-full border rounded-lg pl-10 pr-4 py-2 text-sm"
            style={{
              borderColor: colors.primary.border,
              color: colors.primary.text,
              backgroundColor: colors.ui.white,
            }}
          />
        </div>

        {error && (
          <div
            className="mb-4 p-3 rounded-lg text-sm"
            style={{ backgroundColor: colors.ui.destructiveBg, color: colors.ui.destructive }}
          >
            {error}
          </div>
        )}

        {/* Form Modal */}
        {showForm && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50">
            <div
              className="w-full max-w-md rounded-lg shadow-xl p-6"
              style={{ backgroundColor: colors.ui.white }}
            >
              <div className="flex items-center justify-between mb-4">
                <h2 className="text-lg font-bold" style={{ color: colors.primary.text }}>
                  {editingClient ? 'Editar Cliente' : 'Nuevo Cliente'}
                </h2>
                <button
                  onClick={resetForm}
                  className="p-1 rounded"
                  style={{ color: colors.primary.textMuted }}
                >
                  <X className="h-5 w-5" />
                </button>
              </div>
              <form onSubmit={handleSubmit} className="space-y-4">
                <div>
                  <label
                    className="block text-sm font-medium mb-1"
                    style={{ color: colors.primary.textLight }}
                  >
                    Nombre *
                  </label>
                  <input
                    type="text"
                    required
                    value={formName}
                    onChange={e => setFormName(e.target.value)}
                    className="w-full border rounded-lg px-3 py-2 text-sm"
                    style={{
                      borderColor: colors.primary.border,
                      color: colors.primary.text,
                    }}
                    placeholder="Ej: María García"
                  />
                </div>
                <div>
                  <label
                    className="block text-sm font-medium mb-1"
                    style={{ color: colors.primary.textLight }}
                  >
                    Teléfono
                  </label>
                  <input
                    type="tel"
                    value={formPhone}
                    onChange={e => setFormPhone(e.target.value)}
                    className="w-full border rounded-lg px-3 py-2 text-sm"
                    style={{
                      borderColor: colors.primary.border,
                      color: colors.primary.text,
                    }}
                    placeholder="Ej: 11 1234-5678"
                  />
                </div>
                <div>
                  <label
                    className="block text-sm font-medium mb-1"
                    style={{ color: colors.primary.textLight }}
                  >
                    Dirección
                  </label>
                  <input
                    type="text"
                    value={formAddress}
                    onChange={e => setFormAddress(e.target.value)}
                    className="w-full border rounded-lg px-3 py-2 text-sm"
                    style={{
                      borderColor: colors.primary.border,
                      color: colors.primary.text,
                    }}
                    placeholder="Ej: Av. San Martín 1234"
                  />
                </div>
                <div className="flex gap-3 pt-2">
                  <button
                    type="submit"
                    className="flex-1 text-white px-4 py-2.5 rounded-lg text-sm font-medium"
                    style={{ backgroundColor: colors.primary.DEFAULT }}
                  >
                    {editingClient ? 'Guardar' : 'Crear'}
                  </button>
                  <button
                    type="button"
                    onClick={resetForm}
                    className="px-4 py-2.5 rounded-lg text-sm font-medium"
                    style={{
                      backgroundColor: colors.primary.bgDark,
                      color: colors.primary.text,
                    }}
                  >
                    Cancelar
                  </button>
                </div>
              </form>
            </div>
          </div>
        )}

        {/* Purchase History Modal */}
        {selectedHistory && (
          <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50">
            <div
              className="w-full max-w-lg rounded-lg shadow-xl max-h-[80vh] overflow-y-auto"
              style={{ backgroundColor: colors.ui.white }}
            >
              <div className="sticky top-0 p-4 border-b flex items-center justify-between" style={{ backgroundColor: colors.ui.white, borderColor: colors.primary.border }}>
                <h2 className="text-lg font-bold" style={{ color: colors.primary.text }}>
                  Historial de Compras
                </h2>
                <button
                  onClick={() => setSelectedHistory(null)}
                  className="p-1 rounded"
                  style={{ color: colors.primary.textMuted }}
                >
                  <X className="h-5 w-5" />
                </button>
              </div>
              <div className="p-4 space-y-4">
                {/* Client info */}
                <div className="flex items-center gap-3 p-3 rounded-lg" style={{ backgroundColor: colors.primary.bg }}>
                  <div className="w-10 h-10 rounded-full flex items-center justify-center text-white font-bold text-lg" style={{ backgroundColor: colors.primary.DEFAULT }}>
                    {selectedHistory.clientName.charAt(0).toUpperCase()}
                  </div>
                  <div>
                    <p className="font-semibold" style={{ color: colors.primary.text }}>
                      {selectedHistory.clientName}
                    </p>
                    {selectedHistory.clientPhone && (
                      <p className="text-sm" style={{ color: colors.primary.textMuted }}>
                        {selectedHistory.clientPhone}
                      </p>
                    )}
                    <p className="text-xs" style={{ color: colors.primary.textMuted }}>
                      {selectedHistory.totalOrders} pedido{selectedHistory.totalOrders !== 1 ? 's' : ''}
                    </p>
                  </div>
                </div>

                {/* Favorite products */}
                {selectedHistory.favoriteProducts?.length > 0 && (
                  <div>
                    <h3 className="text-sm font-semibold mb-2 flex items-center gap-1" style={{ color: colors.primary.text }}>
                      <Star className="h-4 w-4" style={{ color: '#f59e0b' }} />
                      Productos favoritos
                    </h3>
                    <div className="flex flex-wrap gap-2">
                      {selectedHistory.favoriteProducts?.map((product, i) => (
                        <span
                          key={i}
                          className="px-3 py-1 rounded-full text-xs font-medium"
                          style={{
                            backgroundColor: colors.primary.bg,
                            color: colors.primary.DEFAULT,
                            border: `1px solid ${colors.primary.border}`,
                          }}
                        >
                          {product}
                        </span>
                      ))}
                    </div>
                  </div>
                )}

                {/* Recent orders */}
                <div>
                  <h3 className="text-sm font-semibold mb-2" style={{ color: colors.primary.text }}>
                    Pedidos recientes
                  </h3>
                  {selectedHistory.recentOrders?.length === 0 ? (
                    <p className="text-sm text-center py-4" style={{ color: colors.primary.textMuted }}>
                      Aún no hay pedidos
                    </p>
                  ) : (
                    <div className="space-y-2">
                      {selectedHistory.recentOrders?.map(order => (
                        <div
                          key={order.id}
                          className="p-3 rounded-lg border"
                          style={{ borderColor: colors.primary.border }}
                        >
                          <div className="flex items-start justify-between">
                            <div className="flex-1">
                              <p className="font-medium text-sm" style={{ color: colors.primary.text }}>
                                {order.title}
                              </p>
                              {order.description && (
                                <p className="text-xs mt-0.5" style={{ color: colors.primary.textMuted }}>
                                  {order.description}
                                </p>
                              )}
                              <div className="flex items-center gap-3 mt-1 text-xs" style={{ color: colors.primary.textMuted }}>
                                <span className="flex items-center gap-1">
                                  <Calendar className="h-3 w-3" />
                                  {formatDateTime(order.deliveryAt)}
                                </span>
                                <span className="flex items-center gap-1">
                                  <Package className="h-3 w-3" />
                                  {formatCurrency(order.totalAmount)}
                                </span>
                              </div>
                            </div>
                            <span
                              className={`px-2 py-0.5 rounded-full text-xs font-medium ml-2 ${statusColor(order.status)}`}
                            >
                              {statusLabel(order.status)}
                            </span>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        )}

        {/* Loading */}
        {loading ? (
          <div className="text-center py-12" style={{ color: colors.primary.textMuted }}>
            Cargando clientes...
          </div>
        ) : (
          <>
            {/* Clients list */}
            {paginatedClients.length === 0 ? (
              <div
                className="text-center py-12 rounded-lg"
                style={{ color: colors.primary.textMuted }}
              >
                {searchQuery
                  ? 'No se encontraron clientes con esa búsqueda'
                  : 'No hay clientes aún. Creá el primero.'}
              </div>
            ) : (
              <div className="space-y-2">
                {paginatedClients.map(client => (
                  <div
                    key={client.id}
                    className="p-3 sm:p-4 rounded-lg border"
                    style={{
                      backgroundColor: colors.ui.white,
                      borderColor: colors.primary.border,
                    }}
                  >
                    <div className="flex items-start gap-3">
                      <div
                        className="w-10 h-10 rounded-full flex items-center justify-center text-white font-bold shrink-0"
                        style={{ backgroundColor: colors.primary.DEFAULT }}
                      >
                        {client.name.charAt(0).toUpperCase()}
                      </div>
                      <div className="flex-1 min-w-0">
                        <p className="font-semibold" style={{ color: colors.primary.text }}>
                          {client.name}
                        </p>
                        <div className="flex flex-wrap items-center gap-3 mt-1 text-sm" style={{ color: colors.primary.textMuted }}>
                          {client.phone && (
                            <span className="flex items-center gap-1">
                              <Phone className="h-3 w-3" />
                              {client.phone}
                            </span>
                          )}
                          {client.defaultAddress && (
                            <span className="flex items-center gap-1">
                              <MapPin className="h-3 w-3" />
                              {client.defaultAddress}
                            </span>
                          )}
                        </div>
                      </div>
                      <div className="flex items-center gap-1 shrink-0">
                        <button
                          onClick={() => loadPurchaseHistory(client.id)}
                          disabled={historyLoading}
                          className="p-2 rounded-lg"
                          style={{ color: colors.primary.DEFAULT }}
                          title="Ver historial de compras"
                        >
                          <Package className="h-4 w-4" />
                        </button>
                        <button
                          onClick={() => openEditForm(client)}
                          className="p-2 rounded-lg"
                          style={{ color: colors.primary.textMuted }}
                          title="Editar"
                        >
                          <Pencil className="h-4 w-4" />
                        </button>
                        <button
                          onClick={() => handleDelete(client.id)}
                          className="p-2 rounded-lg"
                          style={{ color: colors.ui.destructive }}
                          title="Eliminar"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {/* Pagination */}
            {totalPages > 1 && (
              <div className="flex items-center justify-center gap-2 mt-4">
                <button
                  onClick={() => setCurrentPage(p => Math.max(0, p - 1))}
                  disabled={currentPage === 0}
                  className="p-2 rounded-lg disabled:opacity-30"
                  style={{ color: colors.primary.text }}
                >
                  <ChevronLeft className="h-5 w-5" />
                </button>
                <span className="text-sm" style={{ color: colors.primary.textMuted }}>
                  {currentPage + 1} de {totalPages}
                </span>
                <button
                  onClick={() => setCurrentPage(p => Math.min(totalPages - 1, p + 1))}
                  disabled={currentPage >= totalPages - 1}
                  className="p-2 rounded-lg disabled:opacity-30"
                  style={{ color: colors.primary.text }}
                >
                  <ChevronRight className="h-5 w-5" />
                </button>
              </div>
            )}
          </>
        )}
      </main>
    </div>
  )
}
