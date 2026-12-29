package com.se114.cafe.network

import com.se114.cafe.network.api.OrderApi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import android.content.Context
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request

object RetrofitClient {
    val session = SessionStore()

    fun initialize(context: Context) {
        val preferences = context.getSharedPreferences("auth_session", Context.MODE_PRIVATE)
        session.initialize(BASE_URL.toHttpUrl(), preferences.getString("cookie", null)) { value ->
            preferences.edit().apply { if (value == null) remove("cookie") else putString("cookie", value) }.apply()
        }
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(session)
        .addInterceptor(SessionInterceptor(session))
        .build()

    private const val BASE_URL =
        "http://10.0.2.2:8080/"

    val retrofit: Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()

    internal val staffOrderRealtime = StaffOrderRealtimeClient(
        client,
        Request.Builder()
            .url(BASE_URL.toHttpUrl().newBuilder().addPathSegments("ws/staff/orders").build())
            .build()
    )
    internal val adminRealtime = AdminRealtimeClient(
        client,
        Request.Builder()
            .url(BASE_URL.toHttpUrl().newBuilder().addPathSegments("ws/admin/events").build())
            .build()
    )

    // Order creation and payment have no idempotency key on the backend.
    internal val orderApi: OrderApi = retrofit.newBuilder()
        .client(client.newBuilder().retryOnConnectionFailure(false).build())
        .build()
        .create(OrderApi::class.java)
}
