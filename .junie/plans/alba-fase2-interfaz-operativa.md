---
sessionId: session-261117-184213-1gmd
---

# Requirements

## Fase 2: Interfaz Operativa

### Overview y Objetivos
Mejorar la experiencia operativa del Gestor de Pedidos Alba con una interfaz moderna usando shadcn/ui, un calendario interno con FullCalendar (mensual, semanal, lista), filtros rápidos por período (Hoy, Mañana, Próximos días), mini-métricas en la vista principal, y acciones rápidas en las tarjetas de pedidos.

### Historias de Usuario
- Como usuario, quiero ver un resumen rápido de pedidos pendientes, total facturado y saldo pendiente para tener visibilidad inmediata.
- Como usuario, quiero filtrar pedidos por Hoy, Mañana y Próximos días con un solo clic.
- Como usuario, quiero ver los pedidos en un calendario mensual y semanal para planificar mejor.
- Como usuario, quiero cambiar el estado de un pedido con un clic desde la tarjeta o el calendario.

### En Scope (Fase 2)
- Backend: Endpoint `GET /api/orders/summary` para mini-métricas (pendientes, facturado, pendiente de cobro).
- Backend: Mejorar endpoint `GET /api/orders` con soporte para `?today=true`, `?tomorrow=true`, `?nextDays=true`.
- Frontend: Migrar a shadcn/ui con componentes profesionales (botones, tabs, modales, selectores, badges).
- Frontend: FullCalendar con vistas mensual, semanal y lista.
- Frontend: Vista operativa con tabs (Hoy, Mañana, Próximos días, Todos).
- Frontend: Mini-métricas en la parte superior de la vista principal.
- Frontend: Acciones rápidas en tarjetas de pedidos (cambiar estado con un clic).
- Frontend: Mejorar el formulario de pedidos con shadcn/ui.

### Out of Scope (Fase 2)
- Sincronización con Google Calendar (Fase 3).
- Fotos de referencia / object storage (Fase 4).
- Autocompletado de clientes (Fase 4).
- WhatsApp / Maps integration (Fase 4).

# Technical Design

### Contexto Actual
- Backend Spring Boot con CRUD completo de pedidos y clientes funcionando.
- Frontend React + Vite + Tailwind CSS con páginas básicas (lista de pedidos, formulario).
- Sin componentes UI reutilizables, sin calendario, sin métricas.

### Decisiones Clave
1. **shadcn/ui**: Instalar y configurar shadcn/ui para componentes profesionales (Button, Tabs, Badge, Select, Dialog, Card, etc.).
2. **FullCalendar**: Biblioteca de calendario con vistas mensual, semanal y lista. Integración con React.
3. **Mini-métricas**: Endpoint dedicado que retorna agregados por período.
4. **Filtros rápidos**: Parámetros especiales en el endpoint de orders para simplificar el frontend.

### Estructura de Archivos — Backend

```
alba-app/src/main/kotlin/com/orders/alba/app/orders/
├── application/
│   ├── service/
│   │   ├── OrderService.kt              # existente, se agrega getSummary
│   │   └── OrderMetricsService.kt       # nuevo: cálculo de métricas
│   └── dto/
│       ├── OrderSummaryResponse.kt      # nuevo: pendientes, facturado, pendiente
│       └── OrderCalendarEvent.kt        # nuevo: título, fecha, color para calendario
├── domain/
│   └── OrderRepository.kt               # existente, se agrega findByDateRange
└── infrastructure/
    ├── controller/
    │   └── OrderController.kt           # existente, se agregan /summary y /calendar
    ├── repository/
    │   └── OrderJpaRepository.kt        # existente, se agregan queries de agregación
    └── adapter/
        └── OrderRepositoryAdapter.kt    # existente, se actualiza
```

### Estructura de Archivos — Frontend

