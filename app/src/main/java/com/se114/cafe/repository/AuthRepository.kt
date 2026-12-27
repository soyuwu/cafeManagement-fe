package com.se114.cafe.repository

import com.se114.cafe.network.RetrofitClient
import com.se114.cafe.network.SessionStore
import com.se114.cafe.network.api.AuthApi
import com.se114.cafe.network.api.RegisterRequest
import com.se114.cafe.network.dto.AuthRequest
import retrofit2.HttpException

class AuthRepository(
    private val api: AuthApi = RetrofitClient.retrofit.create(AuthApi::class.java),
    val session: SessionStore = RetrofitClient.session
) {
    suspend fun restore() {
        if (!session.hasSession()) return
        try {
            session.authenticated(api.me())
        } catch (error: HttpException) {
            if (error.code() == 401) session.clear() else throw error
        }
    }

    suspend fun login(email: String, password: String) {
        session.authenticated(api.login(AuthRequest(email.trim(), password)))
    }

    suspend fun register(body: RegisterRequest) = api.register(body)

    suspend fun logout() {
        try { api.logout() } catch (error: HttpException) {
            if (error.code() != 401) throw error
        }
        session.clear()
    }
}
