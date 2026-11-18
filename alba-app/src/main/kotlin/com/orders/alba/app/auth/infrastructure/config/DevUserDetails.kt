package com.orders.alba.app.auth.infrastructure.config

import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

class DevUserDetails(
    private val usernameVal: String,
    private val passwordVal: String,
    private val authoritiesVal: Collection<GrantedAuthority>,
    val attributes: Map<String, Any>
) : UserDetails {
    override fun getUsername() = usernameVal
    override fun getPassword() = passwordVal
    override fun getAuthorities() = authoritiesVal
    override fun isAccountNonExpired() = true
    override fun isAccountNonLocked() = true
    override fun isCredentialsNonExpired() = true
    override fun isEnabled() = true
}
