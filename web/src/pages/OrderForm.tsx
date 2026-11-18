import { useState, useEffect, useRef, useCallback } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import api, { searchClients, getOrder, getClientPurchaseHistory } from '../services/api'
import type { ClientSuggestion, Order, ClientPurchaseHistory } from '../types/order'
import { colors } from '../lib/colors'
import { Star, ChevronDown, ChevronUp } from 'lucide-react'

export default function OrderForm() {
  const navigate = useNavigate()
  const { id } = useParams<{ id: string }>()
  const isEdit = !!id

  const [title, setTitle] = useState('')
  const [customerName, setCustomerName] = useState('')
  const [description, setDescription] = useState('')
  const [deliveryAt, setDeliveryAt] = useState('')
  const [deliveryType, setDeliveryType] = useState<'NO_DELIVERY' | 'WITH_DELIVERY'>('NO_DELIVERY')
  const [deliveryAddress, setDeliveryAddress] = useState('')
  const [totalAmount, setTotalAmount] = useState('0')
  const [depositAmount, setDepositAmount] = useState('0')
  const [error, setError] = useState<string | null>(null)

  // Autocomplete state
  const [suggestions, setSuggestions] = useState<ClientSuggestion[]>([])
  const [showSuggestions, setShowSuggestions] = useState(false)
  const [searching, setSearching] = useState(false)
  const inputRef = useRef<HTMLDivElement>(null)
  const debounceTimer = useRef<ReturnType<typeof setTimeout> | null>(null)

  // Purchase history state
  const [purchaseHistory, setPurchaseHistory] = useState<ClientPurchaseHistory | null>(null)
  const [historyLoading, setHistoryLoading] = useState(false)
  const [showHistory, setShowHistory] = useState(false)

  const searchClientSuggestions = useCallback(async (query: string) => {
    if (query.length < 3) {
      setSuggestions([])
      setShowSuggestions(false)
      return
    }
    setSearching(true)
    try {
      const results = await searchClients(query)
      setSuggestions(results.slice(0, 5))
      setShowSuggestions(true)
    } catch {
      setSuggestions([])
      setShowSuggestions(false)
    } finally {
      setSearching(false)
    }
  }, [])

  const handleCustomerNameChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const value = e.target.value
    setCustomerName(value)
    if (debounceTimer.current) clearTimeout(debounceTimer.current)
    debounceTimer.current = setTimeout(() => searchClientSuggestions(value), 300)
  }

  const selectSuggestion = (client: ClientSuggestion) => {
    setCustomerName(client.name)
    setShowSuggestions(false)
    setPurchaseHistory(null)
    setShowHistory(false)

    // Load purchase history for this client
    if (client.id) {
      setHistoryLoading(true)
      getClientPurchaseHistory(client.id)
        .then(history => {
          setPurchaseHistory(history)
          setShowHistory(true)
        })
        .catch(() => {
          setPurchaseHistory(null)
        })
        .finally(() => {
          setHistoryLoading(false)
        })
    }
  }

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (inputRef.current && !inputRef.current.contains(e.target as Node)) {
        setShowSuggestions(false)
      }
    }
    document.addEventListener('mousedown', handleClickOutside)
    return () => {
      document.removeEventListener('mousedown', handleClickOutside)
      if (debounceTimer.current) clearTimeout(debounceTimer.current)
    }
  }, [])

  // Load order data when editing
  useEffect(() => {
    if (!isEdit || !id) return
    let cancelled = false
    getOrder(id).then((order: Order) => {
      if (cancelled) return
      setTitle(order.title)
      setCustomerName(order.customerName)
      setDescription(order.description ?? '')
      setDeliveryType(order.deliveryType)
      setDeliveryAddress(order.deliveryAddress ?? '')
      setTotalAmount(order.totalAmount.toString())
      setDepositAmount(order.depositAmount.toString())
      // Convert ISO date to local datetime-local format
      const d = new Date(order.deliveryAt)
      const local = new Date(d.getTime() - d.getTimezoneOffset() * 60000)
      setDeliveryAt(local.toISOString().slice(0, 16))
    }).catch(() => {
      if (!cancelled) {
        setError('No se pudo cargar el pedido')
      }
    })
    return () => { cancelled = true }
  }, [isEdit, id])

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    setError(null)

    const payload = {
      customerName,
      title,
      description: description || null,
      deliveryAt: new Date(deliveryAt).toISOString(),
      deliveryType,
      deliveryAddress: deliveryAddress || null,
      totalAmount: parseFloat(totalAmount) || 0,
      depositAmount: parseFloat(depositAmount) || 0,
      productionReminder: false,
    }

    try {
      if (isEdit) {
        await api.put(`/orders/${id}`, payload)
      } else {
        await api.post('/orders', payload)
      }
      navigate('/orders')
    } catch (err: any) {
      setError(err.response?.data?.error || 'Error al guardar el pedido')
    }
  }

  return (
    <div className="min-h-screen" style={{ backgroundColor: colors.primary.bg }}>
      <header style={{ backgroundColor: colors.ui.white }} className="shadow">
        <div className="px-4 py-3 sm:py-4">
          <h1 className="text-xl font-bold" style={{ color: colors.primary.text }}>
            {isEdit ? 'Editar' : 'Nuevo Pedido'}
          </h1>
        </div>
      </header>

      <main className="px-4 py-4 sm:py-6 pb-24 sm:pb-6">
        {error && (
          <div className="mb-3 sm:mb-4 p-3 sm:p-4 rounded-lg" style={{ backgroundColor: colors.ui.destructiveBg, color: colors.ui.destructive }}>{error}</div>
        )}

        <form onSubmit={handleSubmit} className="rounded-lg shadow p-4 sm:p-6 space-y-3 sm:space-y-4" style={{ backgroundColor: colors.ui.white }}>
          <div ref={inputRef} className="relative">
            <label className="block text-sm font-medium" style={{ color: colors.primary.textLight }}>Nombre del Cliente</label>
            <input
              type="text"
              required
              value={customerName}
              onChange={handleCustomerNameChange}
              className="mt-1 w-full border rounded-lg px-3 py-2"
              style={{ borderColor: colors.primary.border, color: colors.primary.text }}
              placeholder="Escribí al menos 3 caracteres..."
            />
            {showSuggestions && suggestions.length > 0 && (
              <ul className="absolute z-10 w-full mt-1 border rounded-lg shadow-lg max-h-48 overflow-auto" style={{ backgroundColor: colors.ui.white, borderColor: colors.primary.border }}>
                {suggestions.map((client) => (
                  <li
                    key={client.id}
                    onClick={() => selectSuggestion(client)}
                    className="px-3 py-2 cursor-pointer text-sm"
                    style={{ color: colors.primary.text }}
                    onMouseEnter={e => (e.currentTarget.style.backgroundColor = colors.primary.bg)}
                    onMouseLeave={e => (e.currentTarget.style.backgroundColor = 'transparent')}
                  >
                    <span className="font-medium">{client.name}</span>
                    {client.phone && (
                      <span className="ml-2" style={{ color: colors.primary.textMuted }}>({client.phone})</span>
                    )}
                  </li>
                ))}
              </ul>
            )}
            {searching && (
              <div className="absolute right-3 top-7 text-xs" style={{ color: colors.primary.textMuted }}>Buscando...</div>
            )}
          </div>

          {/* Purchase History Panel */}
          {purchaseHistory && (
            <div className="rounded-lg border overflow-hidden" style={{ borderColor: colors.primary.border }}>
              <button
                type="button"
                onClick={() => setShowHistory(!showHistory)}
                className="w-full flex items-center justify-between px-3 py-2 text-sm font-medium"
                style={{ backgroundColor: colors.primary.bg, color: colors.primary.text }}
              >
                <span className="flex items-center gap-2">
                  <Star className="h-4 w-4" style={{ color: '#f59e0b' }} />
                  Historial de {purchaseHistory.clientName}
                  <span className="text-xs" style={{ color: colors.primary.textMuted }}>
                    ({purchaseHistory.totalOrders} pedido{purchaseHistory.totalOrders !== 1 ? 's' : ''})
                  </span>
                </span>
                {showHistory ? <ChevronUp className="h-4 w-4" /> : <ChevronDown className="h-4 w-4" />}
              </button>
              {showHistory && (
                <div className="p-3 space-y-3" style={{ backgroundColor: colors.ui.white }}>
                  {/* Favorite products */}
                  {purchaseHistory.favoriteProducts?.length > 0 && (
                    <div>
                      <p className="text-xs font-medium mb-1.5" style={{ color: colors.primary.textMuted }}>
                        Productos frecuentes
                      </p>
                      <div className="flex flex-wrap gap-1.5">
                        {purchaseHistory.favoriteProducts?.map((product, i) => (
                          <button
                            key={i}
                            type="button"
                            onClick={() => setTitle(product)}
                            className="px-2.5 py-1 rounded-full text-xs font-medium cursor-pointer border transition-colors hover:opacity-80"
                            style={{
                              backgroundColor: colors.primary.bg,
                              color: colors.primary.DEFAULT,
                              borderColor: colors.primary.border,
                            }}
                            title="Click para usar este producto"
                          >
                            {product}
                          </button>
                        ))}
                      </div>
                    </div>
                  )}
                  {/* Recent orders */}
                  {purchaseHistory.recentOrders?.length > 0 && (
                    <div>
                      <p className="text-xs font-medium mb-1.5" style={{ color: colors.primary.textMuted }}>
                        Últimos pedidos
                      </p>
                      <div className="space-y-1.5 max-h-32 overflow-y-auto">
                        {purchaseHistory.recentOrders?.slice(0, 5).map(order => (
                          <button
                            key={order.id}
                            type="button"
                            onClick={() => {
                              setTitle(order.title)
                              if (order.description) setDescription(order.description)
                            }}
                            className="w-full text-left px-2.5 py-1.5 rounded-lg text-xs border transition-colors hover:opacity-80 cursor-pointer"
                            style={{ borderColor: colors.primary.border }}
                          >
                            <div className="flex items-center justify-between">
                              <span className="font-medium" style={{ color: colors.primary.text }}>
                                {order.title}
                              </span>
                              <span style={{ color: colors.primary.textMuted }}>
                                {new Date(order.deliveryAt).toLocaleDateString('es-AR', {
                                  day: '2-digit',
                                  month: 'short',
                                })}
                              </span>
                            </div>
                          </button>
                        ))}
                      </div>
                    </div>
                  )}
                  {(purchaseHistory.favoriteProducts?.length ?? 0) === 0 && (purchaseHistory.recentOrders?.length ?? 0) === 0 && (
                    <p className="text-xs text-center py-2" style={{ color: colors.primary.textMuted }}>
                      Aún no hay pedidos para este cliente
                    </p>
                  )}
                </div>
              )}
            </div>
          )}

          {historyLoading && (
            <div className="text-xs text-center py-2" style={{ color: colors.primary.textMuted }}>
              Cargando historial...
            </div>
          )}

          <div>
            <label className="block text-sm font-medium" style={{ color: colors.primary.textLight }}>Título</label>
            <input
              type="text"
              required
              value={title}
              onChange={e => setTitle(e.target.value)}
              className="mt-1 w-full border rounded-lg px-3 py-2"
              style={{ borderColor: colors.primary.border, color: colors.primary.text }}
              placeholder="Ej: Torta de chocolate"
            />
          </div>

          <div>
            <label className="block text-sm font-medium" style={{ color: colors.primary.textLight }}>Descripción</label>
            <textarea
              value={description}
              onChange={e => setDescription(e.target.value)}
              className="mt-1 w-full border rounded-lg px-3 py-2"
              style={{ borderColor: colors.primary.border, color: colors.primary.text }}
              rows={3}
            />
          </div>

          <div>
            <label className="block text-sm font-medium" style={{ color: colors.primary.textLight }}>Fecha de Entrega</label>
            <input
              type="datetime-local"
              required
              value={deliveryAt}
              onChange={e => setDeliveryAt(e.target.value)}
              className="mt-1 w-full border rounded-lg px-3 py-2"
              style={{ borderColor: colors.primary.border, color: colors.primary.text }}
            />
          </div>

          <div>
            <label className="block text-sm font-medium" style={{ color: colors.primary.textLight }}>Tipo de Entrega</label>
            <select
              value={deliveryType}
              onChange={e => setDeliveryType(e.target.value as 'NO_DELIVERY' | 'WITH_DELIVERY')}
              className="mt-1 w-full border rounded-lg px-3 py-2"
              style={{ borderColor: colors.primary.border, color: colors.primary.text, backgroundColor: colors.ui.white }}
            >
              <option value="NO_DELIVERY">Sin envío</option>
              <option value="WITH_DELIVERY">Con envío</option>
            </select>
          </div>

          {deliveryType === 'WITH_DELIVERY' && (
            <div>
              <label className="block text-sm font-medium" style={{ color: colors.primary.textLight }}>Dirección de Entrega</label>
              <textarea
                value={deliveryAddress}
                onChange={e => setDeliveryAddress(e.target.value)}
                className="mt-1 w-full border rounded-lg px-3 py-2"
                style={{ borderColor: colors.primary.border, color: colors.primary.text }}
                rows={2}
              />
            </div>
          )}

          <div className="grid grid-cols-2 gap-3 sm:gap-4">
            <div>
              <label className="block text-sm font-medium" style={{ color: colors.primary.textLight }}>Total</label>
              <input
                type="number"
                step="0.01"
                min="0"
                value={totalAmount}
                onChange={e => setTotalAmount(e.target.value)}
                className="mt-1 w-full border rounded-lg px-3 py-2"
                style={{ borderColor: colors.primary.border, color: colors.primary.text }}
              />
            </div>
            <div>
              <label className="block text-sm font-medium" style={{ color: colors.primary.textLight }}>Depósito</label>
              <input
                type="number"
                step="0.01"
                min="0"
                value={depositAmount}
                onChange={e => setDepositAmount(e.target.value)}
                className="mt-1 w-full border rounded-lg px-3 py-2"
                style={{ borderColor: colors.primary.border, color: colors.primary.text }}
              />
            </div>
          </div>

          <div className="flex gap-3 pt-4">
            <button
              type="submit"
              className="flex-1 text-white px-4 py-2.5 rounded-lg text-sm sm:text-base"
              style={{ backgroundColor: colors.primary.DEFAULT }}
              onMouseEnter={e => (e.currentTarget.style.backgroundColor = colors.primary.dark)}
              onMouseLeave={e => (e.currentTarget.style.backgroundColor = colors.primary.DEFAULT)}
            >
              {isEdit ? 'Guardar' : 'Crear'}
            </button>
            <button
              type="button"
              onClick={() => navigate('/orders')}
              className="px-4 py-2.5 rounded-lg text-sm sm:text-base"
              style={{ backgroundColor: colors.primary.bgDark, color: colors.primary.text }}
              onMouseEnter={e => (e.currentTarget.style.backgroundColor = colors.primary.border)}
              onMouseLeave={e => (e.currentTarget.style.backgroundColor = colors.primary.bgDark)}
            >
              Cancelar
            </button>
          </div>
        </form>
      </main>
    </div>
  )
}
