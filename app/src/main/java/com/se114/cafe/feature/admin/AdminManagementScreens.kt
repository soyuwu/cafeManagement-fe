package com.se114.cafe.feature.admin

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.network.api.CreateStaff
import com.se114.cafe.network.api.StaffAccount
import com.se114.cafe.network.api.VariantRequest
import com.se114.cafe.network.dto.ProductResponse
import com.se114.cafe.ui.components.CafeDropdown
import com.se114.cafe.ui.components.CafeSegmentedRow
import com.se114.cafe.ui.components.CafeStatusTone
import com.se114.cafe.ui.components.CafeTextField
import com.se114.cafe.ui.components.ProductImage
import com.se114.cafe.ui.components.StatusBadge
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ProductsScreen(catalog: Catalog, list: LazyListState, model: AdminViewModel) {
    val products = catalog.products
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf<Availability?>(null) }
    var editor by rememberSaveable { mutableStateOf<Long?>(null) }
    var sizesFor by rememberSaveable { mutableStateOf<Long?>(null) }
    val visible = products.filter {
        it.name.contains(query.trim(), ignoreCase = true) && (filter == null || it.status == filter)
    }
    ManagementList(
        kind = "sản phẩm",
        total = products.size,
        entries = visible,
        list = list,
        query = query,
        changeQuery = { query = it },
        id = { requireNotNull(it.id) },
        name = ProductResponse::name,
        add = { editor = 0L },
        edit = { editor = it.id },
        extraAction = { product -> TextButton({ sizesFor = product.id }) { Text("Kích cỡ") } },
        filters = { reset ->
            CafeSegmentedRow(
                options = listOf(null) + Availability.entries,
                selected = filter,
                label = { it?.label ?: "Tất cả" },
                onSelect = { status ->
                    filter = status
                    reset()
                },
                modifier = Modifier.fillMaxWidth(),
                compact = true
            )
        }
    ) { product ->
        Muted(catalog.categories.firstOrNull { it.id == product.categoryId }?.name.orEmpty())
        Text(product.name, style = MaterialTheme.typography.titleMedium)
        product.minPrice?.let {
            Text("Từ ${dong(it)}", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMedium)
        }
        val sizes = product.variants.orEmpty().filter { it.isActive }.joinToString { it.size }
        Muted(if (sizes.isEmpty()) "Chưa có kích cỡ đang bán" else "Kích cỡ: $sizes")
        StatusBadge(
            label = product.status.label,
            tone = when (product.status) {
                Availability.Available -> CafeStatusTone.Success
                Availability.SoldOut -> CafeStatusTone.Warning
                Availability.Hidden -> CafeStatusTone.Neutral
            }
        )
    }
    editor?.let { id ->
        val product = products.find { it.id == id }
        if (id == 0L || product != null) key(id) {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var name by rememberSaveable { mutableStateOf(product?.name.orEmpty()) }
            var categoryId by rememberSaveable { mutableStateOf(product?.categoryId) }
            var status by rememberSaveable { mutableStateOf(product?.status ?: Availability.Available) }
            var selectedImageUri by rememberSaveable { mutableStateOf<String?>(null) }
            var imageError by rememberSaveable { mutableStateOf<String?>(null) }
            var readingImage by remember { mutableStateOf(false) }
            var addingCategory by rememberSaveable { mutableStateOf(false) }
            val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
                if (uri != null) {
                    selectedImageUri = uri.toString()
                    imageError = null
                }
            }
            val category = catalog.categories.find { it.id == categoryId }
            Editor(
                title = if (product == null) "Thêm sản phẩm" else "Chỉnh sửa sản phẩm",
                valid = !readingImage && name.isNotBlank() && category?.id != null,
                dismiss = { editor = null },
                save = {
                    val targetCategoryId = requireNotNull(category?.id)
                    val uriText = selectedImageUri
                    if (uriText == null) {
                        model.saveProduct(product, name, targetCategoryId, status) { savedId ->
                            editor = null
                            if (product == null) sizesFor = savedId
                        }
                    } else {
                        readingImage = true
                        imageError = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                runCatching { readSelectedImage(context, Uri.parse(uriText)) }
                            }
                            readingImage = false
                            result.onSuccess { image ->
                                model.saveProduct(product, name, targetCategoryId, status, image) { savedId ->
                                    editor = null
                                    if (product == null) sizesFor = savedId
                                }
                            }.onFailure { error ->
                                imageError = error.message ?: "Không đọc được ảnh đã chọn."
                            }
                        }
                    }
                }
            ) {
                EditField("Tên sản phẩm", name) { name = it }
                Text("Ảnh sản phẩm", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProductImage(selectedImageUri ?: product?.imageUrl, Modifier.size(64.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton({
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Text(if (selectedImageUri == null && product?.imageUrl.isNullOrBlank()) "Chọn ảnh" else "Đổi ảnh")
                        }
                        if (selectedImageUri != null) {
                            TextButton({
                                selectedImageUri = null
                                imageError = null
                            }) { Text("Bỏ ảnh đã chọn") }
                        }
                    }
                }
                Muted("Hỗ trợ JPEG, PNG, WebP (tối đa 5 MB).")
                imageError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                CafeDropdown(
                    selectedLabel = category?.name ?: "Chọn danh mục",
                    items = catalog.categories,
                    itemLabel = { it.name },
                    onSelect = { categoryId = it.id },
                    modifier = Modifier.fillMaxWidth(),
                    selectedItem = category,
                    label = "Danh mục",
                    extraItems = { dismiss ->
                        DropdownMenuItem(
                            text = { Text("Thêm danh mục") },
                            onClick = {
                                dismiss()
                                addingCategory = true
                            }
                        )
                    }
                )
                if (catalog.categories.isEmpty()) Muted("Chưa có danh mục để thêm sản phẩm.")
                if (product == null) Muted("Lưu sản phẩm để thêm kích cỡ và giá.")
                Text("Trạng thái", style = MaterialTheme.typography.labelLarge)
                CafeSegmentedRow(
                    options = Availability.entries,
                    selected = status,
                    label = { it.label },
                    onSelect = { status = it },
                    modifier = Modifier.fillMaxWidth(),
                    compact = true
                )
            }
            if (addingCategory) {
                var categoryName by rememberSaveable { mutableStateOf("") }
                Editor("Thêm danh mục", categoryName.isNotBlank(), { addingCategory = false }, {
                    model.createCategory(categoryName) {
                        categoryId = it
                        addingCategory = false
                    }
                }) { EditField("Tên danh mục", categoryName) { categoryName = it } }
            }
        }
    }
    products.find { it.id == sizesFor }?.let { product ->
        VariantEditor(product, model) { sizesFor = null }
    }
}

