package com.se114.cafe.feature.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.network.api.*
import com.se114.cafe.network.dto.ProductResponse
import kotlinx.coroutines.launch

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
        "sản phẩm", products.size, visible, list, query, { query = it },
        { requireNotNull(it.id) }, ProductResponse::name, { editor = 0L }, { editor = it.id },
        extraAction = { product -> TextButton({ sizesFor = product.id }) { Text("Kích cỡ") } },
        filters = { reset ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf(null) + Availability.entries).forEach { status ->
                    Filter(status?.label ?: "Tất cả", filter == status, Modifier.weight(1f)) {
                        filter = status
                        reset()
                    }
                }
            }
        }
    ) { product ->
        Muted(catalog.categories.firstOrNull { it.id == product.categoryId }?.name.orEmpty())
        Text(product.name, style = MaterialTheme.typography.titleMedium)
        product.minPrice?.let { Text("Từ ${dong(it)}", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleMedium) }
        val sizes = product.variants.orEmpty().filter { it.isActive }.joinToString { it.size }
        Muted(if (sizes.isEmpty()) "Chưa có kích cỡ đang bán" else "Kích cỡ: $sizes")
        val available = product.status == Availability.Available
        Surface(
            shape = MaterialTheme.shapes.small,
            color = if (available) Color(0xFFDDEBDD) else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (available) Color(0xFF2F5D3A) else MaterialTheme.colorScheme.onSurfaceVariant
        ) {
            Text(product.status.label, Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
        }
    }
    editor?.let { id ->
        val product = products.find { it.id == id }
        if (id == 0L || product != null) key(id) {
            var name by rememberSaveable { mutableStateOf(product?.name.orEmpty()) }
            var categoryId by rememberSaveable { mutableStateOf(product?.categoryId) }
            var status by rememberSaveable { mutableStateOf(product?.status ?: Availability.Available) }
            var expanded by remember { mutableStateOf(false) }
            var addingCategory by rememberSaveable { mutableStateOf(false) }
            val category = catalog.categories.find { it.id == categoryId }
            Editor(if (product == null) "Thêm sản phẩm" else "Chỉnh sửa sản phẩm",
                name.isNotBlank() && category?.id != null, { editor = null }, {
                    model.saveProduct(product, name, requireNotNull(category?.id), status) { savedId ->
                        editor = null
                        if (product == null) sizesFor = savedId
                    }
                }) {
                EditField("Tên sản phẩm", name) { name = it }
                Box {
                    OutlinedButton({ expanded = true }, Modifier.fillMaxWidth()) {
                        Text(category?.name ?: "Chọn danh mục")
                    }
                    DropdownMenu(expanded, { expanded = false }) {
                        catalog.categories.forEach {
                            DropdownMenuItem(text = { Text(it.name) }, onClick = { categoryId = it.id; expanded = false })
                        }
                        DropdownMenuItem(text = { Text("Thêm danh mục") }, onClick = {
                            expanded = false
                            addingCategory = true
                        })
                    }
                }
                if (catalog.categories.isEmpty()) Muted("Chưa có danh mục để thêm sản phẩm.")
                if (product == null) Muted("Lưu sản phẩm để thêm kích cỡ và giá.")
                Text("Trạng thái", style = MaterialTheme.typography.labelLarge)
                Availability.entries.forEach { option ->
                    Filter(option.label, status == option, Modifier.fillMaxWidth()) { status = option }
                }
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
        AlertDialog(onDismissRequest = { removing = null }, title = { Text("Ngừng bán kích cỡ?") },
            text = { Text("Ngừng bán kích cỡ ${removingVariant.size} của ${product.name}?") },
            confirmButton = { TextButton({ model.removeVariant(productId, removingVariant.id) { removing = null } }) { Text("Ngừng bán") } },
            dismissButton = { TextButton({ removing = null }) { Text("Hủy") } })
    } else if (editing != null) {
        val variant = variants.find { it.id == editing }
        var size by rememberSaveable(editing) { mutableStateOf(variant?.size.orEmpty()) }
        var price by rememberSaveable(editing) { mutableStateOf(variant?.price?.toPlainString().orEmpty()) }
        val amount = price.replace(',', '.').toBigDecimalOrNull()
        Editor(if (variant == null) "Thêm kích cỡ" else "Chỉnh sửa kích cỡ",
            size.isNotBlank() && amount != null && amount.signum() > 0 && amount.scale() in 0..2,
            { editing = null }, {
                model.saveVariant(productId, variant?.id, VariantRequest(size.trim(), requireNotNull(amount), true)) { editing = null }
            }) {
            EditField("Kích cỡ", size) { size = it }
            EditField("Giá (đ)", price, KeyboardType.Decimal) { price = it }
            if (variant?.isActive == false) Muted("Lưu để bán lại kích cỡ này.")
        }
    } else {
        AlertDialog(onDismissRequest = close, title = { Text("Kích cỡ · ${product.name}") },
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
            }, confirmButton = { TextButton(close) { Text("Đóng") } })
    }
}

@Composable
internal fun EmployeesScreen(employees: List<StaffAccount>, list: LazyListState, model: AdminViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    ManagementList(
        "nhân viên", employees.size, employees.filter { it.fullName.contains(query.trim(), ignoreCase = true) },
        list, query, { query = it }, StaffAccount::id, StaffAccount::fullName, { adding = true }, searchIcon = true
    ) { employee ->
        Text(employee.fullName, style = MaterialTheme.typography.titleMedium)
        Muted("Nhân viên")
    }
    if (adding) {
        var name by rememberSaveable { mutableStateOf("") }
        var phone by rememberSaveable { mutableStateOf("") }
        var email by rememberSaveable { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        Editor("Thêm nhân viên", name.isNotBlank() && phone.isNotBlank() &&
            android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() && password.isNotBlank(),
            { adding = false }, {
                model.createStaff(CreateStaff(name.trim(), phone.trim(), email.trim(), password)) { adding = false }
            }) {
            EditField("Họ và tên", name) { name = it }
            EditField("Số điện thoại", phone, KeyboardType.Phone) { phone = it }
            EditField("Email", email, KeyboardType.Email) { email = it }
            EditField("Mật khẩu", password, KeyboardType.Password) { password = it }
        }
    }
}

@Composable
private fun <T> ManagementList(
    kind: String, total: Int, entries: List<T>, list: LazyListState, query: String,
    changeQuery: (String) -> Unit, id: (T) -> Long, name: (T) -> String, add: () -> Unit, edit: ((T) -> Unit)? = null,
    extraAction: @Composable (T) -> Unit = {}, searchIcon: Boolean = false,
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
        OutlinedTextField(
            query, {
                changeQuery(it)
                reset()
            }, Modifier.fillMaxWidth(),
            label = { Text("Tìm $kind") },
            leadingIcon = if (searchIcon) { { Icon(Icons.Outlined.Search, null) } } else null,
            singleLine = true, shape = MaterialTheme.shapes.medium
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
                    Button(add, Modifier.size(48.dp), shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(0.dp)) {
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
private fun Editor(title: String, valid: Boolean, dismiss: () -> Unit, save: () -> Unit, fields: @Composable ColumnScope.() -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = fields)
        },
        confirmButton = { Button(save, enabled = valid) { Text("Lưu") } },
        dismissButton = { TextButton(dismiss) { Text("Hủy") } }
    )
}

@Composable
private fun EditField(label: String, value: String, type: KeyboardType = KeyboardType.Text, change: (String) -> Unit) {
    OutlinedTextField(value, change, Modifier.fillMaxWidth(), label = { Text(label) },
        visualTransformation = if (type == KeyboardType.Password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = type), singleLine = true)
}