```
web/
├── components.json                      # shadcn/ui config
├── src/
│   ├── components/
│   │   ├── ui/                          # shadcn/ui components (auto-generados)
│   │   │   ├── button.tsx
│   │   │   ├── tabs.tsx
│   │   │   ├── badge.tsx
│   │   │   ├── select.tsx
│   │   │   ├── dialog.tsx
│   │   │   ├── card.tsx
│   │   │   └── input.tsx
│   │   ├── OrderCard.tsx                # tarjeta de pedido con acciones rápidas
│   │   ├── OrderStatusBadge.tsx         # badge con color según estado
│   │   ├── OrderPaymentBadge.tsx        # badge con color según pago
│   │   ├── MetricsSummary.tsx           # mini-métricas superiores
│   │   ├── PeriodTabs.tsx               # tabs: Hoy, Mañana, Próximos, Todos
│   │   └── CalendarView.tsx             # FullCalendar integrado
│   ├── pages/
│   │   ├── Dashboard.tsx                # nueva página principal con métricas + tabs
│   │   ├── CalendarPage.tsx             # nueva página de calendario
│   │   ├── OrdersList.tsx               # mejorada con shadcn/ui
│   │   └── OrderForm.tsx                # mejorada con shadcn/ui
│   ├── services/
│   │   ├── api.ts                       # existente, se agregan métodos
│   │   └── orders.ts                    # nuevo: tipos y helpers para orders
│   ├── types/
│   │   └── order.ts                     # nuevo: tipos TypeScript para orders
│   └── App.tsx                          # actualizado con navegación
```

### API REST — Nuevos Endpoints Fase 2

| Método | Path | Descripción |
|--------|------|-------------|
| GET | `/api/orders/summary?from=&to=` | Mini-métricas: pendientes, facturado, pendiente de cobro |
| GET | `/api/orders/calendar?from=&to=` | Eventos para FullCalendar con título, fecha, color |
| GET | `/api/orders?today=true` | Pedidos de hoy |
| GET | `/api/orders?tomorrow=true` | Pedidos de mañana |
| GET | `/api/orders?nextDays=true` | Pedidos de los próximos 3 días |

### Mini-métricas — Respuesta

```json
{
  "pendingCount": 5,
  "totalBilled": 150000.00,
  "pendingBalance": 45000.00,
  "period": { "from": "2024-01-01", "to": "2024-01-07" }
}
```

### Calendario — Evento

```json
{
  "id": "uuid",
  "title": "[ENVÍO] Torta 2kg - María (Resta $15.000)",
  "start": "2024-01-15T14:00:00",
  "end": "2024-01-15T15:00:00",
  "backgroundColor": "#3b82f6",
  "extendedProps": {
    "status": "PENDING",
    "deliveryType": "DELIVERY"
  }
}
```

### Dependencias Frontend — Fase 2
- `@fullcalendar/core`, `@fullcalendar/react`, `@fullcalendar/daygrid`, `@fullcalendar/timegrid`, `@fullcalendar/list`
- `class-variance-authority`, `clsx`, `tailwind-merge`, `lucide-react` (para shadcn/ui)
- `@radix-ui/react-*` (primitives para shadcn/ui)

# Testing

### Enfoque de Validación

- **Backend**: Tests unitarios para `OrderMetricsService` y queries de agregación.
- **Frontend**: Verificación manual de las vistas y componentes.

### Escenarios Clave

**Mini-métricas**
- GET /api/orders/summary sin filtros → retorna métricas de todos los pedidos.
- GET /api/orders/summary?from=2024-01-01&to=2024-01-31 → filtra por mes.
- pendingCount solo cuenta PENDING e IN_PROGRESS.
- totalBilled suma total_amount de pedidos DELIVERED.
- pendingBalance suma (total_amount - deposit_amount) de pedidos no PAID.

**Calendario**
- GET /api/orders/calendar?from=2024-01-01&to=2024-01-31 → retorna eventos formateados.
- El título incluye [ENVÍO]/[RETIRA], nombre del cliente y saldo.
- El color varía según el estado del pedido.

**Filtros rápidos**
- GET /api/orders?today=true → solo pedidos de hoy.
- GET /api/orders?tomorrow=true → solo pedidos de mañana.
- GET /api/orders?nextDays=true → pedidos de los próximos 3 días.

# Delivery Steps

### ✓ Step 1: Backend — Mini-métricas y filtros rápidos
Agregar endpoint de mini-métricas y parámetros de filtros rápidos al backend.
- Crear `orders/application/dto/OrderSummaryResponse.kt` con pendingCount, totalBilled, pendingBalance.
- Crear `orders/application/service/OrderMetricsService.kt` que calcula las métricas usando queries JPQL.
- Actualizar `orders/infrastructure/controller/OrderController.kt` con `GET /api/orders/summary`.
- Actualizar `orders/infrastructure/repository/OrderJpaRepository.kt` con queries de agregación: countByStatusIn, sumTotalAmountByStatus, sumPendingBalance.
- Soportar parámetros `?today=true`, `?tomorrow=true`, `?nextDays=true` en el controller calculando las fechas automáticamente.
- Tests unitarios para `OrderMetricsService`.

