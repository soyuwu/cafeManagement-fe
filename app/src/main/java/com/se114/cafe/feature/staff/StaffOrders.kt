package com.se114.cafe.feature.staff

import androidx.lifecycle.ViewModel
import com.se114.cafe.feature.menu.*
import com.se114.cafe.network.dto.CreateOrder
import com.se114.cafe.network.dto.OrderItemRequest
import com.se114.cafe.network.dto.OrderResponse
import com.se114.cafe.repository.MenuRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

internal enum class Stage(val tab: String, val label: String, val next: String?, val action: String) {
    PENDING("Mới", "Mới", "PREPARING", "Nhận đơn · Bắt đầu pha"),
    PREPARING("Pha chế", "Đang pha", "READY", "Báo sẵn sàng"),
    READY("Sẵn sàng", "Sẵn sàng", "SERVED", "Đánh dấu đã phục vụ"),
    SERVED("", "Đã phục vụ", null, ""),
    CANCELLED("", "Đã hủy", null, "")
}

internal val OrderResponse.stage get() = Stage.valueOf(orderStatus)
internal val OrderResponse.canCollect get() = paymentStatus == "UNPAID" && stage != Stage.CANCELLED
internal val OrderResponse.canCancel get() = stage == Stage.PENDING && paymentStatus == "UNPAID"

internal enum class StaffOrderTab(val label: String) {
    NEW("Đơn mới"), PREPARING("Pha chế"), READY("Sẵn sàng"), PAYMENT("Chờ thanh toán");

    fun includes(order: OrderResponse): Boolean = when (this) {
        NEW -> order.stage == Stage.PENDING
        PREPARING -> order.stage == Stage.PREPARING
        READY -> order.stage == Stage.READY
        PAYMENT -> order.canCollect
    }
}

internal val OrderResponse.location get() = tableId?.let { "Bàn #$it" } ?: "Mang đi"
internal fun LocalDateTime.clock(): String = format(DateTimeFormatter.ofPattern("HH:mm"))

internal data class CounterDraft(
    val items: List<DraftItem> = emptyList(), val tableId: Long? = null, val note: String = ""
) {
    fun request() = CreateOrder(tableId, items.map {
        OrderItemRequest(it.productId.toLong(), it.variantId, it.quantity)
    }, note.trim().ifEmpty { null })
}


class StaffOrdersViewModel internal constructor(
    products: List<MenuProduct>, repository: MenuRepository? = null,
    private val draftStore: MutableStateFlow<CounterDraft> = MutableStateFlow(CounterDraft())
) : ViewModel() {
    constructor() : this(emptyList(), MenuRepository())

    private val mutableState = MutableStateFlow(MenuData(products,
        products.map { MenuCategory(it.categoryId, it.categoryId) }.distinct()))
    internal val state = mutableState.asStateFlow()
    internal val draft = draftStore.asStateFlow()
    internal fun editDraft(value: CounterDraft) { draftStore.value = value }
    private val menu = repository?.let(::MenuFeed)

    internal fun setAvailability(id: String, available: Boolean) = mutableState.update { menu ->
        menu.copy(products = menu.products.map { if (it.id == id) it.copy(available = available) else it })
    }

    internal suspend fun refreshProducts() {
        val catalog = menu?.snapshot() ?: return
        mutableState.value = catalog
    }

    internal suspend fun refreshAvailability() {
        val catalog = menu?.availability(state.value) ?: return
        mutableState.value = catalog
    }
}
