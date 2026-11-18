package com.orders.alba.app.auth.infrastructure.config

import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

class DevUserDetails @JvmOverloads constructor(
    private val email: String,
    val name: String = email,
    private val authoritiesVal: Collection<GrantedAuthority> = listOf(),
    val attributes: Map<String, Any> = emptyMap()
) : UserDetails {
    override fun getUsername() = email
    override fun getPassword() = ""
    override fun getAuthorities() = authoritiesVal
    override fun isAccountNonExpired() = true
    override fun isAccountNonLocked() = true
    override fun isCredentialsNonExpired() = true
    override fun isEnabled() = true
}
