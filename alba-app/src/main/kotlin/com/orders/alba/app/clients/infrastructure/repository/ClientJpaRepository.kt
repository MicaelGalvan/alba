package com.orders.alba.app.clients.infrastructure.repository

import com.orders.alba.app.clients.infrastructure.entity.ClientJpaEntity

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface ClientJpaRepository : JpaRepository<ClientJpaEntity, UUID> {
    fun findByNameIgnoreCase(name: String): ClientJpaEntity?
    @Query("SELECT c FROM ClientJpaEntity c WHERE LOWER(c.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    fun findByNameContaining(@Param("name") name: String): List<ClientJpaEntity>
}