@Composable
private fun VariantEditor(product: ProductResponse, model: AdminViewModel, close: () -> Unit) {
    val productId = requireNotNull(product.id)
    var editing by rememberSaveable(productId) { mutableStateOf<Long?>(null) }
    var removing by rememberSaveable(productId) { mutableStateOf<Long?>(null) }
    val variants = product.variants.orEmpty()
    val removingVariant = variants.find { it.id == removing }
    if (removingVariant != null) {
        AlertDialog(
            onDismissRequest = { removing = null },
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            title = { Text("Ngừng bán kích cỡ?") },
            text = { Text("Ngừng bán kích cỡ ${removingVariant.size} của ${product.name}?") },
            confirmButton = { TextButton({ model.removeVariant(productId, removingVariant.id) { removing = null } }) { Text("Ngừng bán") } },
            dismissButton = { TextButton({ removing = null }) { Text("Hủy") } }
        )
    } else if (editing != null) {
        val variant = variants.find { it.id == editing }
        var size by rememberSaveable(editing) { mutableStateOf(variant?.size.orEmpty()) }
        var price by rememberSaveable(editing) { mutableStateOf(variant?.price?.toPlainString().orEmpty()) }
        val amount = price.replace(',', '.').toBigDecimalOrNull()
        Editor(
            title = if (variant == null) "Thêm kích cỡ" else "Chỉnh sửa kích cỡ",
            valid = size.isNotBlank() && amount != null && amount.signum() > 0 && amount.scale() in 0..2,
            dismiss = { editing = null },
            save = {
                model.saveVariant(productId, variant?.id, VariantRequest(size.trim(), requireNotNull(amount), true)) { editing = null }
            }
        ) {
            EditField("Kích cỡ", size) { size = it }
            EditField("Giá (đ)", price, KeyboardType.Decimal) { price = it }
            if (variant?.isActive == false) Muted("Lưu để bán lại kích cỡ này.")
        }
    } else {
        AlertDialog(
            onDismissRequest = close,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            title = { Text("Kích cỡ · ${product.name}") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (variants.isEmpty()) Muted("Chưa có kích cỡ.")
                    variants.forEach { variant ->
                        Text("${variant.size} · ${dong(variant.price)}")
                        Row {
                            TextButton({ editing = variant.id }) { Text(if (variant.isActive) "Chỉnh sửa" else "Bán lại") }
                            if (variant.isActive) TextButton({ removing = variant.id }) { Text("Ngừng bán") }
                        }
                    }
                    TextButton({ editing = 0L }) { Text("Thêm kích cỡ") }
                }
            },
            confirmButton = { TextButton(close) { Text("Đóng") } }
        )
    }
}

