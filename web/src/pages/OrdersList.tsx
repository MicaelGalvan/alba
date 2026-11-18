import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import api from '../services/api'

interface Order {
  id: string
  customerName: string
  title: string
  deliveryAt: string
  status: string
  paymentStatus: string
  totalAmount: number
  depositAmount: number
  balanceAmount: number
  deliveryType: string
}

export default function OrdersList() {
  const [orders, setOrders] = useState<Order[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    api.get('/orders')
      .then(res => {
        setOrders(res.data)
        setLoading(false)
      })
      .catch(() => {
        setError('No se pudieron cargar los pedidos')
        setLoading(false)
      })
  }, [])

  const statusColor = (status: string) => {
    switch (status) {
      case 'PENDING': return 'bg-yellow-100 text-yellow-800'
      case 'IN_PROGRESS': return 'bg-blue-100 text-blue-800'
      case 'READY': return 'bg-green-100 text-green-800'
      case 'DELIVERED': return 'bg-gray-100 text-gray-800'
      case 'CANCELLED': return 'bg-red-100 text-red-800'
      default: return 'bg-gray-100 text-gray-800'
    }
  }

  const statusLabel = (status: string) => {
    switch (status) {
      case 'PENDING': return 'Pendiente'
      case 'IN_PROGRESS': return 'En progreso'
      case 'READY': return 'Listo'
      case 'DELIVERED': return 'Entregado'
      case 'CANCELLED': return 'Cancelado'
      default: return status
    }
  }

  if (loading) return <div className="p-8 text-center">Cargando pedidos...</div>
  if (error) return <div className="p-8 text-center text-red-600">{error}</div>

  return (
    <div className="min-h-screen bg-gray-50">
      <header className="bg-white shadow">
        <div className="max-w-7xl mx-auto px-4 py-4 flex justify-between items-center">
          <h1 className="text-2xl font-bold text-gray-900">Alba - Pedidos</h1>
          <Link
            to="/orders/new"
            className="bg-blue-600 text-white px-4 py-2 rounded-lg hover:bg-blue-700"
          >
            + Nuevo Pedido
          </Link>
        </div>
      </header>

      <main className="max-w-7xl mx-auto px-4 py-6">
        {orders.length === 0 ? (
          <div className="text-center py-12 text-gray-500">
            No hay pedidos aún. Crea el primero.
          </div>
        ) : (
          <div className="space-y-4">
            {orders.map(order => (
              <div key={order.id} className="bg-white rounded-lg shadow p-6">
                <div className="flex justify-between items-start">
                  <div>
                    <h2 className="text-lg font-semibold text-gray-900">{order.title}</h2>
                    <p className="text-gray-600">{order.customerName}</p>
                    <p className="text-sm text-gray-500">
                      Entrega: {new Date(order.deliveryAt).toLocaleString('es-ES')}
                      {order.deliveryType === 'DELIVERY' ? ' (Domicilio)' : ' (Retiro)'}
                    </p>
                  </div>
                  <div className="flex items-center gap-2">
                    <span className={`px-3 py-1 rounded-full text-sm font-medium ${statusColor(order.status)}`}>
                      {statusLabel(order.status)}
                    </span>
                    <Link
                      to={`/orders/${order.id}/edit`}
                      className="text-blue-600 hover:text-blue-800 text-sm"
                    >
                      Editar
                    </Link>
                  </div>
                </div>
                <div className="mt-4 flex gap-6 text-sm text-gray-600">
                  <span>Total: ${order.totalAmount.toFixed(2)}</span>
                  <span>Depósito: ${order.depositAmount.toFixed(2)}</span>
                  <span>Saldo: ${order.balanceAmount.toFixed(2)}</span>
                </div>
              </div>
            ))}
          </div>
        )}
      </main>
    </div>
  )
}
