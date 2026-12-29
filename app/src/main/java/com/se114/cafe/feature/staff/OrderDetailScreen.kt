package com.se114.cafe.feature.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.network.dto.OrderResponse
import com.se114.cafe.util.CafeDateTime
import com.se114.cafe.ui.components.CafeSegmentedRow
import com.se114.cafe.ui.components.CafeStatusTone
import com.se114.cafe.ui.components.CafeTextField
import com.se114.cafe.ui.components.StatusBadge

@Composable
internal fun OrderDetailScreen(
    order: OrderResponse,
    back: () -> Unit,
    advance: () -> Unit,
    cancel: () -> Unit,
    readStatus: @Composable () -> Unit,
    collect: (Boolean, String) -> Unit
) {
    var transfer by rememberSaveable(order.id) { mutableStateOf(false) }
    var reference by rememberSaveable(order.id) { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme

    val stageTone = when (order.stage) {
        Stage.PENDING -> CafeStatusTone.Warning
        Stage.PREPARING -> CafeStatusTone.Info
        Stage.CANCELLED -> CafeStatusTone.Error
        else -> CafeStatusTone.Success
    }

    Scaffold(
        snackbarHost = readStatus,
        topBar = {
            StaffHeader(order.orderCode, back, subtitle = "Chi tiết đơn") {
                StatusBadge(order.stage.label, stageTone, Modifier.padding(end = 12.dp))
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OrderPanel {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(order.location, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    StatusBadge(if (order.orderSource == "CUSTOMER_APP") "APP KHÁCH" else "QUẦY")
                }
                Text(
                    "Tạo lúc ${CafeDateTime.clock(order.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
                HorizontalDivider(color = colors.outline)
                order.items.forEach { line ->
                    PriceRow("${line.quantity} × ${line.productName} (${line.variantName})", dong(line.lineTotal))
                    if (!line.note.isNullOrEmpty()) {
                        Text(line.note, color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                HorizontalDivider(color = colors.outline)
                if (!order.note.isNullOrEmpty()) Text("Ghi chú: ${order.note}", style = MaterialTheme.typography.bodyMedium)
                if (order.discountAmount.signum() > 0) PriceRow("Giảm giá", "−" + dong(order.discountAmount))
                PriceRow("Tổng", dong(order.totalAmount))
            }
            if (order.stage.next != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OrderAction(order.stage.action, advance, Modifier.weight(1.6f))
                    if (order.canCancel) {
                        OutlinedButton(
                            onClick = { confirm = true },
                            modifier = Modifier.weight(1f),
                            border = BorderStroke(1.dp, colors.error),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Huỷ đơn", color = colors.error)
                        }
                    }
                }
            }
            OrderPanel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Thanh toán", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    PaymentTag(order.paymentStatus)
                }
                if (order.canCollect) {
                    CafeSegmentedRow(
                        options = listOf(false, true),
                        selected = transfer,
                        label = { if (it) "Chuyển khoản QR" else "Tiền mặt" },
                        onSelect = { transfer = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (transfer) {
                        Text("Mã giao dịch (khi chuyển khoản)", style = MaterialTheme.typography.labelLarge)
                        CafeTextField(
                            value = reference,
                            onValueChange = { reference = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = "reference_code"
                        )
                    }
                    OrderAction(
                        label = "Xác nhận đã thu " + dong(order.totalAmount),
                        onClick = { collect(transfer, reference) },
                        enabled = !transfer || reference.isNotBlank()
                    )
                }
            }
        }
    }
    if (confirm && order.canCancel) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Huỷ đơn?") },
        text = { Text("Xác nhận hủy đơn ${order.orderCode}?") },
        containerColor = colors.surface,
        tonalElevation = 0.dp,
        confirmButton = { TextButton(onClick = { cancel(); confirm = false }) { Text("Huỷ đơn") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Quay lại") } }
    )
}