### ✓ Step 2: Backend — Endpoint de calendario
Crear endpoint que retorna eventos formateados para FullCalendar.
- Crear `orders/application/dto/OrderCalendarEvent.kt` con id, title, start, end, backgroundColor, extendedProps.
- Agregar `GET /api/orders/calendar?from=&to=` en `OrderController.kt`.
- El título sigue el formato: `[ENVÍO] Torta 2kg - María (Resta $15.000)` o `[RETIRA] Box Dulce - Lucas (Pagado)`.
- El color varía según el estado: PENDING=gris, IN_PROGRESS=azul, READY=verde, DELIVERED=verde oscuro, CANCELLED=rojo.
- Tests unitarios para el formateo de eventos.

### ✓ Step 3: Frontend — Configurar shadcn/ui
Instalar y configurar shadcn/ui con los componentes necesarios.
- Instalar dependencias: `class-variance-authority`, `clsx`, `tailwind-merge`, `lucide-react`, `@radix-ui/react-*`.
- Configurar `components.json` para shadcn/ui.
- Actualizar `tailwind.config.ts` y `postcss.config.js` para shadcn/ui.
- Crear componentes UI: Button, Tabs, Badge, Select, Dialog, Card, Input.
- Verificar que los componentes se renderizan correctamente.

### ✓ Step 4: Frontend — Vista operativa con tabs y métricas
Construir la página principal (Dashboard) con tabs de período y mini-métricas.
- Crear `src/components/MetricsSummary.tsx` que consume `GET /api/orders/summary`.
- Crear `src/components/PeriodTabs.tsx` con tabs: Hoy, Mañana, Próximos días, Todos.
- Crear `src/components/OrderCard.tsx` tarjeta de pedido con título, cliente, fecha, estado, pago y acciones rápidas.
- Crear `src/components/OrderStatusBadge.tsx` y `OrderPaymentBadge.tsx` con colores según estado.
- Crear `src/pages/Dashboard.tsx` que combina métricas + tabs + lista de pedidos.
- Actualizar `src/services/api.ts` con métodos para summary y filtros rápidos.
- Crear `src/types/order.ts` con tipos TypeScript.

### ✓ Step 5: Frontend — Calendario interno con FullCalendar
Implementar las tres vistas del calendario: mensual, semanal y lista.
- Instalar `@fullcalendar/core`, `@fullcalendar/react`, `@fullcalendar/daygrid`, `@fullcalendar/timegrid`, `@fullcalendar/list`.
- Crear `src/components/CalendarView.tsx` con FullCalendar integrado.
- Consumir `GET /api/orders/calendar` para los eventos.
- Configurar vistas: dayGridMonth, timeGridWeek, listWeek.
- Al hacer clic en un evento, abrir el detalle del pedido (navegar a OrderForm).
- Crear `src/pages/CalendarPage.tsx` como página dedicada del calendario.
- Actualizar navegación en `App.tsx` con links al calendario.

### ✓ Step 6: Frontend — Mejorar formulario y navegación
Mejorar el formulario de pedidos con shadcn/ui y actualizar la navegación.
- Mejorar `src/pages/OrderForm.tsx` con componentes shadcn/ui (Select, Input, Button, Card).
- Actualizar `src/pages/OrdersList.tsx` para usar OrderCard y PeriodTabs.
- Actualizar `src/App.tsx` con navegación: Dashboard, Calendario, Nuevo Pedido.
- Agregar header/navbar con el nombre del usuario y logout.
- Verificar que la app compila y las páginas funcionan.

### ✓ Step 7: Tests unitarios y verificación final
Agregar tests unitarios para los nuevos servicios y verificar la compilación completa.
- Tests para `OrderMetricsService`: métricas vacías, métricas con datos, filtrado por período.
- Tests para el formateo de eventos del calendario.
- Verificar que `./gradlew :alba-app:build` compila y todos los tests pasan.
- Verificar que `npm run build` en `web/` compila sin errores.
- Levantar backend y frontend para verificar manualmente.
