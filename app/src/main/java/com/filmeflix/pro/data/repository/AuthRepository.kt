package com.filmeflix.pro.data.repository

import com.filmeflix.pro.data.local.AppDatabase
import com.filmeflix.pro.data.local.toDomain
import com.filmeflix.pro.data.local.toEntity
import com.filmeflix.pro.data.remote.SessionManager
import com.filmeflix.pro.data.remote.RetrofitClient
import com.filmeflix.pro.data.remote.dto.LoginRequest
import com.filmeflix.pro.domain.model.AuthProvider
import com.filmeflix.pro.domain.model.Resource
import com.filmeflix.pro.domain.model.User
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val database: AppDatabase
) {
    private val userDao get() = database.userDao()
    private val authService get() = RetrofitClient.authService

    suspend fun loginWithEmail(email: String, password: String): Resource<User> {
        return try {
            val response = authService.login(LoginRequest(email, password))
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    SessionManager.saveTokens(body.token, null)

                    val user = User(
                        id = body.user.id,
                        email = body.user.email,
                        displayName = body.user.displayName,
                        photoUrl = body.user.photoUrl,
                        authProvider = AuthProvider.EMAIL
                    )

                    userDao.insertUser(user.toEntity())
                    Resource.Success(user)
                } else {
                    Resource.Error("Resposta inválida do servidor")
                }
            } else {
                Resource.Error(
                    when (response.code()) {
                        401 -> "Email ou senha incorretos"
                        429 -> "Muitas tentativas. Aguarde um momento."
                        else -> "Erro ao fazer login: ${response.message()}"
                    },
                    response.code()
                )
            }
        } catch (e: Exception) {
            Resource.Error("Erro de conexão: ${e.message}")
        }
    }

    suspend fun loginWithGoogle(idToken: String): Resource<User> {
        return try {
            val simulatedUser = User(
                id = "google_${idToken.take(8)}",
                email = "usuario@gmail.com",
                displayName = "Usuário Google",
                photoUrl = null,
                authProvider = AuthProvider.GOOGLE
            )

            SessionManager.saveTokens(
                access = "simulated_token_google_${idToken.take(8)}",
                refresh = null
            )

            userDao.insertUser(simulatedUser.toEntity())
            Resource.Success(simulatedUser)
        } catch (e: Exception) {
            Resource.Error("Erro no login com Google: ${e.message}")
        }
    }

    suspend fun getCurrentUser(): User? {
        return userDao.getCurrentUser()?.toDomain()
    }

    suspend fun isLoggedIn(): Boolean {
        return SessionManager.isAuthenticated && userDao.getCurrentUser() != null
    }

    suspend fun logout() {
        try {
            authService.logout()
        } catch (_: Exception) {
        }
        SessionManager.clearSession()
        userDao.deleteAllUsers()
    }
}
