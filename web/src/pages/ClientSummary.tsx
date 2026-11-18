import { useState, useEffect, useCallback } from 'react'
import { Link } from 'react-router-dom'
import { getClientSummary } from '../services/api'
import type { ClientSummary } from '../types/order'
import { colors } from '../lib/colors'
import {
  Search,
  Package,
  DollarSign,
  Phone,
  ChevronDown,
  ChevronUp,
  Award,
  ArrowLeft,
} from 'lucide-react'

type SortField = 'orderCount' | 'totalSpent'
type SortDir = 'desc' | 'asc'

export function ClientSummary() {
  const [data, setData] = useState<ClientSummary[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [searchQuery, setSearchQuery] = useState('')
  const [sortField, setSortField] = useState<SortField>('orderCount')
  const [sortDir, setSortDir] = useState<SortDir>('desc')

  const loadData = useCallback(async () => {
    setLoading(true)
    try {
      const result = await getClientSummary()
      setData(result)
      setError(null)
    } catch {
      setError('No se pudo cargar el ranking de clientes')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadData()
  }, [loadData])

  const filtered = data.filter(item => {
    if (!searchQuery.trim()) return true
    const q = searchQuery.toLowerCase()
    return (
      item.name.toLowerCase().includes(q) ||
      (item.phone && item.phone.includes(q))
    )
  })

  const sorted = [...filtered].sort((a, b) => {
    const multiplier = sortDir === 'desc' ? -1 : 1
    return (a[sortField] - b[sortField]) * multiplier
  })

  const handleSort = (field: SortField) => {
    if (sortField === field) {
      setSortDir(d => (d === 'desc' ? 'asc' : 'desc'))
    } else {
      setSortField(field)
      setSortDir('desc')
    }
  }

  const formatCurrency = (amount: number) => {
    return new Intl.NumberFormat('es-AR', {
      style: 'currency',
      currency: 'ARS',
      minimumFractionDigits: 0,
    }).format(amount)
  }

  // Calculate totals for summary cards
  const totalClients = data.length
  const totalOrders = data.reduce((sum, c) => sum + c.orderCount, 0)
  const totalRevenue = data.reduce((sum, c) => sum + c.totalSpent, 0)

  const SortIcon = ({ field }: { field: SortField }) => {
    if (sortField !== field) return null
    return sortDir === 'desc' ? (
      <ChevronDown className="h-4 w-4" />
    ) : (
      <ChevronUp className="h-4 w-4" />
    )
  }

  return (
    <div className="min-h-screen" style={{ backgroundColor: colors.primary.bg }}>
      <header style={{ backgroundColor: colors.ui.white }} className="shadow">
        <div className="px-4 py-3 sm:py-4">
          <div className="flex items-center gap-3">
            <Link
              to="/clients"
              className="p-1.5 rounded-md"
              style={{ color: colors.primary.DEFAULT }}
            >
              <ArrowLeft className="h-5 w-5" />
            </Link>
            <h1 className="text-xl font-bold" style={{ color: colors.primary.text }}>
              Ranking de Clientes
            </h1>
          </div>
        </div>
      </header>

      <main className="px-4 py-4 sm:py-6 pb-24 sm:pb-6 max-w-4xl mx-auto">
        {/* Summary Cards */}
        <div className="grid grid-cols-2 sm:grid-cols-3 gap-3 mb-4">
          <div
            className="rounded-lg p-3 sm:p-4 text-center"
            style={{ backgroundColor: colors.ui.white }}
          >
            <div className="text-2xl sm:text-3xl font-bold" style={{ color: colors.primary.DEFAULT }}>
              {totalClients}
            </div>
            <div className="text-xs sm:text-sm" style={{ color: colors.primary.textMuted }}>
              Clientes
            </div>
          </div>
          <div
            className="rounded-lg p-3 sm:p-4 text-center"
            style={{ backgroundColor: colors.ui.white }}
          >
            <div className="text-2xl sm:text-3xl font-bold" style={{ color: colors.primary.DEFAULT }}>
              {totalOrders}
            </div>
            <div className="text-xs sm:text-sm" style={{ color: colors.primary.textMuted }}>
              Pedidos
            </div>
          </div>
          <div
            className="rounded-lg p-3 sm:p-4 text-center col-span-2 sm:col-span-1"
            style={{ backgroundColor: colors.ui.white }}
          >
            <div className="text-sm sm:text-lg font-bold truncate" style={{ color: colors.primary.DEFAULT }}>
              {formatCurrency(totalRevenue)}
            </div>
            <div className="text-xs sm:text-sm" style={{ color: colors.primary.textMuted }}>
              Ingresos
            </div>
          </div>
        </div>

        {/* Search */}
        <div className="mb-4 relative">
          <Search
            className="absolute left-3 top-1/2 -translate-y-1/2 h-4 w-4"
            style={{ color: colors.primary.textMuted }}
          />
          <input
            type="text"
            value={searchQuery}
            onChange={e => setSearchQuery(e.target.value)}
            placeholder="Buscar por nombre o teléfono..."
            className="w-full border rounded-lg pl-10 pr-4 py-2 text-sm"
            style={{
              borderColor: colors.primary.border,
              color: colors.primary.text,
              backgroundColor: colors.ui.white,
            }}
          />
        </div>

        {/* Loading / Error */}
        {loading && (
          <div className="text-center py-8" style={{ color: colors.primary.textMuted }}>
            Cargando...
          </div>
        )}
        {error && (
          <div className="text-center py-8 text-red-600">{error}</div>
        )}

        {/* Table - Desktop */}
        {!loading && !error && (
          <>
            {/* Desktop table */}
            <div className="hidden sm:block rounded-lg overflow-hidden" style={{ backgroundColor: colors.ui.white, boxShadow: '0 1px 3px rgba(0,0,0,0.1)' }}>
              <table className="w-full">
                <thead style={{ backgroundColor: colors.primary.bg }}>
                  <tr>
                    <th className="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.primary.textMuted }}>
                      #
                    </th>
                    <th className="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wider" style={{ color: colors.primary.textMuted }}>
                      Cliente
                    </th>
                    <th
                      className="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wider cursor-pointer select-none hover:opacity-80"
                      style={{ color: colors.primary.textMuted }}
                      onClick={() => handleSort('orderCount')}
                    >
                      <div className="flex items-center gap-1">
                        <Package className="h-3 w-3" />
                        Pedidos
                        <SortIcon field="orderCount" />
                      </div>
                    </th>
                    <th
                      className="px-4 py-3 text-left text-xs font-semibold uppercase tracking-wider cursor-pointer select-none hover:opacity-80"
                      style={{ color: colors.primary.textMuted }}
                      onClick={() => handleSort('totalSpent')}
                    >
                      <div className="flex items-center gap-1">
                        <DollarSign className="h-3 w-3" />
                        Gastado
                        <SortIcon field="totalSpent" />
                      </div>
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y" style={{ borderColor: colors.primary.border }}>
                  {sorted.map((item, index) => (
                    <tr
                      key={item.id}
                      className="hover:bg-opacity-50"
                      style={{
                        backgroundColor: index % 2 === 0 ? colors.ui.white : colors.primary.bg,
                      }}
                    >
                      <td className="px-4 py-3">
                        <div className="flex items-center gap-1">
                          {index < 3 && <Award className="h-4 w-4" style={{ color: index === 0 ? '#FFD700' : index === 1 ? '#C0C0C0' : '#CD7F32' }} />}
                          <span className="text-sm" style={{ color: colors.primary.textMuted }}>
                            {index + 1}
                          </span>
                        </div>
                      </td>
                      <td className="px-4 py-3">
                        <div className="font-medium text-sm" style={{ color: colors.primary.text }}>
                          {item.name}
                        </div>
                        {item.phone && (
                          <div className="flex items-center gap-1 text-xs" style={{ color: colors.primary.textMuted }}>
                            <Phone className="h-3 w-3" />
                            {item.phone}
                          </div>
                        )}
                      </td>
                      <td className="px-4 py-3">
                        <span
                          className="inline-flex items-center px-2 py-0.5 rounded-full text-sm font-medium"
                          style={{
                            backgroundColor: colors.primary.bg,
                            color: colors.primary.DEFAULT,
                          }}
                        >
                          {item.orderCount}
                        </span>
                      </td>
                      <td className="px-4 py-3">
                        <span className="text-sm font-semibold" style={{ color: colors.primary.text }}>
                          {formatCurrency(item.totalSpent)}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {/* Mobile cards */}
            <div className="sm:hidden space-y-3">
              {sorted.map((item, index) => (
                <div
                  key={item.id}
                  className="rounded-lg p-4"
                  style={{ backgroundColor: colors.ui.white, boxShadow: '0 1px 3px rgba(0,0,0,0.1)' }}
                >
                  <div className="flex items-center justify-between mb-2">
                    <div className="flex items-center gap-2">
                      {index < 3 && <Award className="h-5 w-5" style={{ color: index === 0 ? '#FFD700' : index === 1 ? '#C0C0C0' : '#CD7F32' }} />}
                      <span className="text-xs font-medium" style={{ color: colors.primary.textMuted }}>
                        #{index + 1}
                      </span>
                      <span className="font-semibold text-sm" style={{ color: colors.primary.text }}>
                        {item.name}
                      </span>
                    </div>
                  </div>
                  {item.phone && (
                    <div className="flex items-center gap-1 text-xs mb-2" style={{ color: colors.primary.textMuted }}>
                      <Phone className="h-3 w-3" />
                      {item.phone}
                    </div>
                  )}
                  <div className="flex items-center gap-4">
                    <div className="flex items-center gap-1">
                      <Package className="h-4 w-4" style={{ color: colors.primary.DEFAULT }} />
                      <span className="text-sm font-medium" style={{ color: colors.primary.text }}>
                        {item.orderCount} pedidos
                      </span>
                    </div>
                    <div className="flex items-center gap-1">
                      <DollarSign className="h-4 w-4" style={{ color: colors.primary.DEFAULT }} />
                      <span className="text-sm font-semibold" style={{ color: colors.primary.text }}>
                        {formatCurrency(item.totalSpent)}
                      </span>
                    </div>
                  </div>
                </div>
              ))}
            </div>

            {/* Empty state */}
            {sorted.length === 0 && (
              <div className="text-center py-8" style={{ color: colors.primary.textMuted }}>
                No se encontraron clientes
              </div>
            )}
          </>
        )}
      </main>
    </div>
  )
}
