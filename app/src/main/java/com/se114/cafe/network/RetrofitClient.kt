package com.se114.cafe.network

import com.se114.cafe.network.api.OrderApi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    private const val BASE_URL =
        "http://10.0.2.2:8080/"

    val retrofit: Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(
                GsonConverterFactory.create()
            )
            .build()

    // Order creation and payment have no idempotency key on the backend.
    internal val orderApi: OrderApi = retrofit.newBuilder()
        .client(OkHttpClient.Builder().retryOnConnectionFailure(false).build())
        .build()
        .create(OrderApi::class.java)
}
