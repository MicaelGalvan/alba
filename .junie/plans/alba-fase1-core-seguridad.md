---
sessionId: session-261117-184213-1gmd
---

# Requirements

## Fase 3: Google Calendar Multi-Cuenta

### Overview y Objetivos
Implementar la sincronización unidireccional (Alba → Google Calendar) de pedidos como eventos en Google Calendar. Cada usuario autorizado puede vincular su propia cuenta de Google Calendar, con tokens de acceso cifrados en la base de datos. Al crear, editar o cancelar un pedido, se crea/actualiza/borra el evento correspondiente en todos los calendarios vinculados.

### Historias de Usuario
- Como usuario autorizado, quiero vincular mi cuenta de Google Calendar para que los pedidos se sincronicen automáticamente.
- Como usuario, quiero ver mis calendarios vinculados y poder desvincularlos.
- Como usuario, quiero que al crear un pedido se cree automáticamente un evento en mi Google Calendar.
- Como usuario, quiero que al editar un pedido se actualice el evento en Google Calendar.
- Como usuario, quiero que al cancelar un pedido se borre el evento de Google Calendar.

### En Scope (Fase 3)
- Módulo `calendars` con arquitectura clean (domain/application/infrastructure).
- Tabla `linked_calendars` con tokens cifrados (AES-256).
- Flujo OAuth 2.0 de Google Calendar para vincular cuentas (separado del login).
- Sincronización inmediata: OrderService → CalendarSyncService → Google Calendar API.
- Endpoints REST para vincular, listar y desvincular calendarios.
- Interfaz frontend para vincular/desvincular calendarios (página de configuración).
- Cifrado de tokens con AES-256 y clave configurada por variable de entorno.
- Tests unitarios para el módulo calendars.

### Out of Scope (Fase 3)
- Sincronización bidireccional (Calendar → Alba).
- Webhooks de Google Calendar para detectar cambios externos.
- Scheduled job para sincronización periódica.
- Fotos de referencia (Fase 4).
- Autocompletado de clientes (Fase 4).

# Technical Design

### Contexto Actual
- Backend: `alba-app` con módulos auth, clients, orders usando arquitectura clean (domain/application/infrastructure).
- `OrderService.kt` con create, update, patchStatus, delete.
- `OrderController.kt` con endpoints REST completos.
- Frontend: React + Vite + TypeScript + shadcn/ui + FullCalendar en `web/`.
- Base de datos: PostgreSQL con tablas `allowed_users`, `customers`, `orders`.
- OAuth2 login con Google ya configurado en `SecurityConfig.kt`.

### Decisiones Clave
1. **Módulo `calendars`** dentro de `alba-app` con arquitectura clean (domain/application/infrastructure).
2. **Sincronización inmediata**: OrderService invoca CalendarSyncService directamente tras cada operación.
3. **Cifrado AES-256** para tokens con clave configurada por variable de entorno `ALBA_ENCRYPTION_KEY`.
4. **OAuth 2.0 separado** del login: flujo independiente para vincular Google Calendar (scopes: `calendar`).
5. **Unidireccional**: Alba → Google Calendar. Cambios en Calendar no se reflejan en Alba.
6. **Multi-cuenta**: Cada usuario puede vincular múltiples calendarios.

### Estructura del módulo calendars

```
alba-app/src/main/kotlin/com/orders/alba/app/calendars/
├── domain/
│   ├── LinkedCalendar.kt              # Entity: id, userId, calendarId, calendarName, accessToken (encrypted), refreshToken (encrypted), expiresAt
│   ├── LinkedCalendarId.kt           # Value object
│   ├── LinkedCalendarRepository.kt   # Interface
│   └── CalendarSyncException.kt      # Exception para errores de sync
├── application/
│   ├── service/
│   │   ├── CalendarLinkService.kt    # Vincular/desvincular calendarios
│   │   ├── CalendarSyncService.kt    # Sincronizar pedidos → eventos
│   │   └── TokenEncryptionService.kt # Cifrado/descifrado de tokens AES-256
│   └── dto/
│       ├── LinkCalendarRequest.kt
│       ├── LinkedCalendarResponse.kt
│       └── CalendarSyncResult.kt
└── infrastructure/
    ├── controller/
    │   └── CalendarController.kt     # GET/POST/DELETE /api/calendars
    ├── entity/
    │   └── LinkedCalendarJpaEntity.kt
    ├── repository/
    │   └── LinkedCalendarJpaRepository.kt
    ├── adapter/
    │   └── LinkedCalendarRepositoryAdapter.kt
    └── config/
        ├── GoogleCalendarConfig.kt   # Configuración OAuth para Calendar API
        └── GoogleCalendarClient.kt   # Cliente HTTP para Google Calendar API
```

### Esquema de Base de Datos (Flyway)

