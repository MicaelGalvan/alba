package com.orders.alba.app.orders.application.service

import com.orders.alba.app.clients.domain.Client
import com.orders.alba.app.clients.domain.ClientId
import com.orders.alba.app.clients.domain.ClientRepository
import com.orders.alba.app.orders.application.dto.CreateOrderRequest
import com.orders.alba.app.orders.application.dto.OrderResponse
import com.orders.alba.app.orders.application.dto.PaginatedOrderResponse
import com.orders.alba.app.orders.application.dto.PatchOrderStatusRequest
import com.orders.alba.app.orders.application.dto.PatchPaymentStatusRequest
import com.orders.alba.app.orders.application.dto.QuickOrderRequest
import com.orders.alba.app.orders.application.dto.UpdateOrderRequest
import com.orders.alba.app.orders.domain.DeliveryType
import com.orders.alba.app.orders.domain.Order
import com.orders.alba.app.orders.domain.OrderFilter
import com.orders.alba.app.orders.domain.OrderId
import com.orders.alba.app.orders.domain.OrderRepository
import com.orders.alba.app.orders.domain.OrderStatus
import com.orders.alba.app.orders.domain.PaymentStatus
import com.orders.alba.app.calendars.application.service.CalendarSyncService
import com.orders.alba.core.exception.BusinessException
import com.orders.alba.core.util.IdGenerator
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.OffsetDateTime

