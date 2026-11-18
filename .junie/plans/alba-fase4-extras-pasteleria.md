# Fase 4: Extras de Pastelería

### Overview y Objetivos
Agregar funcionalidades que mejoran la experiencia operativa del día a día: autocompletado de clientes al crear pedidos, botón directo de WhatsApp para contactar al cliente, y botón de Google Maps para navegar a la dirección de entrega.

### En Scope (Fase 4)
- **Backend**: Endpoint `GET /api/clients/suggest?q=` que retorna hasta 5 clientes por nombre.
- **Backend**: Agregar `customerPhone` al `OrderResponse` para que el frontend pueda construir el enlace de WhatsApp.
- **Frontend**: Autocompletado en el campo "Nombre del Cliente" en `OrderForm.tsx` con dropdown de sugerencias.
- **Frontend**: Botón de WhatsApp en `OrderCard.tsx` que abre `https://wa.me/` con el número del cliente.
- **Frontend**: Botón de Google Maps en `OrderCard.tsx` (solo pedidos con envío) que abre la dirección.
- Tests unitarios para el nuevo endpoint de sugerencias.

### Out of Scope (Fase 4)
- Fotos de referencia (eliminadas por el usuario).
- Object storage externo.
- Autocompletado por teléfono.

### ✓ Step 1: Agregar customerPhone a OrderResponse y backend
Hacer que OrderResponse incluya el teléfono del cliente para habilitar WhatsApp.
- Agregar `customerPhone: String?` a `OrderResponse.kt`.
- En `OrderService.kt`, al crear un OrderResponse, pasar el teléfono del cliente resuelto.
- Actualizar tests unitarios de OrderServiceTest para incluir customerPhone.
- Verificar que `./gradlew :alba-app:test` pase todos los tests.

### ✓ Step 2: Implementar autocompletado de clientes en OrderForm
Agregar autocompletado en el campo nombre del cliente con sugerencias del backend.
- En `api.ts`, agregar método `searchClients(query)` que llama a `GET /api/clients?q=`.
- En `order.ts`, agregar interfaz `ClientSuggestion` con id, name, phone.
- En `OrderForm.tsx`, reemplazar el input de `customerName` por un componente con:
  - Estado para sugerencias, loading, y dropdown visible.
  - Debounce de 300ms al escribir (usando useEffect + setTimeout).
  - Fetch a `searchClients()` cuando hay 3+ caracteres.
  - Dropdown con hasta 5 sugerencias mostrando nombre y teléfono.
  - Al hacer clic en una sugerencia, completar el campo y ocultar dropdown.
  - Cerrar dropdown al hacer clic fuera (useEffect con document click listener).
- Verificar que `npm run build` en `web/` compile sin errores.

### ✓ Step 3: Agregar botones de WhatsApp y Maps en OrderCard
Agregar botones de acción directa en las tarjetas de pedido.
- En `order.ts`, agregar `customerPhone: string | null` a la interfaz `Order`.
- En `OrderCard.tsx`, agregar:
  - Botón de WhatsApp (icono) visible si `order.customerPhone` existe. Abre `https://wa.me/<numero>` en nueva pestaña.
  - Botón de Google Maps (icono) visible si `deliveryType === 'WITH_DELIVERY'` y hay `deliveryAddress`. Abre `https://www.google.com/maps/search/?api=1&query=<direccion codificada>` en nueva pestaña.
  - Los botones se agregan junto a los botones existentes (avanzar estado, editar, cancelar).
  - Usar iconos de lucide-react: `Phone` para WhatsApp, `MapPin` para Maps.
- Verificar que `npm run build` en `web/` compile sin errores.
