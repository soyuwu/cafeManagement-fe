package com.se114.cafe.feature.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.ui.components.CafeCard
import com.se114.cafe.ui.components.CafeStatusTone
import com.se114.cafe.ui.components.CafeTopBar
import com.se114.cafe.ui.components.StatusBadge
import com.se114.cafe.ui.theme.CafeRole
import com.se114.cafe.ui.theme.CafeTheme

@Composable
fun OrdersScreen(
    activeOrders: List<ActiveOrder> = emptyList(),
    pastOrders: List<PastOrder> = emptyList(),
    onBackClick: () -> Unit = {},
    onCancelOrder: () -> Unit = {},
    loaded: Boolean = true,
    readStatus: @Composable () -> Unit = {}
) = Scaffold(
    snackbarHost = readStatus,
    topBar = { CafeTopBar("Đơn của tôi", onBack = onBackClick) }
) { padding ->
    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(padding)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (loaded && activeOrders.isEmpty() && pastOrders.isEmpty()) {
            item { Text("Chưa có đơn hàng.", style = MaterialTheme.typography.bodyLarge) }
        }
        items(activeOrders, key = ActiveOrder::orderCode) { order ->
            ActiveOrderCard(order, onCancelOrder)
        }
        if (pastOrders.isNotEmpty()) {
            item {
                Text(
                    "Đơn trước đó",
                    Modifier.padding(top = 14.dp, bottom = 2.dp),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(pastOrders, key = PastOrder::orderCode) { pastOrder ->
                PastOrderCard(pastOrder)
            }
        }
    }
}

@Composable
fun ActiveOrderCard(order: ActiveOrder, onCancelOrder: () -> Unit) = CafeCard(
    contentPadding = PaddingValues(18.dp),
    verticalSpacing = 0.dp
) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Mã đơn", color = cs.onSurfaceVariant, style = ty.bodySmall)
            Text(order.orderCode, style = ty.titleLarge)
            Text("${order.table} · ${order.orderTime}", color = cs.onSurfaceVariant, style = ty.bodySmall)
        }
        val tone = when (order.paymentStatus) {
            "Đã thanh toán" -> CafeStatusTone.Success
            "Đã hoàn tiền" -> CafeStatusTone.Error
            else -> CafeStatusTone.Warning
        }
        StatusBadge(order.paymentStatus, tone)
    }
    Spacer(Modifier.height(20.dp))
    OrderTimeline(order.steps)
    HorizontalDivider(Modifier.padding(top = 18.dp, bottom = 14.dp), color = cs.outlineVariant)
    order.items.forEach { SummaryRow("${it.quantity} × ${it.name} (${it.size})", dong(it.price)) }
    Spacer(Modifier.height(8.dp))
    SummaryRow("Tổng", dong(order.totalPrice), bold = true)
    Spacer(Modifier.height(18.dp))
    if (order.canCancel) OutlinedButton(
        onClick = onCancelOrder,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, cs.error),
        colors = ButtonDefaults.outlinedButtonColors(cs.surface, cs.error)
    ) { Text("Huỷ đơn (chỉ khi chưa pha chế)", style = ty.labelLarge) }
}

@Composable
private fun SummaryRow(left: String, right: String, bold: Boolean = false) = Row(
    Modifier
        .fillMaxWidth()
        .padding(vertical = 4.dp),
    Arrangement.SpaceBetween,
    Alignment.CenterVertically
) {
    val ty = MaterialTheme.typography
    Text(left, style = if (bold) ty.titleMedium else ty.bodyMedium)
    Text(right, style = if (bold) ty.titleLarge else ty.titleSmall)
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
                    Modifier
                        .size(24.dp)
                        .background(if (done) cs.primary else if (current) cs.surfaceVariant else cs.surface, CircleShape)
                        .then(if (done) Modifier else Modifier.border(1.dp, if (current) cs.primary else cs.outline, CircleShape)),
                    Alignment.Center
                ) {
                    if (done) Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), cs.onPrimary)
                    if (current) Box(Modifier.size(8.dp).background(cs.primary, CircleShape))
                }
                if (!last) Box(Modifier.width(1.dp).height(26.dp).background(if (done) cs.primary else cs.outline))
            }
            Spacer(Modifier.width(12.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 1.dp, bottom = if (last) 0.dp else 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    step.title,
                    color = if (current) cs.primary else if (done) cs.onSurface else cs.onSurfaceVariant,
                    style = if (done || current) ty.titleSmall else ty.bodyMedium
                )
                listOfNotNull(step.subtitle, step.time).forEach {
                    Text(it, color = cs.onSurfaceVariant, style = ty.bodySmall)
                }
            }
        }
    }
}

@Composable
fun PastOrderCard(pastOrder: PastOrder) = CafeCard {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    val statusTone = when {
        "Đã hủy" in pastOrder.paymentStatus || "Đã hoàn tiền" in pastOrder.paymentStatus -> CafeStatusTone.Error
        "Chưa thanh toán" in pastOrder.paymentStatus -> CafeStatusTone.Warning
        "Đã thanh toán" in pastOrder.paymentStatus -> CafeStatusTone.Success
        else -> CafeStatusTone.Neutral
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${pastOrder.orderCode} · ${pastOrder.itemCount} món", style = ty.titleSmall)
            Text(pastOrder.dateFormatted, color = cs.onSurfaceVariant, style = ty.bodySmall)
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(dong(pastOrder.totalPrice), textAlign = TextAlign.End, style = ty.titleSmall)
            StatusBadge(pastOrder.paymentStatus, statusTone)
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun OrdersScreenPreview() = CafeTheme(CafeRole.Customer) {
    OrdersScreen(
        listOf(
            ActiveOrder(
                "#A-0142", "Bàn T05", "14:32", "Chưa thanh toán",
                listOf(
                    OrderTimelineStep("Đã gửi đơn", time = "14:32", status = OrderStepStatus.COMPLETED),
                    OrderTimelineStep("Đang pha chế", "Nhân viên Giang đã nhận đơn", status = OrderStepStatus.CURRENT),
                    OrderTimelineStep("Sẵn sàng", status = OrderStepStatus.UPCOMING),
                    OrderTimelineStep("Đã phục vụ", status = OrderStepStatus.UPCOMING)
                ),
                listOf(
                    OrderItemSummary("Cà phê sữa đá", 1, "M", 35000.toBigDecimal()),
                    OrderItemSummary("Bạc xỉu", 2, "L", 104000.toBigDecimal())
                ),
                139000.toBigDecimal(), true
            )
        ),
        listOf(
            PastOrder("#A-0127", 2, "Hôm qua · 08:15", 64000.toBigDecimal()),
            PastOrder("#A-0098", 1, "20/10 · 16:40", 29000.toBigDecimal())
        )
    )
}