@Service
@Transactional
class OrderService(
    private val orderRepository: OrderRepository,
    private val clientRepository: ClientRepository,
    private val calendarSyncService: CalendarSyncService
) {

    private val log = LoggerFactory.getLogger(OrderService::class.java)
    private companion object {
        const val DEFAULT_DELIVERY_LOCATION = "San Francisco, Córdoba, Argentina"

        fun resolveDeliveryAddress(input: String?): String {
            val trimmed = input?.trim()
            return if (trimmed.isNullOrEmpty()) {
                DEFAULT_DELIVERY_LOCATION
            } else {
                "$trimmed, $DEFAULT_DELIVERY_LOCATION"
            }
        }
    }

    private fun resolveCustomer(name: String): Client {
        val trimmed = name.trim()
        return clientRepository.findByName(trimmed) ?: run {
            val client = Client(
                id = ClientId(IdGenerator.generateId()),
                name = trimmed,
                phone = null,
                defaultAddress = null,
                createdAt = OffsetDateTime.now()
            )
            clientRepository.save(client)
        }
    }

    private fun resolveCustomerOrNone(name: String?): Client {
        val trimmed = name?.trim()
        if (trimmed.isNullOrEmpty()) {
            // Use or create the "Sin cliente específico" default client
            val defaultName = "Sin cliente específico"
            return clientRepository.findByName(defaultName) ?: run {
                val client = Client(
                    id = ClientId(IdGenerator.generateId()),
                    name = defaultName,
                    phone = null,
                    defaultAddress = null,
                    createdAt = OffsetDateTime.now()
                )
                clientRepository.save(client)
            }
        }
        return resolveCustomer(trimmed)
    }

    fun create(request: CreateOrderRequest): OrderResponse {
        if (request.depositAmount.compareTo(request.totalAmount) > 0) {
            throw BusinessException("Deposit amount cannot exceed total amount", "INVALID_DEPOSIT")
        }
        val paymentStatus = calculatePaymentStatus(request.totalAmount, request.depositAmount)
        val customer = resolveCustomer(request.customerName)
        val deliveryAddress = resolveDeliveryAddress(request.deliveryAddress)
        val order = Order(
            id = OrderId.generate(),
            customerId = customer.id.value,
            customerName = customer.name,
            title = request.title.trim(),
            description = request.description?.trim(),
            deliveryAt = request.deliveryAt,
            deliveryType = request.deliveryType,
            deliveryAddress = deliveryAddress,
            totalAmount = request.totalAmount,
            depositAmount = request.depositAmount,
            paymentStatus = paymentStatus,
            status = OrderStatus.PENDING,
            productionReminder = request.productionReminder ?: false,
            createdAt = OffsetDateTime.now(),
            updatedAt = OffsetDateTime.now()
        )
        val saved = orderRepository.save(order)
        try {
            calendarSyncService.syncOrder(saved)
        } catch (e: Exception) {
            log.warn("Failed to sync order to calendar: {}", e.message)
        }
        return toResponse(saved)
    }

    @Transactional(readOnly = true)
    fun getById(id: String): OrderResponse {
        val order = orderRepository.findById(OrderId(id))
            ?: throw BusinessException("Order not found: $id", "ORDER_NOT_FOUND")
        return toResponse(order)
    }

    fun createQuick(request: QuickOrderRequest): OrderResponse {
        val title = request.title?.trim()
        if (title.isNullOrEmpty()) {
            throw BusinessException("Title is required", "TITLE_REQUIRED")
        }
        val totalAmount = request.totalAmount ?: BigDecimal.ZERO
        val depositAmount = request.depositAmount ?: BigDecimal.ZERO
        if (depositAmount.compareTo(totalAmount) > 0) {
            throw BusinessException("Deposit amount cannot exceed total amount", "INVALID_DEPOSIT")
        }
        val paymentStatus = calculatePaymentStatus(totalAmount, depositAmount)
        val customer = resolveCustomerOrNone(request.customerName)
        // Default delivery date: now (current local time) if not provided
        val now = OffsetDateTime.now()
        val deliveryAt = request.deliveryAt ?: now
        val quickDeliveryAddress = resolveDeliveryAddress(request.deliveryAddress)
        val order = Order(
            id = OrderId.generate(),
            customerId = customer.id.value,
            customerName = customer.name,
            title = title,
            description = null,
            deliveryAt = deliveryAt,
            deliveryType = request.deliveryType ?: DeliveryType.NO_DELIVERY,
            deliveryAddress = quickDeliveryAddress,
            totalAmount = totalAmount,
            depositAmount = depositAmount,
            paymentStatus = paymentStatus,
            status = OrderStatus.DELIVERED,
            productionReminder = false,
            createdAt = now,
            updatedAt = now
        )
        val saved = orderRepository.save(order)
        try {
            calendarSyncService.syncOrder(saved)
        } catch (e: Exception) {
            log.warn("Failed to sync order to calendar: {}", e.message)
        }
        return toResponse(saved)
    }

    @Transactional(readOnly = true)
    fun list(
        from: OffsetDateTime? = null,
        to: OffsetDateTime? = null,
        status: OrderStatus? = null,
        paymentStatus: PaymentStatus? = null,
        query: String? = null,
        page: Int = 0,
        size: Int = 20
    ): PaginatedOrderResponse {
        val filter = OrderFilter(
            from = from,
            to = to,
            status = status,
            paymentStatus = paymentStatus,
            query = query
        )
        val pageRequest = com.orders.alba.app.orders.domain.PageRequest(page, size)
        val paged = orderRepository.findByFiltersPaginated(filter, pageRequest)
        // Batch-load clients to avoid N+1 queries
        val customerIds = paged.content.map { it.customerId }.toSet()
        val clientsMap = if (customerIds.isNotEmpty()) {
            customerIds.associateWith { customerId ->
                try {
                    clientRepository.findById(ClientId(customerId))?.phone
                } catch (e: Exception) {
                    null
                }
            }.mapValues { it.value ?: "" } as Map<String, String>
        } else {
            emptyMap<String, String>()
        }
        return PaginatedOrderResponse(
            content = paged.content.map { toResponse(it, clientsMap) },
            totalCount = paged.totalCount.toInt(),
            page = page,
            size = size,
            totalPages = paged.totalPages
        )
    }

    fun update(id: String, request: UpdateOrderRequest): OrderResponse {
        if (request.depositAmount.compareTo(request.totalAmount) > 0) {
            throw BusinessException("Deposit amount cannot exceed total amount", "INVALID_DEPOSIT")
        }
        val existing = orderRepository.findById(OrderId(id))
            ?: throw BusinessException("Order not found: $id", "ORDER_NOT_FOUND")
        if (existing.status == OrderStatus.CANCELLED) {
            throw BusinessException("Cannot update a cancelled order", "ORDER_CANCELLED")
        }
        val paymentStatus = calculatePaymentStatus(request.totalAmount, request.depositAmount)
        val updatedAddress = resolveDeliveryAddress(request.deliveryAddress)
        val updated = existing.copy(
            customerName = request.customerName.trim(),
            title = request.title.trim(),
            description = request.description?.trim(),
            deliveryAt = request.deliveryAt,
            deliveryType = request.deliveryType,
            deliveryAddress = updatedAddress,
            totalAmount = request.totalAmount,
            depositAmount = request.depositAmount,
            paymentStatus = paymentStatus,
            productionReminder = request.productionReminder ?: existing.productionReminder,
            updatedAt = OffsetDateTime.now()
        )
        val saved = orderRepository.save(updated)
        try {
            calendarSyncService.syncOrder(saved)
        } catch (e: Exception) {
            log.warn("Failed to sync order to calendar: {}", e.message)
        }
        return toResponse(saved)
    }

    fun patchStatus(id: String, request: PatchOrderStatusRequest): OrderResponse {
        val existing = orderRepository.findById(OrderId(id))
            ?: throw BusinessException("Order not found: $id", "ORDER_NOT_FOUND")
        if (existing.status == OrderStatus.CANCELLED && request.status != OrderStatus.CANCELLED) {
            throw BusinessException("Cannot change status of a cancelled order", "ORDER_CANCELLED")
        }
        val updated = existing.copy(
            status = request.status,
            updatedAt = OffsetDateTime.now()
        )
        val saved = orderRepository.save(updated)
        try {
            calendarSyncService.syncOrder(saved)
        } catch (e: Exception) {
            log.warn("Failed to sync order to calendar: {}", e.message)
        }
        return toResponse(saved)
    }

    fun patchPaymentStatus(id: String, request: PatchPaymentStatusRequest): OrderResponse {
        val existing = orderRepository.findById(OrderId(id))
            ?: throw BusinessException("Order not found: $id", "ORDER_NOT_FOUND")
        if (existing.status == OrderStatus.CANCELLED) {
            throw BusinessException("Cannot update payment of a cancelled order", "ORDER_CANCELLED")
        }
        val updated = existing.copy(
            paymentStatus = request.paymentStatus,
            depositAmount = if (request.paymentStatus == PaymentStatus.PAID) existing.totalAmount else existing.depositAmount,
            updatedAt = OffsetDateTime.now()
        )
        val saved = orderRepository.save(updated)
        try {
            calendarSyncService.syncOrder(saved)
        } catch (e: Exception) {
            log.warn("Failed to sync order to calendar: {}", e.message)
        }
        return toResponse(saved)
    }

    fun cancel(id: String): OrderResponse {
        val existing = orderRepository.findById(OrderId(id))
            ?: throw BusinessException("Order not found: $id", "ORDER_NOT_FOUND")
        if (existing.status == OrderStatus.CANCELLED) {
            throw BusinessException("Order is already cancelled", "ORDER_CANCELLED")
        }
        val cancelled = existing.copy(
            status = OrderStatus.CANCELLED,
            updatedAt = OffsetDateTime.now()
        )
        val saved = orderRepository.save(cancelled)
        try {
            calendarSyncService.deleteOrderEvents(id)
        } catch (e: Exception) {
            log.error("Failed to delete order from calendar: {}", e.message, e)
        }
        return toResponse(saved)
    }

    fun hardDelete(id: String) {
        val existing = orderRepository.findById(OrderId(id))
            ?: throw BusinessException("Order not found: $id", "ORDER_NOT_FOUND")
        try {
            calendarSyncService.deleteOrderEvents(id)
        } catch (e: Exception) {
            log.warn("Failed to delete order from calendar: {}", e.message)
        }
        orderRepository.deleteById(OrderId(id))
    }

    private fun calculatePaymentStatus(totalAmount: BigDecimal, depositAmount: BigDecimal): PaymentStatus {
        return when {
            depositAmount.compareTo(BigDecimal.ZERO) == 0 -> PaymentStatus.UNPAID
            depositAmount.compareTo(totalAmount) >= 0 -> PaymentStatus.PAID
            else -> PaymentStatus.DEPOSIT_PAID
        }
    }

    private fun toResponse(order: Order, clientsMap: Map<String, String>? = null): OrderResponse {
        val customerPhone = clientsMap?.get(order.customerId)?.takeIf { it.isNotEmpty() } ?: try {
            clientRepository.findById(ClientId(order.customerId))?.phone
        } catch (e: Exception) {
            null
        }
        return OrderResponse(
            id = order.id.value,
            customerId = order.customerId,
            customerName = order.customerName,
            customerPhone = customerPhone,
            title = order.title,
            description = order.description,
            deliveryAt = order.deliveryAt,
            deliveryType = order.deliveryType,
            deliveryAddress = order.deliveryAddress,
            totalAmount = order.totalAmount,
            depositAmount = order.depositAmount,
            balanceAmount = order.balanceAmount,
            paymentStatus = order.paymentStatus,
            status = order.status,
            productionReminder = order.productionReminder,
            createdAt = order.createdAt,
            updatedAt = order.updatedAt
        )
    }
}
