package com.filmeflix.pro.domain.model

data class User(
    val id: String,
    val email: String,
    val displayName: String,
    val photoUrl: String?,
    val authProvider: AuthProvider
)

enum class AuthProvider {
    EMAIL,
    GOOGLE,
    APPLE
}
