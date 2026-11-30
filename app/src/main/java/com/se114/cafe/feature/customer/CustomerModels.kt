package com.se114.cafe.feature.customer

import java.math.BigDecimal
import com.se114.cafe.network.dto.OrderResponse
import com.se114.cafe.feature.staff.Stage
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

enum class OrderStepStatus {
    COMPLETED, // Đã xong (icon check xanh)
    CURRENT,   // Đang xử lý (chấm tròn xanh active)
    UPCOMING   // Chưa tới (vòng tròn xám)
}

data class OrderTimelineStep(
    val title: String,
    val subtitle: String? = null,
    val time: String? = null,
    val status: OrderStepStatus
)

data class OrderItemSummary(
    val name: String,
    val quantity: Int,
    val size: String,
    val price: BigDecimal
)

data class ActiveOrder(
    val orderCode: String,
    val table: String,
    val orderTime: String,
    val paymentStatus: String,
    val steps: List<OrderTimelineStep>,
    val items: List<OrderItemSummary>,
    val totalPrice: BigDecimal,
    val canCancel: Boolean
)

data class PastOrder(
    val orderCode: String,
    val itemCount: Int,
    val dateFormatted: String,
    val totalPrice: BigDecimal,
    val paymentStatus: String = "Đã thanh toán"
)

private val OrderResponse.paymentLabel get() = when (paymentStatus) {
    "PAID" -> "Đã thanh toán"
    "UNPAID" -> "Chưa thanh toán"
    "REFUNDED" -> "Đã hoàn tiền"
    else -> paymentStatus
}

internal fun OrderResponse.activeCard(): ActiveOrder {
    val stages = listOf(Stage.PENDING, Stage.PREPARING, Stage.READY, Stage.SERVED)
    val current = stages.indexOfFirst { it.name == orderStatus }
    val steps = stages.mapIndexed { index, stage ->
        val progress = when {
            index < current -> OrderStepStatus.COMPLETED
            index == current -> OrderStepStatus.CURRENT
            else -> OrderStepStatus.UPCOMING
        }
        OrderTimelineStep(stage.label, status = progress)
    }
    return ActiveOrder(orderCode, tableId?.let { "Bàn #$it" } ?: "Mang đi",
        LocalDateTime.parse(createdAt).format(DateTimeFormatter.ofPattern("HH:mm")), paymentLabel, steps,
        items.map { OrderItemSummary(it.productName, it.quantity, it.variantName, it.lineTotal) }, totalAmount, false)
}

internal fun OrderResponse.pastCard() = PastOrder(orderCode, items.sumOf { it.quantity },
    LocalDateTime.parse(createdAt).format(DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm")),
    totalAmount, "${Stage.valueOf(orderStatus).label} · $paymentLabel")
