package com.orders.alba.app.orders.infrastructure.repository

import com.orders.alba.app.orders.domain.OrderStatus
import com.orders.alba.app.orders.domain.PaymentStatus
import com.orders.alba.app.orders.infrastructure.entity.OrderJpaEntity
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.OffsetDateTime
import java.util.UUID

@Repository
interface OrderJpaRepository : JpaRepository<OrderJpaEntity, UUID> {

    @Query(value = """
        SELECT * FROM orders
        WHERE (CAST(:from AS timestamptz) IS NULL OR delivery_at >= CAST(:from AS timestamptz))
          AND (CAST(:to AS timestamptz) IS NULL OR delivery_at <= CAST(:to AS timestamptz))
          AND (CAST(:status AS text) IS NULL OR status = CAST(:status AS text))
          AND (CAST(:paymentStatus AS text) IS NULL OR payment_status = CAST(:paymentStatus AS text))
          AND (CAST(:queryPattern AS text) IS NULL OR lower(title) LIKE CAST(:queryPattern AS text)
                       OR lower(customer_name) LIKE CAST(:queryPattern AS text)
                       OR lower(description) LIKE CAST(:queryPattern AS text))
        ORDER BY delivery_at ASC
    """, nativeQuery = true, countQuery = """
        SELECT COUNT(*) FROM orders
        WHERE (CAST(:from AS timestamptz) IS NULL OR delivery_at >= CAST(:from AS timestamptz))
          AND (CAST(:to AS timestamptz) IS NULL OR delivery_at <= CAST(:to AS timestamptz))
          AND (CAST(:status AS text) IS NULL OR status = CAST(:status AS text))
          AND (CAST(:paymentStatus AS text) IS NULL OR payment_status = CAST(:paymentStatus AS text))
          AND (CAST(:queryPattern AS text) IS NULL OR lower(title) LIKE CAST(:queryPattern AS text)
                       OR lower(customer_name) LIKE CAST(:queryPattern AS text)
                       OR lower(description) LIKE CAST(:queryPattern AS text))
    """)
    fun findByFilters(
        @Param("from") from: OffsetDateTime?,
        @Param("to") to: OffsetDateTime?,
        @Param("status") status: OrderStatus?,
        @Param("paymentStatus") paymentStatus: PaymentStatus?,
        @Param("queryPattern") queryPattern: String?,
        pageable: Pageable
    ): Page<OrderJpaEntity>

    fun findByCustomerId(customerId: UUID): List<OrderJpaEntity>
}
