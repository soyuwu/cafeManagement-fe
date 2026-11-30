package com.se114.cafe.network.api

import com.se114.cafe.network.dto.ProductVariantResponse
import java.math.BigDecimal
import retrofit2.http.*

internal data class StaffAccount(val id: Long, val fullName: String, val role: String)
internal data class CreateStaff(val fullName: String, val phone: String, val email: String, val password: String) {
    val role = "STAFF"
}
internal data class VariantRequest(val size: String, val price: BigDecimal, val isActive: Boolean)
internal data class RevenueResponse(val revenue: BigDecimal)
internal data class RankedProduct(val productName: String, val quantity: Long, val revenue: BigDecimal)

internal interface AdminApi {
    @GET("api/users")
    suspend fun users(): List<StaffAccount>

    @POST("api/users")
    suspend fun createStaff(@Body body: CreateStaff): StaffAccount

    @POST("api/products/{id}/variants")
    suspend fun addVariant(@Header("X-User-Id") admin: Long, @Path("id") id: Long,
                           @Body body: VariantRequest): ProductVariantResponse

    @PUT("api/products/{id}/variants/{variant}")
    suspend fun editVariant(@Header("X-User-Id") admin: Long, @Path("id") id: Long,
                            @Path("variant") variant: Long, @Body body: VariantRequest): ProductVariantResponse

    @DELETE("api/products/{id}/variants/{variant}")
    suspend fun deactivateVariant(@Header("X-User-Id") admin: Long, @Path("id") id: Long,
                                 @Path("variant") variant: Long)

    @GET("api/admin/reports/revenue")
    suspend fun revenue(@Header("X-User-Id") admin: Long, @Query("from") from: String,
                        @Query("to") to: String): RevenueResponse

    @GET("api/admin/reports/top-products")
    suspend fun ranking(@Header("X-User-Id") admin: Long, @Query("from") from: String,
                        @Query("to") to: String): List<RankedProduct>
}