@Composable
internal fun EmployeesScreen(employees: List<StaffAccount>, list: LazyListState, model: AdminViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    ManagementList(
        kind = "nhân viên",
        total = employees.size,
        entries = employees.filter { it.fullName.contains(query.trim(), ignoreCase = true) },
        list = list,
        query = query,
        changeQuery = { query = it },
        id = StaffAccount::id,
        name = StaffAccount::fullName,
        add = { adding = true },
        searchIcon = true
    ) { employee ->
        Text(employee.fullName, style = MaterialTheme.typography.titleMedium)
        Muted("Nhân viên")
    }
    if (adding) {
        var name by rememberSaveable { mutableStateOf("") }
        var phone by rememberSaveable { mutableStateOf("") }
        var email by rememberSaveable { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        Editor(
            title = "Thêm nhân viên",
            valid = name.isNotBlank() && phone.isNotBlank() &&
                android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() && password.isNotBlank(),
            dismiss = { adding = false },
            save = {
                model.createStaff(CreateStaff(name.trim(), phone.trim(), email.trim(), password)) { adding = false }
            }
        ) {
            EditField("Họ và tên", name) { name = it }
            EditField("Số điện thoại", phone, KeyboardType.Phone) { phone = it }
            EditField("Email", email, KeyboardType.Email) { email = it }
            EditField("Mật khẩu", password, KeyboardType.Password) { password = it }
        }
    }
}

@Composable
private fun <T> ManagementList(
    kind: String,
    total: Int,
    entries: List<T>,
    list: LazyListState,
    query: String,
    changeQuery: (String) -> Unit,
    id: (T) -> Long,
    name: (T) -> String,
    add: () -> Unit,
    edit: ((T) -> Unit)? = null,
    extraAction: @Composable (T) -> Unit = {},
    searchIcon: Boolean = false,
    filters: @Composable (() -> Unit) -> Unit = {},
    details: @Composable ColumnScope.(T) -> Unit
) {
    var selection by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = entries.firstOrNull { id(it) == selection }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val reset: () -> Unit = {
        selection = null
        scope.launch { list.scrollToItem(0) }
    }
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Spacer(Modifier.height(4.dp))
        CafeTextField(
            value = query,
            onValueChange = {
                changeQuery(it)
                reset()
            },
            modifier = Modifier.fillMaxWidth(),
            label = "Tìm $kind",
            leadingIcon = if (searchIcon) { { Icon(Icons.Outlined.Search, null) } } else null
        )
        filters(reset)
        HorizontalDivider()
        if (selected != null) {
            Text("Đã chọn: ${name(selected)}", style = MaterialTheme.typography.bodyMedium)
            Row {
                if (edit != null) TextButton(onClick = { edit(selected) }) { Text("Chỉnh sửa", color = colors.secondary) }
                extraAction(selected)
                TextButton(onClick = { selection = null }) { Text("Bỏ chọn", color = colors.onSurfaceVariant) }
            }
        }
    }
    LazyColumn(state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Danh sách $kind", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = add,
                        modifier = Modifier.size(48.dp),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Outlined.Add, "Thêm $kind")
                    }
                }
                Muted("Hiển thị ${entries.size} / $total $kind")
            }
        }
        if (entries.isEmpty()) item { Muted("Không tìm thấy $kind.") }
        items(entries, key = { id(it) }) { entry ->
            val active = id(entry) == selection
            Panel(active = active, click = { selection = id(entry) }) {
                details(entry)
                if (active) Text("Đã chọn", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun Editor(
    title: String,
    valid: Boolean,
    dismiss: () -> Unit,
    save: () -> Unit,
    fields: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(
        onDismissRequest = dismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = fields)
        },
        confirmButton = { Button(save, enabled = valid, shape = MaterialTheme.shapes.medium) { Text("Lưu") } },
        dismissButton = { TextButton(dismiss) { Text("Hủy") } }
    )
}

@Composable
private fun EditField(label: String, value: String, type: KeyboardType = KeyboardType.Text, change: (String) -> Unit) =
    CafeTextField(
        value = value,
        onValueChange = change,
        modifier = Modifier.fillMaxWidth(),
        label = label,
        visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = type)
    )

private fun readSelectedImage(context: Context, uri: Uri): SelectedImage {
    val resolver = context.contentResolver
    val contentType = resolver.getType(uri)?.trim()?.lowercase()
        ?: throw IllegalStateException("Không xác định được định dạng ảnh.")
    if (contentType !in ALLOWED_PRODUCT_IMAGE_TYPES) {
        throw IllegalStateException("Chỉ hỗ trợ ảnh JPEG, PNG và WebP.")
    }
    val fileName = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }?.takeIf { it.isNotBlank() } ?: "product-image.${contentType.substringAfter('/')}"

    val bytes = resolver.openInputStream(uri)?.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            out.write(buffer, 0, read)
            if (out.size() > MAX_PRODUCT_IMAGE_BYTES) {
                throw IllegalStateException("Ảnh vượt quá dung lượng cho phép (tối đa 5 MB).")
            }
        }
        out.toByteArray()
    } ?: throw IllegalStateException("Không đọc được ảnh đã chọn.")

    if (bytes.isEmpty()) throw IllegalStateException("Ảnh đã chọn bị trống.")
    return SelectedImage(fileName, contentType, bytes)
}
