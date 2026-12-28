package com.se114.cafe.feature.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.MenuData
import com.se114.cafe.feature.menu.MenuSyncStatus
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.feature.menu.rememberMenuSync
import com.se114.cafe.feature.order.OrderRead
import com.se114.cafe.feature.order.OrderReadStatus
import com.se114.cafe.network.dto.OrderResponse
import com.se114.cafe.ui.components.CafeBottomSheet
import com.se114.cafe.ui.components.CafeSegmentedRow
import com.se114.cafe.ui.components.StatusBadge
import java.time.Duration
import java.time.LocalDateTime

@Composable
internal fun OrdersScreen(
    state: MenuData,
    queue: OrderRead<List<OrderResponse>>,
    retry: () -> Unit,
    open: (Long) -> Unit,
    create: () -> Unit,
    advance: (Long, String) -> Unit,
    toggleAvailability: (String, Boolean) -> Unit,
    refreshProducts: suspend () -> Unit,
    refreshAvailability: suspend () -> Unit,
    openAdmin: (() -> Unit)?
) {
    var tab by rememberSaveable { mutableStateOf(StaffOrderTab.NEW) }
    var inventory by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val allOrders = queue.data.orEmpty()
    val orders = allOrders.filter(tab::includes)

    Scaffold(
        topBar = {
            StaffHeader(
                title = "Đơn hàng",
                subtitle = "Nhân viên",
                trailing = {
                    if (openAdmin != null) TextButton(onClick = openAdmin) { Text("Admin", color = colors.onPrimary) }
                    OutlinedButton(
                        onClick = { inventory = true },
                        modifier = Modifier.padding(end = 12.dp),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, colors.outline)
                    ) { Text("Hết món", color = colors.onPrimary) }
                },
                bottomContent = {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                        CafeSegmentedRow(
                            options = StaffOrderTab.entries,
                            selected = tab,
                            label = { "${it.label} · ${allOrders.count(it::includes)}" },
                            onSelect = { tab = it },
                            onDarkContainer = true
                        )
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline)
            ) {
                Box(
                    Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    OrderAction(
                        label = "Tạo đơn tại quầy",
                        onClick = create,
                        leadingIcon = Icons.Outlined.Add
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OrderReadStatus(queue, retry)
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (queue.data != null && orders.isEmpty()) item { Text("Chưa có đơn trong mục này") }
                itemsIndexed(orders, key = { _, order -> order.id }) { index, order ->
                    OrderPanel(emphasized = index == 0, onClick = { open(order.id) }) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(order.orderCode, style = MaterialTheme.typography.titleLarge)
                            StatusBadge(if (order.orderSource == "CUSTOMER_APP") "APP KHÁCH" else "QUẦY")
                            Spacer(Modifier.weight(1f))
                            val minutes = Duration.between(LocalDateTime.parse(order.createdAt), LocalDateTime.now())
                                .toMinutes()
                                .coerceAtLeast(0)
                            Text(
                                if (minutes == 0L) "Vừa xong" else "$minutes phút trước",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Text(order.location, color = colors.onSurfaceVariant)
                        order.items.forEach { Text("${it.quantity} × ${it.productName} (${it.variantName})") }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PaymentTag(order.paymentStatus)
                            Spacer(Modifier.weight(1f))
                            Text(dong(order.totalAmount), style = MaterialTheme.typography.titleMedium)
                        }
                        if (tab == StaffOrderTab.PAYMENT) {
                            Text(order.stage.label, style = MaterialTheme.typography.bodyMedium)
                            OrderAction("Thu tiền", { open(order.id) })
                        } else {
                            order.stage.next?.let { target -> OrderAction(order.stage.action, { advance(order.id, target) }) }
                        }
                    }
                }
            }
        }
    }

    if (inventory) {
        CafeBottomSheet(
            onDismissRequest = { inventory = false },
            title = "Tình trạng món"
        ) {
            val sync = rememberMenuSync(refreshProducts, refreshAvailability)
            MenuSyncStatus(sync)
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.products.forEach { product ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(product.name)
                            Text(
                                if (product.available) "Đang bán" else "Tạm hết",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = product.available,
                            onCheckedChange = { toggleAvailability(product.id, it) }
                        )
                    }
                }
            }
            OrderAction("Xong", { inventory = false })
        }
    }
}
