package com.se114.cafe.feature.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.se114.cafe.BuildConfig
import com.se114.cafe.network.RetrofitClient
import com.se114.cafe.network.api.OrderApi
import com.se114.cafe.network.dto.*
import com.se114.cafe.repository.ProductRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

internal data class OrderActionState(
    val sending: Boolean = false, val error: String? = null,
    val createdId: Long? = null, val revision: Int = 0
)

internal fun orderError(error: Exception): String = when (error) {
    is HttpException -> when (error.code()) {
        400 -> "Dữ liệu đơn hoặc phương thức thanh toán không hợp lệ."
        403 -> "Tài khoản không có quyền thực hiện thao tác này."
        404 -> "Dữ liệu yêu cầu không còn tồn tại."
        409 -> "Dữ liệu đã thay đổi. Vui lòng kiểm tra lại đơn, bàn và món."
        else -> "Lỗi máy chủ (HTTP ${error.code()})."
    }
    is IOException -> "Không kết nối được với máy chủ."
    is IllegalStateException -> error.message ?: "Thiếu cấu hình tài khoản."
    else -> "Không đọc được phản hồi từ máy chủ."
}

class OrderViewModel internal constructor(
    private val api: OrderApi, private val staffId: Long, private val customerId: Long,
    private val products: ProductRepository = ProductRepository()
) : ViewModel() {
    constructor() : this(RetrofitClient.orderApi, BuildConfig.STAFF_ID, BuildConfig.CUSTOMER_ID)

    private val mutable = MutableStateFlow(OrderActionState())
    internal val state = mutable.asStateFlow()

    private fun staff(): Long = staffId.also { check(it > 0) { "Cần cấu hình cafeStaffId của nhân viên để sử dụng đơn hàng." } }
    private fun customer(): Long = customerId.also { check(it > 0) { "Cần cấu hình cafeCustomerId của khách để sử dụng đơn hàng." } }

    internal suspend fun queue() = api.queue(staff())
    internal suspend fun detail(id: Long) = api.detail(staff(), id)
    internal suspend fun tables() = api.tables()
    internal suspend fun history() = api.history(customer())

    internal fun clearError() { mutable.value = mutable.value.copy(error = null) }
    internal fun openedOrder() { mutable.value = mutable.value.copy(createdId = null) }

    private fun submit(action: suspend () -> Unit) {
        if (mutable.value.sending) return
        mutable.value = mutable.value.copy(sending = true, error = null)
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                val message = if (error is IOException)
                    "Chưa xác định được kết quả. Kiểm tra danh sách đơn hoặc thanh toán trước khi gửi lại."
                else orderError(error)
                mutable.value = mutable.value.copy(error = message)
            } finally {
                mutable.value = mutable.value.copy(sending = false, revision = mutable.value.revision + 1)
            }
        }
    }

    internal fun create(body: CreateOrder, atCounter: Boolean, clearDraft: () -> Unit) = submit {
        val order = if (atCounter) api.counter(staff(), body) else api.checkout(customer(), body)
        check(order.id > 0L) { "Phản hồi thiếu mã đơn. Kiểm tra danh sách đơn trước khi gửi lại." }
        clearDraft()
        mutable.value = mutable.value.copy(createdId = order.id)
    }

    internal fun status(id: Long, target: String) = submit { api.status(staff(), id, ChangeStatus(target)) }

    internal fun pay(order: OrderResponse, transfer: Boolean, reference: String) = submit {
        val method = if (transfer) "BANK_TRANSFER" else "CASH"
        api.pay(staff(), order.id, ConfirmPayment(method, order.totalAmount, reference.trim().ifEmpty { null }))
    }

    internal fun availability(id: Long, available: Boolean, confirmed: (Boolean) -> Unit) = submit {
        confirmed(products.updateAvailability(id, available).isAvailable)
    }
}
