package com.filmeflix.pro.data.remote

import com.filmeflix.pro.data.remote.dto.LoginRequest
import com.filmeflix.pro.data.remote.dto.LoginResponse
import com.filmeflix.pro.data.remote.dto.RefreshTokenRequest
import com.filmeflix.pro.data.remote.dto.RefreshTokenResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthService {

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequest): Response<RefreshTokenResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>
}
