import { useEffect, useState, useRef, useCallback } from 'react'
import FullCalendar from '@fullcalendar/react'
import timeGridPlugin from '@fullcalendar/timegrid'
import esLocale from '@fullcalendar/core/locales/es'
import type { EventClickArg } from '@fullcalendar/core'
import { getCalendarEvents } from '../services/api'
import type { OrderCalendarEvent } from '../types/order'
import { useNavigate } from 'react-router-dom'
import { colors } from '../lib/colors'

const STATUS_OPTIONS = [
  { value: '', label: 'Todos' },
  { value: 'PENDING', label: 'Pendiente' },
  { value: 'IN_PROGRESS', label: 'En progreso' },
  { value: 'READY', label: 'Listo' },
  { value: 'DELIVERED', label: 'Entregado' },
  { value: 'CANCELLED', label: 'Cancelado' },
]

export function CalendarView() {
  const navigate = useNavigate()
  const [events, setEvents] = useState<OrderCalendarEvent[]>([])
  const [statusFilter, setStatusFilter] = useState('')
  const calendarRef = useRef<FullCalendar>(null)

  const loadEvents = useCallback((from: string, to: string) => {
    const params: Record<string, string> = { from, to }
    if (statusFilter) params.status = statusFilter
    getCalendarEvents(params)
      .then(data => setEvents(data))
      .catch(() => {})
  }, [statusFilter])

  useEffect(() => {
    const calendar = calendarRef.current?.getApi()
    if (calendar) {
      loadEvents(calendar.view.currentStart.toISOString(), calendar.view.currentEnd.toISOString())
    }
  }, [loadEvents])

  const handleDatesSet = () => {
    const calendar = calendarRef.current?.getApi()
    if (calendar) {
      loadEvents(calendar.view.currentStart.toISOString(), calendar.view.currentEnd.toISOString())
    }
  }

  const handleEventClick = (info: EventClickArg) => {
    const orderId = info.event.id
    navigate(`/orders/${orderId}/edit`)
  }

  return (
    <>
      <div className="mb-3 flex flex-col sm:flex-row sm:items-center gap-2">
        <label className="text-sm font-medium" style={{ color: colors.primary.textLight }}>Estado:</label>
        <select
          value={statusFilter}
          onChange={e => setStatusFilter(e.target.value)}
          className="rounded-lg border px-3 py-1.5 text-sm shadow-sm w-full sm:w-auto"
          style={{ borderColor: colors.primary.border, color: colors.primary.text, backgroundColor: colors.ui.white }}
        >
          {STATUS_OPTIONS.map(opt => (
            <option key={opt.value} value={opt.value}>{opt.label}</option>
          ))}
        </select>
      </div>
      <div className="overflow-x-auto">
        <FullCalendar
          ref={calendarRef}
          plugins={[timeGridPlugin]}
          initialView="timeGridDay"
          headerToolbar={{
            left: 'today prev,next',
            center: 'title',
            right: 'timeGridDay,timeGridWeek',
          }}
          locale={esLocale}
          events={events.map(e => ({
            id: e.id,
            title: e.title,
            start: e.start,
            end: e.end,
            backgroundColor: e.backgroundColor,
            extendedProps: e.extendedProps,
          }))}
          eventClick={handleEventClick}
          datesSet={handleDatesSet}
          height="auto"
          editable={false}
          dayHeaderFormat={{ weekday: 'short', day: 'numeric' }}
          titleFormat={{ month: 'long', year: 'numeric' }}
          slotMinTime="06:00:00"
          slotMaxTime="22:00:00"
          allDaySlot={false}
          eventDisplay="block"
        />
      </div>
    </>
  )
}
