package com.se114.cafe

import com.se114.cafe.network.api.OrderApi
import com.se114.cafe.network.dto.*
import java.math.BigDecimal

internal class OrderTestApi : OrderApi {
    private var order: OrderResponse? = null

    override suspend fun tables() = listOf(OrderTable(3, "Bàn A"))
    override suspend fun queue(actor: Long) = listOfNotNull(order)
    override suspend fun detail(actor: Long, id: Long) = checkNotNull(order).also { check(it.id == id) }
    override suspend fun history(actor: Long) = listOfNotNull(order)
    override suspend fun counter(actor: Long, body: CreateOrder) = save(body, "STAFF")
    override suspend fun checkout(actor: Long, body: CreateOrder) = save(body, "CUSTOMER_APP")

    private fun save(body: CreateOrder, source: String): OrderResponse {
        check(body.items.isNotEmpty())
        val lines = body.items.map {
            OrderItemResponse("Cà phê sữa đá", "M", it.quantity, (35000 * it.quantity).toBigDecimal(), null)
        }
        return OrderResponse(5000000000L, "CF-123", source, body.tableId, "PENDING", "UNPAID",
            lines.sumOf { it.lineTotal }, BigDecimal.ZERO, body.note, "2026-01-01T09:00:00", lines)
            .also { order = it }
    }

    override suspend fun status(actor: Long, id: Long, body: ChangeStatus) =
        detail(actor, id).copy(orderStatus = body.status).also { order = it }

    override suspend fun pay(actor: Long, id: Long, body: ConfirmPayment): PaymentResponse {
        val unpaid = detail(actor, id)
        check(body.amount == unpaid.totalAmount && unpaid.paymentStatus == "UNPAID")
        order = unpaid.copy(paymentStatus = "PAID")
        return PaymentResponse(77, "SUCCESS")
    }
}
