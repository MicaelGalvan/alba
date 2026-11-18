import { useState, useEffect } from 'react'
import { getCalendars, linkCalendar, unlinkCalendar, type LinkedCalendar } from '../services/api'
import { Button } from '@/components/ui/button'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'
import { Calendar as CalendarIcon, Link, Trash2, Loader2 } from 'lucide-react'
import { colors } from '../lib/colors'

export function Settings() {
  const [calendars, setCalendars] = useState<LinkedCalendar[]>([])
  const [loading, setLoading] = useState(true)
  const [linking, setLinking] = useState(false)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    loadCalendars()
  }, [])

  const loadCalendars = async () => {
    try {
      const data = await getCalendars()
      setCalendars(data)
    } catch (e: any) {
      setError(e.response?.data?.message || 'Error al cargar calendarios')
    } finally {
      setLoading(false)
    }
  }

  const handleLink = async () => {
    setLinking(true)
    try {
      const response = await linkCalendar()
      // Redirect to Google OAuth
      window.location.href = response.authorizationUrl || response.location
    } catch (e: any) {
      setError(e.response?.data?.message || 'Error al iniciar vinculación')
    } finally {
      setLinking(false)
    }
  }

  const handleUnlink = async (id: string) => {
    if (!confirm('¿Estás seguro de que querés desvincular este calendario?')) return
    try {
      await unlinkCalendar(id)
      setCalendars(calendars.filter(c => c.id !== id))
    } catch (e: any) {
      setError(e.response?.data?.message || 'Error al desvincular calendario')
    }
  }

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-xl font-bold">Configuración</h1>
        <p className="text-sm text-muted-foreground">
          Gestioná tus calendarios vinculados.
        </p>
      </div>

      {error && (
        <div className="rounded-lg border border-destructive/50 bg-destructive/10 p-4 text-sm text-destructive">
          {error}
          <button
            onClick={() => setError(null)}
            className="ml-2 underline hover:text-destructive/80"
          >
            Cerrar
          </button>
        </div>
      )}

      <Card>
        <CardHeader>
          <CardTitle className="flex items-center gap-2">
            <CalendarIcon className="h-5 w-5" />
            Calendarios vinculados
          </CardTitle>
          <CardDescription>
            Los pedidos se sincronizarán automáticamente con cada calendario vinculado.
          </CardDescription>
        </CardHeader>
        <CardContent>
          {loading ? (
            <div className="flex items-center justify-center py-8">
              <Loader2 className="h-6 w-6 animate-spin text-muted-foreground" />
            </div>
          ) : calendars.length === 0 ? (
            <div className="space-y-4 text-center py-8">
              <CalendarIcon className="h-12 w-12 mx-auto text-muted-foreground/50" />
              <p className="text-muted-foreground">
                No tenés calendarios vinculados todavía.
              </p>
              <Button onClick={handleLink} disabled={linking}>
                {linking ? (
                  <>
                    <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    Vinculando...
                  </>
                ) : (
                  <>
                    <Link className="mr-2 h-4 w-4" />
                    Vincular calendario
                  </>
                )}
              </Button>
            </div>
          ) : (
            <div className="space-y-4">
              <div className="space-y-2">
                {calendars.map((calendar) => (
                  <div
                    key={calendar.id}
                    className="flex flex-col sm:flex-row sm:items-center justify-between rounded-lg border p-3 sm:p-4 gap-3"
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        <p className="font-medium text-sm">{calendar.calendarName}</p>
                        <Badge variant="secondary">Vinculado</Badge>
                      </div>
                      <p className="text-xs sm:text-sm text-muted-foreground">
                        {calendar.userId}
                      </p>
                      <p className="text-xs text-muted-foreground">
                        Vinculado el {new Date(calendar.createdAt).toLocaleDateString('es-AR')}
                      </p>
                    </div>
                    <Button
                      variant="outline"
                      size="sm"
                      className="self-start sm:self-auto text-xs h-8"
                      onClick={() => handleUnlink(calendar.id)}
                      style={{ color: colors.ui.destructive }}
                    >
                      <Trash2 className="h-3.5 w-3.5 sm:mr-1" />
                      <span className="hidden sm:inline">Desvincular</span>
                    </Button>
                  </div>
                ))}
              </div>
              <Button onClick={handleLink} disabled={linking} variant="outline">
                {linking ? (
                  <>
                    <Loader2 className="mr-2 h-4 w-4 animate-spin" />
                    Vinculando...
                  </>
                ) : (
                  <>
                    <Link className="mr-2 h-4 w-4" />
                    Vincular otro calendario
                  </>
                )}
              </Button>
            </div>
          )}
        </CardContent>
      </Card>

      <Card>
        <CardHeader>
          <CardTitle>Sincronización</CardTitle>
          <CardDescription>
            Cómo funciona la sincronización con Google Calendar.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <ul className="space-y-2 text-sm text-muted-foreground">
            <li>• Cuando creás un pedido, se crea un evento en todos tus calendarios vinculados.</li>
            <li>• Cuando editás un pedido, el evento se actualiza automáticamente.</li>
            <li>• Cuando cancelás un pedido, el evento se elimina del calendario.</li>
            <li>• Los eventos incluyen el tipo de entrega, cliente, monto y estado de pago.</li>
            <li>• Los colores del evento reflejan el estado del pedido.</li>
          </ul>
        </CardContent>
      </Card>
    </div>
  )
}
