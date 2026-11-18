package com.orders.alba.app.orders.infrastructure.controller

import com.orders.alba.app.orders.domain.OrderStatus
import com.orders.alba.app.orders.domain.PaymentStatus
import com.orders.alba.app.orders.application.dto.CreateOrderRequest
import com.orders.alba.app.orders.application.dto.OrderCalendarEvent
import com.orders.alba.app.orders.application.dto.OrderResponse
import com.orders.alba.app.orders.application.dto.OrderSummaryResponse
import com.orders.alba.app.orders.application.dto.PaginatedOrderResponse
import com.orders.alba.app.orders.application.dto.PatchOrderStatusRequest
import com.orders.alba.app.orders.application.dto.PatchPaymentStatusRequest
import com.orders.alba.app.orders.application.dto.QuickOrderRequest
import com.orders.alba.app.orders.application.dto.UpdateOrderRequest
import com.orders.alba.app.orders.application.service.OrderCalendarService
import com.orders.alba.app.orders.application.service.OrderMetricsService
import com.orders.alba.app.orders.application.service.OrderService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset

@RestController
@RequestMapping("/api/orders")
class OrderController(
    private val orderService: OrderService,
    private val orderMetricsService: OrderMetricsService,
    private val orderCalendarService: OrderCalendarService
) {

    @GetMapping
    fun listOrders(
        @RequestParam(required = false) from: LocalDate?,
        @RequestParam(required = false) to: LocalDate?,
        @RequestParam(required = false) status: OrderStatus?,
        @RequestParam(required = false) paymentStatus: PaymentStatus?,
        @RequestParam(required = false) q: String?,
        @RequestParam(required = false) today: Boolean?,
        @RequestParam(required = false) tomorrow: Boolean?,
        @RequestParam(required = false) nextDays: Boolean?,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int
    ): PaginatedOrderResponse {
        val zone = ZoneId.systemDefault()
        val (finalFrom, finalTo) = when {
            today == true -> {
                val todayDate = LocalDate.now(zone)
                val todayStart = todayDate.atStartOfDay(zone).toOffsetDateTime()
                val tomorrowStart = todayDate.plusDays(1).atStartOfDay(zone).toOffsetDateTime()
                Pair(todayStart, tomorrowStart)
            }
            tomorrow == true -> {
                val tomorrowDate = LocalDate.now(zone).plusDays(1)
                val tomorrowStart = tomorrowDate.atStartOfDay(zone).toOffsetDateTime()
                val dayAfterStart = tomorrowDate.plusDays(1).atStartOfDay(zone).toOffsetDateTime()
                Pair(tomorrowStart, dayAfterStart)
            }
            nextDays == true -> {
                // "Próximos días" = desde hoy hasta dentro de 7 días (1 semana)
                val todayDate = LocalDate.now(zone)
                val todayStart = todayDate.atStartOfDay(zone).toOffsetDateTime()
                val inSevenDays = todayDate.plusDays(7).atStartOfDay(zone).toOffsetDateTime()
                Pair(todayStart, inSevenDays)
            }
            else -> {
                val fromOffset = from?.atStartOfDay(zone)?.toOffsetDateTime()
                // If "to" is specified, include the entire day by setting to end of day
                val toOffset = to?.plusDays(1)?.atStartOfDay(zone)?.toOffsetDateTime()
                Pair(fromOffset, toOffset)
            }
        }
        return orderService.list(
            from = finalFrom,
            to = finalTo,
            status = status,
            paymentStatus = paymentStatus,
            query = q,
            page = page,
            size = size
        )
    }

    @GetMapping("/summary")
    fun getSummary(
        @RequestParam(required = false) from: String?,
        @RequestParam(required = false) to: String?,
        @RequestParam(required = false) today: String?,
        @RequestParam(required = false) tomorrow: String?,
        @RequestParam(required = false) nextDays: String?
    ): OrderSummaryResponse {
        val zone = ZoneId.systemDefault()
        val (finalFrom, finalTo) = when {
            today == "true" -> {
                val todayDate = LocalDate.now(zone)
                val todayStart = todayDate.atStartOfDay(zone).toOffsetDateTime()
                val tomorrowStart = todayDate.plusDays(1).atStartOfDay(zone).toOffsetDateTime()
                Pair(todayStart, tomorrowStart)
            }
            tomorrow == "true" -> {
                val tomorrowDate = LocalDate.now(zone).plusDays(1)
                val tomorrowStart = tomorrowDate.atStartOfDay(zone).toOffsetDateTime()
                val dayAfterStart = tomorrowDate.plusDays(1).atStartOfDay(zone).toOffsetDateTime()
                Pair(tomorrowStart, dayAfterStart)
            }
            nextDays == "true" -> {
                val todayDate = LocalDate.now(zone)
                val todayStart = todayDate.atStartOfDay(zone).toOffsetDateTime()
                val inSevenDays = todayDate.plusDays(7).atStartOfDay(zone).toOffsetDateTime()
                Pair(todayStart, inSevenDays)
            }
            else -> {
                val fromOffset = from?.let { OffsetDateTime.parse(it) }
                val toOffset = to?.let { OffsetDateTime.parse(it) }
                Pair(fromOffset, toOffset)
            }
        }
        return orderMetricsService.getSummary(finalFrom, finalTo)
    }

    @GetMapping("/calendar")
    fun getCalendarEvents(
        @RequestParam(required = false) from: OffsetDateTime?,
        @RequestParam(required = false) to: OffsetDateTime?,
        @RequestParam(required = false) status: String?
    ): List<OrderCalendarEvent> {
        val orderStatus = status?.let { OrderStatus.valueOf(it) }
        return orderCalendarService.getCalendarEvents(from, to, orderStatus)
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createOrder(@Valid @RequestBody request: CreateOrderRequest): OrderResponse {
        return orderService.create(request)
    }

    @PostMapping("/quick")
    @ResponseStatus(HttpStatus.CREATED)
    fun createQuickOrder(@Valid @RequestBody request: QuickOrderRequest): OrderResponse {
        return orderService.createQuick(request)
    }

    @GetMapping("/{id}")
    fun getOrder(@PathVariable id: String): OrderResponse {
        return orderService.getById(id)
    }

    @PutMapping("/{id}")
    fun updateOrder(
        @PathVariable id: String,
        @Valid @RequestBody request: UpdateOrderRequest
    ): OrderResponse {
        return orderService.update(id, request)
    }

    @PatchMapping("/{id}/status")
    fun patchStatus(
        @PathVariable id: String,
        @Valid @RequestBody request: PatchOrderStatusRequest
    ): OrderResponse {
        return orderService.patchStatus(id, request)
    }

    @PatchMapping("/{id}/payment")
    fun patchPayment(
        @PathVariable id: String,
        @Valid @RequestBody request: PatchPaymentStatusRequest
    ): OrderResponse {
        return orderService.patchPaymentStatus(id, request)
    }

    @PatchMapping("/{id}/cancel")
    fun cancelOrder(@PathVariable id: String): OrderResponse {
        return orderService.cancel(id)
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun hardDeleteOrder(@PathVariable id: String) {
        orderService.hardDelete(id)
    }
}
