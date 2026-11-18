package com.orders.alba.app.auth.infrastructure.adapter

import com.orders.alba.app.auth.domain.AllowedUser
import com.orders.alba.app.auth.domain.AllowedUserRepository
import com.orders.alba.app.auth.infrastructure.entity.AllowedUserJpaEntity
import com.orders.alba.app.auth.infrastructure.repository.AllowedUserJpaRepository
import org.springframework.stereotype.Component

@Component
class AllowedUserRepositoryAdapter(
    private val jpaRepository: AllowedUserJpaRepository
) : AllowedUserRepository {

    override fun findByEmail(email: String): AllowedUser? {
        return jpaRepository.findByEmail(email)?.toDomain()
    }

    override fun existsByEmail(email: String): Boolean {
        return jpaRepository.existsByEmail(email)
    }

    override fun count(): Long? {
        return jpaRepository.count()
    }
}
