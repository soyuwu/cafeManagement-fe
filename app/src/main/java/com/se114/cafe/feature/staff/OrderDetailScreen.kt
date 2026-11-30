package com.se114.cafe.feature.staff

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.network.dto.OrderResponse
import java.time.LocalDateTime

@Composable
internal fun OrderDetailScreen(order: OrderResponse, back: () -> Unit, advance: () -> Unit, cancel: () -> Unit,
    collect: (Boolean, String) -> Unit) {
    var transfer by rememberSaveable(order.id) { mutableStateOf(false) }
    var reference by rememberSaveable(order.id) { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().background(colors.background)) {
        StaffHeader("Đơn ${order.orderCode}", back) {
            when (order.stage) {
                Stage.PENDING -> Tag(order.stage.label, Color(0xFF7A4A0C), Color(0xFFF5E3C8))
                Stage.PREPARING -> Tag(order.stage.label, Color(0xFF33506B), Color(0xFFDCE6EE))
                Stage.CANCELLED -> Tag(order.stage.label, colors.onErrorContainer, colors.errorContainer)
                else -> Tag(order.stage.label, Color(0xFF2F5D3A), Color(0xFFDDEBDD))
            }
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OrderPanel {
                PriceRow(order.location + if (order.orderSource == "CUSTOMER_APP") " (app khách)" else " (quầy)", LocalDateTime.parse(order.createdAt).clock())
                order.items.forEach { line ->
                    PriceRow("${line.quantity} × ${line.productName} (${line.variantName})", dong(line.lineTotal))
                    if (!line.note.isNullOrEmpty()) Text(line.note, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
                HorizontalDivider()
                if (!order.note.isNullOrEmpty()) Text("Ghi chú: ${order.note}", style = MaterialTheme.typography.bodyMedium)
                if (order.discountAmount.signum() > 0) PriceRow("Giảm giá", "−" + dong(order.discountAmount))
                PriceRow("Tổng", dong(order.totalAmount))
            }
            if (order.stage.next != null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OrderAction(order.stage.action, advance, Modifier.weight(1.6f))
                if (order.stage == Stage.PENDING) OutlinedButton(onClick = { confirm = true }, modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, colors.error), shape = MaterialTheme.shapes.medium) {
                    Text("Huỷ đơn", color = colors.error)
                }
            }
            OrderPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Thanh toán", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    PaymentTag(order.paymentStatus)
                }
                if (order.paymentStatus == "UNPAID" && order.stage != Stage.CANCELLED) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false, true).forEach { qr ->
                            FilterChip(selected = qr == transfer, onClick = { transfer = qr }, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                label = { Text(if (qr) "Chuyển khoản QR" else "Tiền mặt") })
                        }
                    }
                    if (transfer) {
                        Text("Mã giao dịch (khi chuyển khoản)", style = MaterialTheme.typography.labelLarge)
                        Entry(reference, { reference = it }, "reference_code", Modifier.fillMaxWidth())
                    }
                    OrderAction("Xác nhận đã thu " + dong(order.totalAmount), { collect(transfer, reference) }, enabled = !transfer || reference.isNotBlank())
                }
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Huỷ đơn?") },
        text = { Text("Xác nhận hủy đơn ${order.orderCode}?") }, containerColor = colors.surface,
        confirmButton = { TextButton(onClick = { cancel(); confirm = false }) { Text("Huỷ đơn") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Quay lại") } })
}
