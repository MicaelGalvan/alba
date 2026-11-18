import { Badge } from './ui/badge'
import { orderStatusLabels, orderStatusColors } from '../types/order'

interface OrderStatusBadgeProps {
  status: string
}

export function OrderStatusBadge({ status }: OrderStatusBadgeProps) {
  const label = orderStatusLabels[status] || status
  const colorClass = orderStatusColors[status] || 'bg-gray-100 text-gray-800'

  return (
    <Badge className={colorClass}>
      {label}
    </Badge>
  )
}
