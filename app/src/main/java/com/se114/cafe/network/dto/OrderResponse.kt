package com.se114.cafe.network.dto

import java.math.BigDecimal

internal data class OrderTable(val id: Long, val name: String)
internal data class CreateOrder(val tableId: Long?, val items: List<OrderItemRequest>, val note: String?)
internal data class OrderItemRequest(val productId: Long, val variantId: Long, val quantity: Int)
internal data class ChangeStatus(val status: String)
internal data class ConfirmPayment(val method: String, val amount: BigDecimal, val referenceCode: String?)
internal data class PaymentResponse(val id: Long, val status: String)

internal data class OrderResponse(
    val id: Long, val orderCode: String, val orderSource: String, val tableId: Long?,
    val orderStatus: String, val paymentStatus: String, val totalAmount: BigDecimal,
    val discountAmount: BigDecimal, val note: String?, val createdAt: String,
    val items: List<OrderItemResponse>
)

internal data class OrderItemResponse(
    val productName: String, val variantName: String, val quantity: Int,
    val lineTotal: BigDecimal, val note: String?
)
