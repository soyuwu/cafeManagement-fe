package com.se114.cafe.feature.customer

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.*
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.ui.theme.*

@Composable
fun OrdersScreen(
    activeOrder: ActiveOrder? = null,
    pastOrders: List<PastOrder> = emptyList(),
    onBackClick: () -> Unit = {},
    onCancelOrder: () -> Unit = {}
) = Scaffold(
    contentWindowInsets = WindowInsets(0),
    topBar = { CustomerTopBar("Đơn của tôi", onBackClick) }
) { padding ->
    LazyColumn(
        Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        if (activeOrder == null && pastOrders.isEmpty()) {
            item { Text("Theo dõi đơn hàng chưa được kết nối.", style = MaterialTheme.typography.bodyLarge) }
        }
        activeOrder?.let { item { ActiveOrderCard(it, onCancelOrder) } }
        if (pastOrders.isNotEmpty()) {
            item {
                Text(
                    "Đơn trước đó",
                    Modifier.padding(top = 24.dp, bottom = 12.dp),
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(pastOrders, key = PastOrder::orderCode) {
                PastOrderCard(it)
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
internal fun CustomerTopBar(title: String, onBackClick: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    Arrangement.spacedBy(8.dp),
    Alignment.CenterVertically
) {
    IconButton(onBackClick) { Icon(Icons.Default.ChevronLeft, "Quay lại") }
    Text(title, style = MaterialTheme.typography.titleLarge)
}

@Composable
fun ActiveOrderCard(order: ActiveOrder, onCancelOrder: () -> Unit) = OutlinedCard(
    Modifier.fillMaxWidth(),
    RoundedCornerShape(18.dp)
) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    Column(Modifier.padding(18.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Mã đơn", color = cs.onSurfaceVariant, style = ty.bodySmall)
                Text(order.orderCode, style = ty.titleLarge)
                Text("${order.table} · ${order.orderTime}", color = cs.onSurfaceVariant, fontSize = 13.sp, style = ty.bodySmall)
            }
            Surface(shape = MaterialTheme.shapes.small, color = Color(0xFFF5E3C8)) {
                Text(order.paymentStatus, Modifier.padding(horizontal = 10.dp, vertical = 4.dp), Color(0xFF7A4A0C), style = ty.labelMedium)
            }
        }
        Spacer(Modifier.height(20.dp))
        OrderTimeline(order.steps)
        HorizontalDivider(Modifier.padding(top = 18.dp, bottom = 14.dp), color = cs.outlineVariant)
        order.items.forEach { SummaryRow("${it.quantity} × ${it.name} (${it.size})", dong(it.price.toBigDecimal())) }
        Spacer(Modifier.height(8.dp))
        SummaryRow("Tổng", dong(order.totalPrice.toBigDecimal()), bold = true)
        Spacer(Modifier.height(18.dp))
        if (order.canCancel) OutlinedButton(
            onCancelOrder,
            Modifier.fillMaxWidth().height(48.dp),
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, cs.errorContainer),
            colors = ButtonDefaults.outlinedButtonColors(Color.White, cs.error)
        ) { Text("Huỷ đơn (chỉ khi chưa pha chế)", style = ty.labelLarge) }
    }
}

@Composable
private fun SummaryRow(left: String, right: String, bold: Boolean = false) = Row(
    Modifier.fillMaxWidth().padding(vertical = 4.dp),
    Arrangement.SpaceBetween,
    Alignment.CenterVertically
) {
    val ty = MaterialTheme.typography
    Text(left, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, style = if (bold) ty.titleMedium else ty.bodyMedium)
    Text(
        right,
        fontSize = if (bold) 18.sp else 14.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        style = if (bold) ty.titleLarge else ty.bodyMedium
    )
}

@Composable
fun OrderTimeline(steps: List<OrderTimelineStep>) = Column(Modifier.fillMaxWidth()) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    steps.forEachIndexed { i, step ->
        val last = i == steps.lastIndex
        val done = step.status == OrderStepStatus.COMPLETED
        val current = step.status == OrderStepStatus.CURRENT
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.width(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(24.dp)
                        .background(if (done) cs.primary else if (current) cs.surfaceVariant else Color.White, CircleShape)
                        .then(if (done) Modifier else Modifier.border(if (current) 2.dp else 1.5.dp, if (current) cs.primary else cs.outline, CircleShape)),
                    Alignment.Center
                ) {
                    if (done) Icon(Icons.Default.Check, null, Modifier.size(14.dp), Color.White)
                    if (current) Box(Modifier.size(8.dp).background(cs.primary, CircleShape))
                }
                if (!last) Box(Modifier.width(2.dp).height(26.dp).background(if (done) cs.primary else cs.outline))
            }
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier.fillMaxWidth().padding(top = 1.dp, bottom = if (last) 0.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    step.title,
                    color = if (current) cs.primary else if (done) cs.onSurface else cs.onSurfaceVariant,
                    fontSize = 15.sp,
                    fontWeight = if (done || current) FontWeight.Bold else FontWeight.Medium,
                    style = ty.titleMedium
                )
                listOfNotNull(step.subtitle, step.time).forEach {
                    Text(it, color = cs.onSurfaceVariant, fontSize = 13.sp, style = ty.bodySmall)
                }
            }
        }
    }
}

@Composable
fun PastOrderCard(pastOrder: PastOrder) = OutlinedCard(Modifier.fillMaxWidth(), MaterialTheme.shapes.large) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${pastOrder.orderCode} · ${pastOrder.itemCount} món", fontSize = 15.sp, fontWeight = FontWeight.Bold, style = ty.titleMedium)
            Text(pastOrder.dateFormatted, color = cs.onSurfaceVariant, fontSize = 13.sp, style = ty.bodySmall)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(dong(pastOrder.totalPrice.toBigDecimal()), fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, style = ty.titleMedium)
            Text(pastOrder.paymentStatus, color = cs.primary, fontSize = 13.sp, textAlign = TextAlign.End, style = ty.labelMedium)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun OrdersScreenPreview() = CafeTheme(CafeRole.Customer) {
    OrdersScreen(
        ActiveOrder(
            "#A-0142", "Bàn T05", "14:32", "Chưa thanh toán",
            listOf(
                OrderTimelineStep("Đã gửi đơn", time = "14:32", status = OrderStepStatus.COMPLETED),
                OrderTimelineStep("Đang pha chế", "Nhân viên Giang đã nhận đơn", status = OrderStepStatus.CURRENT),
                OrderTimelineStep("Sẵn sàng", status = OrderStepStatus.UPCOMING),
                OrderTimelineStep("Đã phục vụ", status = OrderStepStatus.UPCOMING)
            ),
            listOf(OrderItemSummary("Cà phê sữa đá", 1, "M", 35000), OrderItemSummary("Bạc xỉu", 2, "L", 104000)),
            139000, true
        ),
        listOf(
            PastOrder("#A-0127", 2, "Hôm qua · 08:15", 64000),
            PastOrder("#A-0098", 1, "20/10 · 16:40", 29000)
        )
    )
}
