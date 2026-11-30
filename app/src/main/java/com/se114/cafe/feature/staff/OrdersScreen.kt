package com.se114.cafe.feature.staff

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.feature.menu.MenuData
import com.se114.cafe.feature.menu.MenuSyncStatus
import com.se114.cafe.feature.menu.rememberMenuSync
import com.se114.cafe.feature.order.*
import com.se114.cafe.network.dto.OrderResponse
import java.time.Duration
import java.time.LocalDateTime

@Composable
internal fun OrdersScreen(state: MenuData, queue: OrderRead<List<OrderResponse>>, retry: () -> Unit,
    open: (Long) -> Unit, create: () -> Unit, advance: (Long, String) -> Unit,
    toggleAvailability: (String, Boolean) -> Unit, refreshProducts: suspend () -> Unit,
    refreshAvailability: suspend () -> Unit, openAdmin: () -> Unit) {
    var stage by rememberSaveable { mutableStateOf(Stage.PENDING) }
    var inventory by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val allOrders = queue.data.orEmpty()
    val orders = allOrders.filter { it.stage == stage }
    Column(Modifier.fillMaxSize().background(colors.background)) {
        Column(Modifier.fillMaxWidth().background(colors.primary).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Nhân viên", color = Color.White, style = MaterialTheme.typography.bodySmall)
                    Text("Đơn hàng", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                }
                OutlinedButton(onClick = { inventory = true }, shape = MaterialTheme.shapes.medium) { Text("Hết món", color = Color.White) }
            }
            TextButton(onClick = openAdmin) { Text("Admin", color = Color.White) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stage.entries.filter { it.next != null }.forEach { tab ->
                    val active = stage == tab
                    Surface(onClick = { stage = tab }, Modifier.weight(1f), shape = MaterialTheme.shapes.medium,
                        color = if (active) colors.surface else colors.primary,
                        contentColor = if (active) colors.primary else Color.White, border = BorderStroke(1.dp, colors.outline)) {
                        Box(Modifier.heightIn(min = 44.dp), contentAlignment = Alignment.Center) {
                            Text("${tab.tab} · ${allOrders.count { it.stage == tab }}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
        OrderReadStatus(queue, retry)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (queue.data != null && orders.isEmpty()) item { Text("Chưa có đơn trong mục này") }
            itemsIndexed(orders, key = { _, order -> order.id }) { index, order ->
                OrderPanel(Modifier.clickable { open(order.id) }, emphasized = index == 0) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(order.orderCode, style = MaterialTheme.typography.titleLarge)
                        Tag(if (order.orderSource == "CUSTOMER_APP") "APP KHÁCH" else "QUẦY", colors.onSurface, colors.surfaceVariant)
                        Spacer(Modifier.weight(1f))
                        val minutes = Duration.between(LocalDateTime.parse(order.createdAt), LocalDateTime.now()).toMinutes().coerceAtLeast(0)
                        Text(if (minutes == 0L) "Vừa xong" else "$minutes phút trước", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(order.location, color = colors.onSurfaceVariant)
                    order.items.forEach { Text("${it.quantity} × ${it.productName} (${it.variantName})") }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PaymentTag(order.paymentStatus)
                        Spacer(Modifier.weight(1f))
                        Text(dong(order.totalAmount), style = MaterialTheme.typography.titleMedium)
                    }
                    stage.next?.let { target -> OrderAction(stage.action, { advance(order.id, target) }) }
                }
            }
        }
        Surface { Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) { OrderAction("＋  Tạo đơn tại quầy", create) } }
    }
    if (inventory) AlertDialog(onDismissRequest = { inventory = false }, containerColor = colors.surface,
        title = { Text("Tình trạng món") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                val sync = rememberMenuSync(refreshProducts, refreshAvailability)
                MenuSyncStatus(sync)
                state.products.forEach { product ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(product.name)
                            Text(if (product.available) "Đang bán" else "Tạm hết", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = product.available, onCheckedChange = { toggleAvailability(product.id, it) })
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = { inventory = false }) { Text("Xong") } })
}
