import { useEffect, useState } from 'react'
import { getOrderSummary } from '../services/api'
import type { OrderSummary } from '../types/order'
import { Card, CardContent, CardHeader, CardTitle } from './ui/card'

interface MetricsSummaryProps {
  from?: string
  to?: string
}

export function MetricsSummary({ from, to }: MetricsSummaryProps) {
  const [summary, setSummary] = useState<OrderSummary | null>(null)
  const [loading, setLoading] = useState(true)

  useEffect(() => {
    const params: Record<string, string> = {}
    if (from) params.from = from
    if (to) params.to = to
    getOrderSummary(Object.keys(params).length > 0 ? params : undefined)
      .then(data => setSummary(data))
      .catch(() => {})
      .finally(() => setLoading(false))
  }, [from, to])

  if (loading) return null

  return (
    <div className="grid gap-4 md:grid-cols-3">
      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
          <CardTitle className="text-sm font-medium">Pedidos pendientes</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="text-2xl font-bold">{summary?.pendingCount ?? 0}</div>
        </CardContent>
      </Card>
      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
          <CardTitle className="text-sm font-medium">Total facturado</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="text-2xl font-bold">
            ${(summary?.totalBilled ?? 0).toLocaleString('es-AR', { minimumFractionDigits: 2 })}
          </div>
        </CardContent>
      </Card>
      <Card>
        <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
          <CardTitle className="text-sm font-medium">Saldo pendiente</CardTitle>
        </CardHeader>
        <CardContent>
          <div className="text-2xl font-bold text-red-600">
            ${(summary?.pendingBalance ?? 0).toLocaleString('es-AR', { minimumFractionDigits: 2 })}
          </div>
        </CardContent>
      </Card>
    </div>
  )
}
