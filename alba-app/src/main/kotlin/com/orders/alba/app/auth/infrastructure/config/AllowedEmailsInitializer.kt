package com.orders.alba.app.auth.infrastructure.config

import com.orders.alba.app.auth.infrastructure.entity.AllowedUserJpaEntity
import com.orders.alba.app.auth.infrastructure.repository.AllowedUserJpaRepository
import jakarta.persistence.EntityManager
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

@Component
class AllowedEmailsInitializer(
    private val jpaRepository: AllowedUserJpaRepository,
    private val entityManager: EntityManager
) : ApplicationRunner {

    companion object {
        const val PROP = "alba.allowed-emails"
    }

    @Transactional
    override fun run(args: ApplicationArguments) {
        val emailsProp = args.nonOptionArgs.joinToString(",")
        val emails = emailsProp.ifBlank {
            System.getenv("ALBA_ALLOWED_EMAILS") ?: ""
        }

        if (emails.isBlank()) {
            println("[$PROP] No allowed emails configured - whitelist is disabled")
            return
        }

        val countBefore = jpaRepository.count().toInt()
        val emailList = emails.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }

        for (email in emailList) {
            if (!jpaRepository.existsByEmail(email)) {
                val name = email.split("@").first().replaceFirstChar { it.uppercase() }
                val entity = AllowedUserJpaEntity(email = email, name = name)
                entityManager.persist(entity)
                println("[$PROP] Added allowed user: $email")
            }
        }

        val countAfter = jpaRepository.count().toInt()
        println("[$PROP] Allowed users in DB: $countAfter (added ${countAfter - countBefore} new)")
    }
}
