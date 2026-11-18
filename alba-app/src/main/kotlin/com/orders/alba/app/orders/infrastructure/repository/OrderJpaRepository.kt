package com.orders.alba.app.orders.infrastructure.repository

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
          AND (:statusStr IS NULL OR status = :statusStr)
          AND (:paymentStatusStr IS NULL OR payment_status = :paymentStatusStr)
          AND (:queryPattern IS NULL OR lower(title) LIKE :queryPattern
                       OR lower(customer_name) LIKE :queryPattern
                       OR lower(description) LIKE :queryPattern)
        ORDER BY delivery_at ASC
    """, nativeQuery = true, countQuery = """
        SELECT COUNT(*) FROM orders
        WHERE (CAST(:from AS timestamptz) IS NULL OR delivery_at >= CAST(:from AS timestamptz))
          AND (CAST(:to AS timestamptz) IS NULL OR delivery_at <= CAST(:to AS timestamptz))
          AND (:statusStr IS NULL OR status = :statusStr)
          AND (:paymentStatusStr IS NULL OR payment_status = :paymentStatusStr)
          AND (:queryPattern IS NULL OR lower(title) LIKE :queryPattern
                       OR lower(customer_name) LIKE :queryPattern
                       OR lower(description) LIKE :queryPattern)
    """)
    fun findByFilters(
        @Param("from") from: OffsetDateTime?,
        @Param("to") to: OffsetDateTime?,
        @Param("statusStr") statusStr: String?,
        @Param("paymentStatusStr") paymentStatusStr: String?,
        @Param("queryPattern") queryPattern: String?,
        pageable: Pageable
    ): Page<OrderJpaEntity>

    fun findByCustomerId(customerId: UUID): List<OrderJpaEntity>
}
