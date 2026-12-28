package com.se114.cafe.feature.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.MenuCatalog
import com.se114.cafe.feature.menu.MenuCategory
import com.se114.cafe.feature.menu.MenuProduct
import com.se114.cafe.feature.menu.MenuSelectionDialog
import com.se114.cafe.ui.components.CafeLoadFeedback
import com.se114.cafe.ui.components.LoadStatus
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.feature.menu.rememberMenuSync
import com.se114.cafe.feature.order.TablePicker
import com.se114.cafe.network.dto.OrderTable
import com.se114.cafe.ui.components.CafeTextField
import com.se114.cafe.ui.components.StatusBadge

@Composable
internal fun CounterOrderScreen(
    products: List<MenuProduct>,
    categories: List<MenuCategory>,
    refreshProducts: suspend () -> Unit,
    refreshAvailability: suspend () -> Unit,
    back: () -> Unit,
    order: CounterDraft,
    tables: List<OrderTable>,
    update: (CounterDraft) -> Unit,
    revision: Int = 0,
    tableStatus: LoadStatus = LoadStatus.Ready,
    retryTables: () -> Unit = {},
    create: () -> Unit
) {
    val sync = rememberMenuSync(refreshProducts, refreshAvailability, revision)
    var selectedCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val category = selectedCategory?.takeIf { id -> categories.any { it.id == id } } ?: categories.firstOrNull()?.id
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val draft = order.items
    var replacing by rememberSaveable { mutableStateOf<Long?>(null) }
    val byId = products.associateBy { it.id }
    val rows = draft.map { it.resolve(byId[it.productId]) }
    val lines = rows.mapNotNull { it.line }
    val subtotal = rows.sumOf { it.amount }

    Scaffold(
        snackbarHost = {
            CafeLoadFeedback(LoadStatus.combine(sync.status, tableStatus)) {
                if (sync.status == LoadStatus.Failed) sync.retry()
                if (tableStatus == LoadStatus.Failed) retryTables()
            }
        },
        topBar = { StaffHeader("Tạo đơn tại quầy", back) }
    ) { padding ->
        // On compact windows the entire form can scroll while the grid has its own viewport.
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val compact = maxHeight < 520.dp
            val form = if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier.fillMaxHeight()
            Column(form, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Bàn (tuỳ chọn)", style = MaterialTheme.typography.labelLarge)
                        TablePicker(tables, order.tableId, true, { update(order.copy(tableId = it)) }, Modifier.fillMaxWidth())
                    }
                }


                if (categories.isNotEmpty() || products.isNotEmpty() || (sync.status == LoadStatus.Ready)) {
                    MenuCatalog(
                        products = products,
                        categories = categories,
                        category = category,
                        quantities = draft.groupBy { it.productId }.mapValues { (_, rows) -> rows.sumOf { it.quantity } },
                        onCategoryChange = { selectedCategory = it },
                        onProductClick = { replacing = null; editing = it.id },
                        modifier = if (compact) Modifier.height(244.dp) else Modifier.weight(1f)
                    )
                }
                Surface(
                    shape = MaterialTheme.shapes.large.copy(
                        bottomStart = CornerSize(0.dp),
                        bottomEnd = CornerSize(0.dp)
                    ),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Đơn hiện tại", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            StatusBadge("${draft.sumOf { it.quantity }} món")
                        }
                        Column(
                            Modifier
                                .heightIn(max = 96.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            rows.forEach { row ->
                                val item = row.item
                                PriceRow(
                                    row.line?.label ?: "${item.quantity} × ${item.name} (${item.size})",
                                    dong(row.amount)
                                )
                                if (row.priceChanged) Text("Đơn giá đã cập nhật")
                                if (row.issue != null) {
                                    Text(row.issue, color = MaterialTheme.colorScheme.error)
                                    Row {
                                        TextButton(onClick = { update(order.copy(items = draft - item)) }) { Text("Xóa") }
                                        val product = byId[item.productId]
                                        if (product?.available == true && product.variants.isNotEmpty()) {
                                            TextButton(onClick = { replacing = item.variantId; editing = product.id }) {
                                                Text("Đổi kích cỡ")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        CafeTextField(
                            value = order.note,
                            onValueChange = { update(order.copy(note = it)) },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "Ghi chú"
                        )
                        HorizontalDivider()
                        PriceRow("Tạm tính", dong(subtotal))
                        OrderAction(
                            label = "Tạo đơn",
                            onClick = create,
                            enabled = sync.status == LoadStatus.Ready &&
                                lines.isNotEmpty() && rows.all { it.issue == null } &&
                                (order.tableId == null || tables.any { it.id == order.tableId })
                        )
                    }
                }
            }
        }
    }

    products.find { it.id == editing }?.let { product ->
        val quantities = draft.filter { it.productId == product.id }.associate { it.variantId to it.quantity }
        val previous = replacing?.let { quantities[it] } ?: 0
        val targetQuantities = if (previous == 0) quantities else product.variants.associate {
            it.id to ((quantities[it.id] ?: 0) + previous).coerceAtMost(99)
        }
        MenuSelectionDialog(
            product = product,
            quantitiesByVariant = targetQuantities,
            onQuantityChange = { variantId, quantity ->
                val variant = product.variants.first { it.id == variantId }
                val remaining = draft.filterNot {
                    it.productId == product.id && (it.variantId == variantId || it.variantId == replacing)
                }
                val items = if (quantity > 0) {
                    remaining + DraftItem(product.id, variantId, product.name, variant.size, variant.price, quantity)
                } else {
                    remaining
                }
                update(order.copy(items = items))
                editing = null
            },
            onDismiss = { editing = null }
        )
    }
}
