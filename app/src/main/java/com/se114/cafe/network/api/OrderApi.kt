package com.se114.cafe.network.api

import com.se114.cafe.network.dto.*
import retrofit2.http.*

internal interface OrderApi {
    @GET("api/tables/available")
    suspend fun tables(): List<OrderTable>

    @GET("api/staff/orders")
    suspend fun queue(@Header("X-User-Id") actor: Long): List<OrderResponse>

    @GET("api/staff/orders/{id}")
    suspend fun detail(@Header("X-User-Id") actor: Long, @Path("id") id: Long): OrderResponse

    @POST("api/staff/orders")
    suspend fun counter(@Header("X-User-Id") actor: Long, @Body body: CreateOrder): OrderResponse

    @PATCH("api/staff/orders/{id}/status")
    suspend fun status(@Header("X-User-Id") actor: Long, @Path("id") id: Long, @Body body: ChangeStatus): OrderResponse

    @POST("api/staff/orders/{id}/payments")
    suspend fun pay(@Header("X-User-Id") actor: Long, @Path("id") id: Long, @Body body: ConfirmPayment): PaymentResponse

    @POST("api/orders")
    suspend fun checkout(@Header("X-User-Id") actor: Long, @Body body: CreateOrder): OrderResponse

    @GET("api/orders/my")
    suspend fun history(@Header("X-User-Id") actor: Long): List<OrderResponse>
}
