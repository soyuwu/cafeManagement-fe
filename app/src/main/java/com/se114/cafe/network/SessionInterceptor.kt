package com.se114.cafe.network

import okhttp3.Interceptor
import okhttp3.Response

internal class SessionInterceptor(private val session: SessionStore) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val generation = session.generation
        val response = chain.proceed(chain.request().newBuilder().header("X-Cafe-Client", "android").build())
        if (response.code == 401) session.clear(generation)
        return response
    }
}
