import { useState, useEffect, useRef, useCallback } from 'react'
import { Button } from './ui/button'
import { Input } from './ui/input'
import { CardContent } from './ui/card'
import { createQuickOrder, searchClients } from '../services/api'
import type { Order, ClientSuggestion } from '../types/order'
import { Plus, X, Loader2, User } from 'lucide-react'
import { colors } from '../lib/colors'

interface QuickOrderFormProps {
  onCreated: (order: Order) => void
}

export function QuickOrderForm({ onCreated }: QuickOrderFormProps) {
  const [open, setOpen] = useState(false)
  const [title, setTitle] = useState('')
  const [customerName, setCustomerName] = useState('')
  const [deliveryDate, setDeliveryDate] = useState('')
  const [totalAmount, setTotalAmount] = useState('')
  const [depositAmount, setDepositAmount] = useState('')
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  // Autocomplete state
  const [suggestions, setSuggestions] = useState<ClientSuggestion[]>([])
  const [showSuggestions, setShowSuggestions] = useState(false)
  const [searchLoading, setSearchLoading] = useState(false)
  const suggestionsRef = useRef<HTMLDivElement>(null)
  const inputRef = useRef<HTMLInputElement>(null)

  // Close suggestions on outside click
  useEffect(() => {
    function handleClick(e: MouseEvent) {
      if (suggestionsRef.current && !suggestionsRef.current.contains(e.target as Node)) {
        setShowSuggestions(false)
      }
    }
    document.addEventListener('mousedown', handleClick)
    return () => document.removeEventListener('mousedown', handleClick)
  }, [])

  // Debounced search
  const searchTimer = useRef<ReturnType<typeof setTimeout>>()
  const handleCustomerChange = useCallback((value: string) => {
    setCustomerName(value)
    setShowSuggestions(false)
    if (searchTimer.current) clearTimeout(searchTimer.current)
    if (value.length >= 3) {
      setSearchLoading(true)
      searchTimer.current = setTimeout(() => {
        searchClients(value)
          .then(results => {
            setSuggestions(results.slice(0, 5))
            setShowSuggestions(true)
          })
          .catch(() => {})
          .finally(() => setSearchLoading(false))
      }, 300)
    } else {
      setSuggestions([])
    }
  }, [])

  const selectSuggestion = (suggestion: ClientSuggestion) => {
    setCustomerName(suggestion.name)
    setShowSuggestions(false)
    inputRef.current?.focus()
  }

  const resetForm = () => {
    setTitle('')
    setCustomerName('')
    setDeliveryDate('')
    setTotalAmount('')
    setDepositAmount('')
    setError(null)
    setSuggestions([])
    setShowSuggestions(false)
  }

  const handleClose = () => {
    setOpen(false)
    resetForm()
  }

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault()
    if (!title.trim()) {
      setError('El título es obligatorio')
      return
    }
    setLoading(true)
    setError(null)

    try {
      // If a date is provided, combine with current local time; otherwise backend uses now
      const deliveryAt = deliveryDate
        ? (() => {
            const now = new Date()
            const [year, month, day] = deliveryDate.split('-') as [string, string, string]
            const d = new Date(
              parseInt(year),
              parseInt(month) - 1,
              parseInt(day),
              now.getHours(),
              now.getMinutes(),
              now.getSeconds()
            )
            return d.toISOString()
          })()
        : undefined

      const order = await createQuickOrder({
        title: title.trim(),
        customerName: customerName.trim() || undefined,
        deliveryAt,
        totalAmount: parseFloat(totalAmount) || 0,
        depositAmount: parseFloat(depositAmount) || 0,
      })
      onCreated(order)
      resetForm()
      setOpen(false)
    } catch {
      setError('No se pudo crear el pedido')
    } finally {
      setLoading(false)
    }
  }

  if (!open) {
    return (
      <Button variant="outline" size="sm" onClick={() => setOpen(true)} className="gap-2">
        <Plus className="h-4 w-4" />
        <span className="hidden sm:inline">Rápido</span>
      </Button>
    )
  }

  return (
    <div className="fixed inset-0 z-50 flex items-end sm:items-center justify-center p-0 sm:p-4">
      {/* Backdrop */}
      <div
        className="absolute inset-0 bg-black/40 backdrop-blur-sm"
        onClick={handleClose}
      />
      {/* Modal */}
      <div className="relative w-full sm:max-w-md bg-white rounded-t-2xl sm:rounded-2xl shadow-xl max-h-[90vh] overflow-y-auto">
        <CardContent className="pt-6 pb-4">
          <div className="flex items-center justify-between mb-4">
            <h3 className="text-lg font-semibold">Pedido rápido</h3>
            <Button variant="ghost" size="sm" className="h-8 w-8 p-0" onClick={handleClose}>
              <X className="h-4 w-4" />
            </Button>
          </div>

          <form onSubmit={handleSubmit} className="space-y-4">
            {error && (
              <div className="text-sm p-2 rounded" style={{ color: colors.ui.destructive, backgroundColor: colors.ui.destructiveBg }}>{error}</div>
            )}

            {/* Title - required */}
            <div>
              <label className="text-sm font-medium">Título *</label>
              <Input
                ref={inputRef}
                placeholder="Ej: 10 facturas de queso"
                value={title}
                onChange={e => setTitle(e.target.value)}
                autoFocus
              />
            </div>

            {/* Customer - optional with autocomplete */}
            <div className="relative">
              <label className="text-sm font-medium">
                Cliente <span className="text-muted-foreground">(opcional)</span>
              </label>
              <div className="relative">
                <User className="absolute left-3 top-2.5 h-4 w-4 text-muted-foreground" />
                <Input
                  placeholder="Sin cliente específico"
                  value={customerName}
                  onChange={e => handleCustomerChange(e.target.value)}
                  onFocus={() => {
                    if (customerName.length >= 3 && suggestions.length > 0) {
                      setShowSuggestions(true)
                    }
                  }}
                  className="pl-9"
                />
                {searchLoading && (
                  <Loader2 className="absolute right-3 top-2.5 h-4 w-4 animate-spin text-muted-foreground" />
                )}
              </div>
              {showSuggestions && suggestions.length > 0 && (
                <div
                  ref={suggestionsRef}
                  className="absolute z-10 w-full mt-1 border rounded-md shadow-lg max-h-48 overflow-auto"
                  style={{ backgroundColor: colors.ui.white, borderColor: colors.primary.border }}
                >
                  {suggestions.map(s => (
                    <button
                      key={s.id}
                      type="button"
                      className="w-full text-left px-3 py-2 text-sm flex items-center gap-2"
                      style={{ color: colors.primary.text }}
                      onMouseEnter={e => (e.currentTarget.style.backgroundColor = colors.primary.bg)}
                      onMouseLeave={e => (e.currentTarget.style.backgroundColor = 'transparent')}
                      onClick={() => selectSuggestion(s)}
                    >
                      <span className="font-medium">{s.name}</span>
                      {s.phone && <span className="text-muted-foreground text-xs">({s.phone})</span>}
                    </button>
                  ))}
                </div>
              )}
            </div>

            {/* Date + Amounts row */}
            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="text-sm font-medium">
                  Fecha <span className="text-muted-foreground">(opc)</span>
                </label>
                <Input
                  type="date"
                  value={deliveryDate}
                  onChange={e => setDeliveryDate(e.target.value)}
                />
              </div>
              <div>
                <label className="text-sm font-medium">Monto</label>
                <Input
                  type="number"
                  step="0.01"
                  min="0"
                  placeholder="0.00"
                  value={totalAmount}
                  onChange={e => setTotalAmount(e.target.value)}
                />
              </div>
            </div>

            <div>
              <label className="text-sm font-medium">Depósito</label>
              <Input
                type="number"
                step="0.01"
                min="0"
                placeholder="0.00"
                value={depositAmount}
                onChange={e => setDepositAmount(e.target.value)}
              />
            </div>

            {/* Actions */}
            <div className="flex gap-2 pt-2">
              <Button type="submit" disabled={loading} className="flex-1">
                {loading ? (
                  <>
                    <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    Creando...
                  </>
                ) : (
                  'Crear'
                )}
              </Button>
              <Button type="button" variant="outline" onClick={handleClose}>
                Cancelar
              </Button>
            </div>
          </form>
        </CardContent>
      </div>
    </div>
  )
}
