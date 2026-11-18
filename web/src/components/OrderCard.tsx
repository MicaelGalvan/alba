import { Link } from 'react-router-dom'
import { Card, CardContent, CardHeader } from './ui/card'
import { Button } from './ui/button'
import { OrderStatusBadge } from './OrderStatusBadge'
import { OrderPaymentBadge } from './OrderPaymentBadge'
import { patchOrderStatus, cancelOrder, deleteOrder, patchPaymentStatus } from '../services/api'
import { orderStatusLabels } from '../types/order'
import type { Order } from '../types/order'
import { Truck, Package, ChevronRight, Trash2, Ban, Phone, MapPin } from 'lucide-react'
import { colors } from '../lib/colors'

interface OrderCardProps {
  order: Order
  onRefresh?: () => Promise<void>
}

const nextStatusMap: Record<string, string> = {
  PENDING: 'IN_PROGRESS',
  IN_PROGRESS: 'READY',
  READY: 'DELIVERED',
}

export function OrderCard({ order, onRefresh }: OrderCardProps) {
  const nextStatus = nextStatusMap[order.status]
  const isCancelled = order.status === 'CANCELLED'

  const handleAdvance = async () => {
    if (!nextStatus) return
    await patchOrderStatus(order.id, nextStatus)
    onRefresh?.()
  }

  const handleCancel = async () => {
    if (window.confirm('¿Cancelar este pedido?')) {
      await cancelOrder(order.id)
      onRefresh?.()
    }
  }

  const handleDelete = async () => {
    if (window.confirm('¿Eliminar permanentemente este pedido? Esta acción no se puede deshacer.')) {
      await deleteOrder(order.id)
      onRefresh?.()
    }
  }

  const handleMarkAsPaid = async () => {
    await patchPaymentStatus(order.id, 'PAID')
    await onRefresh?.()
  }

  const deliveryAt = new Date(order.deliveryAt)
  const dateStr = deliveryAt.toLocaleDateString('es-AR', {
    day: '2-digit',
    month: 'short',
  })
  const timeStr = deliveryAt.toLocaleTimeString('es-AR', {
    hour: '2-digit',
    minute: '2-digit',
  })

  return (
    <Card className="hover:shadow-md transition-shadow">
      <CardHeader className="flex flex-col sm:flex-row items-start justify-between space-y-2 sm:space-y-0 pb-2 gap-2">
        <div className="space-y-1 flex-1 min-w-0">
          <div className="flex items-center gap-2">
            {order.deliveryType === 'WITH_DELIVERY' ? (
              <Truck className="h-4 w-4 shrink-0" style={{ color: colors.primary.DEFAULT }} />
            ) : (
              <Package className="h-4 w-4 shrink-0" style={{ color: colors.primary.light }} />
            )}
            <h3 className="font-semibold truncate">{order.title}</h3>
          </div>
          <p className="text-sm text-muted-foreground truncate">{order.customerName}</p>
        </div>
        <div className="flex items-center gap-2">
          <OrderStatusBadge status={order.status} />
          <OrderPaymentBadge paymentStatus={order.paymentStatus} />
        </div>
      </CardHeader>
      <CardContent>
        <div className="flex flex-col gap-3">
          <div className="flex items-center gap-3 text-sm">
            <span className="text-muted-foreground">
              {dateStr} a las {timeStr}
            </span>
            <span className="font-bold" style={{ color: colors.primary.text }}>
              ${order.totalAmount.toLocaleString('es-AR', { minimumFractionDigits: 2 })}
            </span>
            {order.balanceAmount > 0 && (
              <span className="font-medium" style={{ color: colors.ui.destructive }}>
                (Resta ${order.balanceAmount.toLocaleString('es-AR', { minimumFractionDigits: 2 })})
              </span>
            )}
          </div>
          <div className="flex gap-2 flex-wrap">
            {order.paymentStatus !== 'PAID' && order.balanceAmount > 0 && (
              <Button
                variant="outline"
                size="sm"
                className="h-9 px-3 text-xs"
                onClick={handleMarkAsPaid}
                style={{ color: '#2e7d32', borderColor: '#2e7d32' }}
                onMouseEnter={e => { e.currentTarget.style.color = '#1b5e20'; e.currentTarget.style.borderColor = '#1b5e20'; }}
                onMouseLeave={e => { e.currentTarget.style.color = '#2e7d32'; e.currentTarget.style.borderColor = '#2e7d32'; }}
                title="Marcar como pagado"
              >
                💰 Pagado
              </Button>
            )}
            {order.customerPhone && (
              <a
                href={`https://wa.me/${order.customerPhone.replace(/[^0-9]/g, '')}`}
                target="_blank"
                rel="noopener noreferrer"
                title="Abrir WhatsApp"
              >
                <Button variant="outline" size="sm" className="h-9 px-3" style={{ color: '#25D366', borderColor: '#25D366' }}
                  onMouseEnter={e => { e.currentTarget.style.color = '#128C7E'; e.currentTarget.style.borderColor = '#128C7E'; }}
                  onMouseLeave={e => { e.currentTarget.style.color = '#25D366'; e.currentTarget.style.borderColor = '#25D366'; }}>
                  <Phone className="h-4 w-4" />
                  <span className="ml-1.5 text-xs">WhatsApp</span>
                </Button>
              </a>
            )}
            {order.deliveryType === 'WITH_DELIVERY' && order.deliveryAddress && (
              <a
                href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(order.deliveryAddress)}`}
                target="_blank"
                rel="noopener noreferrer"
                title="Ver en Google Maps"
              >
                <Button variant="outline" size="sm" className="h-9 px-3" style={{ color: colors.primary.DEFAULT, borderColor: colors.primary.DEFAULT }}
                  onMouseEnter={e => { e.currentTarget.style.color = colors.primary.dark; e.currentTarget.style.borderColor = colors.primary.dark; }}
                  onMouseLeave={e => { e.currentTarget.style.color = colors.primary.DEFAULT; e.currentTarget.style.borderColor = colors.primary.DEFAULT; }}>
                  <MapPin className="h-4 w-4" />
                  <span className="ml-1.5 text-xs">Maps</span>
                </Button>
              </a>
            )}
            {nextStatus && !isCancelled && (
              <Button
                variant="outline"
                size="sm"
                className="h-9 px-3 text-xs"
                onClick={handleAdvance}
                title={`Marcar como ${orderStatusLabels[nextStatus]}`}
              >
                <ChevronRight className="h-4 w-4" />
                <span className="ml-1.5">{orderStatusLabels[nextStatus]}</span>
              </Button>
            )}
            {!isCancelled && (
              <Link to={`/orders/${order.id}/edit`}>
                <Button variant="ghost" size="sm" className="h-9 px-3 text-xs">
                  ✏️ Editar
                </Button>
              </Link>
            )}
            {!isCancelled && (
              <Button
                variant="ghost"
                size="sm"
                className="h-9 px-3 text-xs"
                onClick={handleCancel}
                style={{ color: '#E65100' }}
                title="Cancelar pedido"
              >
                <Ban className="h-4 w-4" />
                <span className="ml-1.5">Cancelar</span>
              </Button>
            )}
            <Button
              variant="ghost"
              size="sm"
              className="h-9 px-3 text-xs"
              onClick={handleDelete}
              style={{ color: colors.ui.destructive }}
              title="Eliminar permanentemente"
            >
              <Trash2 className="h-4 w-4" />
              <span className="ml-1.5">Eliminar</span>
            </Button>
          </div>
        </div>
      </CardContent>
    </Card>
  )
}
