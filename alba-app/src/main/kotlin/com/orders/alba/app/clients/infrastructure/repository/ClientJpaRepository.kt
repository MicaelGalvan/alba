package com.orders.alba.app.clients.infrastructure.repository

import com.orders.alba.app.clients.infrastructure.entity.ClientJpaEntity

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.math.BigDecimal
import java.util.UUID

@Repository
interface ClientJpaRepository : JpaRepository<ClientJpaEntity, UUID> {
    fun findByNameIgnoreCase(name: String): ClientJpaEntity?
    fun findByPhone(phone: String): ClientJpaEntity?
    @Query("SELECT c FROM ClientJpaEntity c WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    fun findByNameContaining(@Param("name") name: String): List<ClientJpaEntity>
    @Query("SELECT c FROM ClientJpaEntity c WHERE LOWER(c.phone) LIKE LOWER(CONCAT('%', :phone, '%'))")
    fun findByPhoneContaining(@Param("phone") phone: String): List<ClientJpaEntity>

    @Query("SELECT c.id as id, c.name as name, c.phone as phone, COUNT(o.id) as orderCount, COALESCE(SUM(o.totalAmount), 0) as totalSpent " +
           "FROM ClientJpaEntity c LEFT JOIN OrderJpaEntity o ON c.id = o.customerId " +
           "GROUP BY c.id, c.name, c.phone " +
           "ORDER BY orderCount DESC, totalSpent DESC")
    fun findSummary(): List<Array<Any>>
}