**V4 — linked_calendars**
```
id UUID PK,
user_id VARCHAR NOT NULL,           -- email del usuario que vinculó
calendar_id VARCHAR NOT NULL,       -- ID del calendario en Google
calendar_name VARCHAR NOT NULL,
access_token TEXT NOT NULL,         -- cifrado AES-256
refresh_token TEXT NOT NULL,        -- cifrado AES-256
expires_at TIMESTAMPTZ NOT NULL,
created_at TIMESTAMPTZ NOT NULL,
UNIQUE (user_id, calendar_id)
```

### API REST — Endpoints Fase 3

| Método | Path | Descripción |
|--------|------|-------------|
| GET | `/api/calendars` | Lista calendarios vinculados del usuario |
| POST | `/api/calendars/link` | Inicia flujo OAuth para vincular |
| GET | `/api/calendars/callback` | Callback OAuth de Google Calendar |
| DELETE | `/api/calendars/{id}` | Desvincula calendario |

### Flujo OAuth Google Calendar
1. Usuario hace POST a `/api/calendars/link` → se genera state, se redirige a Google OAuth.
2. Google redirige a `/api/calendars/callback?code=...&state=...`.
3. Backend intercambia code por access_token + refresh_token.
4. Tokens se cifran con AES-256 y se guardan en `linked_calendars`.
5. Se retorna el calendario vinculado.

### Sincronización inmediata

```
graph LR
  A[OrderController] --> B[OrderService]
  B --> C[OrderRepository]
  B --> D[CalendarSyncService]
  D --> E[LinkedCalendarRepository]
  D --> F[Google Calendar API]
```

- **create**: OrderService.save() → CalendarSyncService.syncOrder(order) → crea evento en cada calendario vinculado.
- **update**: OrderService.update() → CalendarSyncService.syncOrder(order) → actualiza evento.
- **delete** (soft delete CANCELLED): OrderService.delete() → CalendarSyncService.deleteOrderEvents(orderId) → borra evento.
- **patchStatus**: OrderService.patchStatus() → CalendarSyncService.syncOrder(order) → actualiza evento.

### Evento en Google Calendar
- **Summary**: `[RETIRA/ENVÍO] Título - Cliente (Estado de pago)`
- **Description**: Descripción del pedido + monto + saldo.
- **Start/End**: delivery_at (con 1 hora de duración).
- **Color**: Según OrderStatus (gris=PENDING, azul=IN_PROGRESS, verde=READY, etc.).
- **Metadata**: order_id almacenado en `extendedProperties` para mapeo.

### Cifrado de Tokens
- AES-256 con clave de 32 bytes desde `ALBA_ENCRYPTION_KEY` (Base64).
- TokenEncryptionService cifra al guardar y descifra al leer.
- En dev mode: clave hardcoded si no hay variable de entorno.

### Dependencias adicionales
- `com.google.apis:google-api-services-calendar:v3-rev20240317-2.0.0`
- `com.google.oauth-client:google-oauth-client-jetty:1.34.1`
- `org.springframework.boot:spring-boot-starter-oauth2-client` (ya existe)

### Frontend — Página de Configuración
- Nueva ruta `/settings` en `App.tsx`.
- `Settings.tsx`: página con sección "Calendarios vinculados".
- Lista de calendarios con botón "Vincular calendario" y "Desvincular".
- Flujo OAuth: redirección a Google, callback, y retorno a `/settings`.
- Servicio `api.ts`: métodos para `/api/calendars`.

# Testing

### Enfoque de Validación
- Tests unitarios con MockK para los servicios del módulo calendars.
- Tests para TokenEncryptionService: cifrado y descifrado simétrico.
- Tests para CalendarSyncService: syncOrder, deleteOrderEvents con mocks.
- Tests para CalendarLinkService: flujo de vinculación.

### Escenarios Clave

**CalendarSyncService**
- Dado un pedido creado, cuando se invoca syncOrder, entonces se crea evento en Google Calendar para cada calendario vinculado.
- Dado un pedido editado, cuando se invoca syncOrder, entonces se actualiza el evento existente.
- Dado un pedido cancelado, cuando se invoca deleteOrderEvents, entonces se borra el evento.
- Si no hay calendarios vinculados, syncOrder no hace nada.
- Si Google Calendar API falla, se loguea el error pero no falla la operación del pedido.

**TokenEncryptionService**
- Cifrar y descifrar un token retorna el valor original.
- Cifrar el mismo valor dos veces produce resultados diferentes (IV aleatorio).
- Sin clave de cifrado configurada, lanza excepción.

**CalendarLinkService**
- Vincular calendario: intercambia code por tokens, cifra y guarda.
- Desvincular calendario: borra de la base de datos.
- Listar calendarios: retorna solo los del usuario autenticado.

### Edge Cases
- Token expirado: CalendarSyncService detecta y refresca el token.
- Google Calendar API no disponible: se loguea error, no falla el pedido.
- Mismo calendario vinculado dos veces: se actualiza en vez de duplicar.

