package com.se114.cafe.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.se114.cafe.network.RetrofitClient
import com.se114.cafe.network.api.*
import com.se114.cafe.network.dto.*
import com.se114.cafe.repository.CategoryRepository
import com.se114.cafe.repository.ProductRepository
import com.se114.cafe.util.CafeDateTime
import java.io.IOException
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

internal const val MAX_PRODUCT_IMAGE_BYTES = 5 * 1024 * 1024
internal val ALLOWED_PRODUCT_IMAGE_TYPES = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")

internal class SelectedImage(
    val fileName: String,
    val contentType: String,
    val bytes: ByteArray
)

internal enum class Availability(val label: String) {
    Available("Còn bán"), SoldOut("Tạm hết"), Hidden("Đã ẩn")
}

internal val ProductResponse.status: Availability get() = when {
    !isActive -> Availability.Hidden
    isAvailable -> Availability.Available
    else -> Availability.SoldOut
}

internal data class Catalog(val products: List<ProductResponse>, val categories: List<CategoryResponse>)
internal data class DayRevenue(val date: LocalDate, val amount: BigDecimal) {
    val label: String get() = date.format(DateTimeFormatter.ofPattern("dd/MM"))
}
internal data class AdminReport(val days: List<DayRevenue>, val ranking: List<RankedProduct>)
internal data class AdminWriteState(val busy: Boolean = false, val error: String? = null, val revision: Int = 0)

internal fun adminError(e: Exception): String = when (e) {
    is IOException -> "Không kết nối được với máy chủ."
    is HttpException -> when (e.code()) {
        400 -> "Dữ liệu không hợp lệ. Vui lòng kiểm tra các trường đã nhập."
        403 -> "Tài khoản không có quyền quản trị."
        404 -> "Dữ liệu yêu cầu không còn tồn tại."
        409 -> "Dữ liệu bị trùng hoặc đã thay đổi. Vui lòng kiểm tra lại."
        413 -> "Ảnh vượt quá dung lượng cho phép (tối đa 5 MB)."
        502 -> "Không thể tải ảnh lên dịch vụ lưu trữ."
        503 -> "Dịch vụ lưu trữ ảnh chưa được cấu hình."
        else -> "Lỗi máy chủ (HTTP ${e.code()})."
    }
    is IllegalStateException -> e.message ?: "Không thể xử lý dữ liệu."
    else -> "Không đọc được phản hồi từ máy chủ."
}

internal class AdminViewModel(
    private val api: AdminApi,
    private val products: ProductRepository,
    private val categories: CategoryRepository
) : ViewModel() {
    constructor() : this(RetrofitClient.retrofit.create(AdminApi::class.java),
        ProductRepository(), CategoryRepository())

    private val mutableWrite = MutableStateFlow(AdminWriteState())
    val write = mutableWrite.asStateFlow()

    suspend fun catalog(): Catalog = coroutineScope {
        val groups = async { categories.getCategories() }
        Catalog(products.getProducts(), groups.await())
    }

    suspend fun employees() = api.users().filter { it.role == "STAFF" }

    suspend fun report(days: Int, rankingDays: Int = days, end: LocalDate = CafeDateTime.today()): AdminReport = coroutineScope {
        val ranked = async {
            api.ranking(end.minusDays(rankingDays - 1L).toString(), end.toString())
                .sortedByDescending { it.quantity }
        }
        // The backend returns one total per inclusive range. Request each day for the chart.
        val daily = (days - 1 downTo 0).map { offset ->
            val date = end.minusDays(offset.toLong())
            DayRevenue(date, api.revenue(date.toString(), date.toString()).revenue)
        }
        AdminReport(daily, ranked.await())
    }

    fun dismissError() { mutableWrite.value = mutableWrite.value.copy(error = null) }

    private fun submit(action: suspend () -> Unit) {
        if (write.value.busy) return
        mutableWrite.value = write.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                action()
                mutableWrite.value = write.value.copy(revision = write.value.revision + 1)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                val error = if (e is IOException) "Chưa xác định được kết quả lưu. Tải lại danh sách trước khi thử lại."
                            else adminError(e)
                mutableWrite.value = write.value.copy(error = error, revision = write.value.revision + 1)
            } finally {
                mutableWrite.value = write.value.copy(busy = false)
            }
        }
    }

    fun createCategory(name: String, saved: (Long) -> Unit) = submit {
        val category = categories.createCategory(CategoryRequest(name.trim()))
        saved(checkNotNull(category.id) { "Phản hồi thiếu mã danh mục. Vui lòng tải lại." })
    }

    fun saveProduct(product: ProductResponse?, name: String, categoryId: Long, status: Availability,
                    image: SelectedImage? = null, saved: (Long) -> Unit) = submit {
        val imageUrl = if (image != null) {
            val contentType = image.contentType.trim().lowercase()
            if (image.bytes.isEmpty()) {
                throw IllegalStateException("Không đọc được nội dung ảnh.")
            }
            if (image.bytes.size > MAX_PRODUCT_IMAGE_BYTES) {
                throw IllegalStateException("Ảnh vượt quá dung lượng cho phép (tối đa 5 MB).")
            }
            if (contentType !in ALLOWED_PRODUCT_IMAGE_TYPES) {
                throw IllegalStateException("Chỉ hỗ trợ ảnh JPEG, PNG và WebP.")
            }
            val safeName = image.fileName.trim().ifBlank { "product-image.jpg" }
            val body = image.bytes.toRequestBody(contentType.toMediaType())
            val part = MultipartBody.Part.createFormData("file", safeName, body)
            api.uploadImage(part).imageUrl
        } else {
            product?.imageUrl
        }
        val body = ProductRequest(categoryId, name.trim(), product?.description, imageUrl,
            isAvailable = when (status) {
                Availability.Hidden -> product?.isAvailable ?: true
                Availability.Available -> true
                Availability.SoldOut -> false
            }, isActive = status != Availability.Hidden)
        val response = if (product == null) products.createProduct(body)
                       else products.updateProduct(requireNotNull(product.id), body)
        saved(checkNotNull(response.id) { "Phản hồi thiếu mã sản phẩm. Vui lòng tải lại." })
    }

    fun saveVariant(productId: Long, variantId: Long?, request: VariantRequest, saved: () -> Unit) = submit {
        if (variantId == null) api.addVariant(productId, request)
        else api.editVariant(productId, variantId, request)
        saved()
    }

    fun removeVariant(productId: Long, variantId: Long, saved: () -> Unit) = submit {
        api.deactivateVariant(productId, variantId)
        saved()
    }

    fun createStaff(body: CreateStaff, saved: () -> Unit) = submit {
        api.createStaff(body)
        saved()
    }
}
