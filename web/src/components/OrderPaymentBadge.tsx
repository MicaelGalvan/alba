import { Badge } from './ui/badge'
import { paymentStatusLabels, paymentStatusColors } from '../types/order'

interface OrderPaymentBadgeProps {
  paymentStatus: string
}

export function OrderPaymentBadge({ paymentStatus }: OrderPaymentBadgeProps) {
  const label = paymentStatusLabels[paymentStatus] || paymentStatus
  const colorClass = paymentStatusColors[paymentStatus] || 'bg-gray-100 text-gray-800'

  return (
    <Badge className={colorClass}>
      {label}
    </Badge>
  )
}