# Delivery Steps

### ✓ Step 1: Configurar módulo calendars y base de datos
Crear la estructura del módulo calendars, migración Flyway, y dependencias Gradle.
- Agregar dependencias a `alba-app/build.gradle.kts`: `google-api-services-calendar`, `google-oauth-client-jetty`.
- Crear migración `V4__create_linked_calendars.sql` con tabla `linked_calendars`.
- Crear estructura de paquetes: `calendars/domain/`, `calendars/application/service/`, `calendars/application/dto/`, `calendars/infrastructure/controller/`, `calendars/infrastructure/entity/`, `calendars/infrastructure/repository/`, `calendars/infrastructure/adapter/`, `calendars/infrastructure/config/`.
- Crear `calendars/domain/LinkedCalendar.kt`, `LinkedCalendarId.kt`, `LinkedCalendarRepository.kt`, `CalendarSyncException.kt`.
- Crear `calendars/infrastructure/entity/LinkedCalendarJpaEntity.kt` y `LinkedCalendarJpaRepository.kt`.
- Crear `calendars/infrastructure/adapter/LinkedCalendarRepositoryAdapter.kt`.
- Configurar `application.yml` con `ALBA_ENCRYPTION_KEY` placeholder y OAuth para Calendar API.
- Verificar que `./gradlew :alba-app:compileKotlin` compila sin errores.

### ✓ Step 2: Implementar cifrado de tokens y Google Calendar Client
Implementar TokenEncryptionService con AES-256 y el cliente HTTP para Google Calendar API.
- Crear `calendars/application/service/TokenEncryptionService.kt` con cifrado/descifrado AES-256 usando `ALBA_ENCRYPTION_KEY`.
- Crear `calendars/infrastructure/config/GoogleCalendarConfig.kt` con configuración OAuth para Calendar.
- Crear `calendars/infrastructure/config/GoogleCalendarClient.kt` con métodos: createEvent, updateEvent, deleteEvent, refreshToken.
- Tests unitarios: TokenEncryptionService (cifrar/descifrar, IV aleatorio, sin clave).
- Verificar que `./gradlew :alba-app:test` pasa todos los tests.

### ✓ Step 3: Implementar CalendarLinkService y CalendarController
Implementar el flujo OAuth para vincular/desvincular calendarios y los endpoints REST.
- Crear `calendars/application/service/CalendarLinkService.kt` con métodos: linkCalendar (inicia OAuth), handleCallback (intercambia code por tokens), unlinkCalendar, listCalendars.
- Crear `calendars/application/dto/LinkedCalendarResponse.kt`.
- Crear `calendars/infrastructure/controller/CalendarController.kt` con endpoints: GET `/api/calendars`, POST `/api/calendars/link`, GET `/api/calendars/callback`, DELETE `/api/calendars/{id}`.
- Actualizar `SecurityConfig.kt` para permitir acceso al callback sin auth.
- Tests unitarios: CalendarLinkService (handleCallback, unlink, list).
- Verificar que `./gradlew :alba-app:build` compila y pasa tests.

### ✓ Step 4: Implementar CalendarSyncService y conectar con OrderService
Implementar la sincronización inmediata de pedidos a Google Calendar.
- Crear `calendars/application/service/CalendarSyncService.kt` con métodos: syncOrder (crear/actualizar evento), deleteOrderEvents (borrar evento).
- syncOrder: obtiene todos los calendarios vinculados, para cada uno obtiene el token, crea/actualiza el evento en Google Calendar con el order_id en extendedProperties.
- deleteOrderEvents: busca el evento por order_id en extendedProperties y lo borra.
- Modificar `OrderService.kt` para inyectar CalendarSyncService y llamarlo tras create, update, patchStatus, delete.
- Manejar errores: si Google Calendar falla, loguear pero no fallar la operación del pedido.
- Tests unitarios: CalendarSyncService (syncOrder con múltiples calendarios, deleteOrderEvents, error de API).
- Verificar que `./gradlew :alba-app:build` compila y pasa tests.

### ✓ Step 5: Implementar frontend para vincular calendarios
Crear la página de configuración con lista de calendarios vinculados y flujo OAuth.
- Agregar ruta `/settings` en `App.tsx` con enlace en el navbar.
- Crear `web/src/pages/Settings.tsx` con sección "Calendarios vinculados".
- Lista de calendarios con nombre, email asociado, y botón "Desvincular".
- Botón "Vincular calendario" que inicia el flujo OAuth (redirección a Google).
- Manejar el callback OAuth y redirectar a `/settings` tras vinculación exitosa.
- Actualizar `web/src/services/api.ts` con métodos: `getCalendars()`, `linkCalendar()`, `unlinkCalendar(id)`.
- Agregar tipos TypeScript en `web/src/types/` para `LinkedCalendar`.
- Verificar que `npm run build` en `web/` compila sin errores.