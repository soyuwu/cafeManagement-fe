package com.se114.cafe.network.api

import com.se114.cafe.network.dto.AuthRequest
import com.se114.cafe.network.dto.AuthResponse
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.GET

data class RegisterRequest(val fullName: String, val phone: String, val email: String, val password: String)

interface AuthApi {
    @POST("api/auth/login")
    suspend fun login(
        @Body request: AuthRequest
    ): AuthResponse

    @GET("api/auth/me")
    suspend fun me(): AuthResponse

    @POST("api/auth/logout")
    suspend fun logout()

    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequest): AuthResponse
}
