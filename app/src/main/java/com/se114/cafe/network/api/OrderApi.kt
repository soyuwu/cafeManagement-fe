package com.se114.cafe.network.api

import com.se114.cafe.network.dto.*
import retrofit2.http.*

internal interface OrderApi {
    @GET("api/tables/available")
    suspend fun tables(): List<OrderTable>

    @GET("api/staff/orders")
    suspend fun queue(): List<OrderResponse>

    @GET("api/staff/orders/{id}")
    suspend fun detail(@Path("id") id: Long): OrderResponse

    @POST("api/staff/orders")
    suspend fun counter(@Body body: CreateOrder): OrderResponse

    @PATCH("api/staff/orders/{id}/status")
    suspend fun status(@Path("id") id: Long, @Body body: ChangeStatus): OrderResponse

    @POST("api/staff/orders/{id}/payments")
    suspend fun pay(@Path("id") id: Long, @Body body: ConfirmPayment): PaymentResponse

    @POST("api/orders")
    suspend fun checkout(@Body body: CreateOrder): OrderResponse

    @GET("api/orders/my")
    suspend fun history(): List<OrderResponse>
}
