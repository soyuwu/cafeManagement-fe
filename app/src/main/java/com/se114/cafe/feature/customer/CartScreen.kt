package com.se114.cafe.feature.customer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.MenuSync
import com.se114.cafe.ui.components.CafeLoadFeedback
import com.se114.cafe.ui.components.LoadStatus
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.feature.order.TablePicker
import com.se114.cafe.network.dto.OrderTable
import com.se114.cafe.ui.components.CafeCard
import com.se114.cafe.ui.components.CafeTextField
import com.se114.cafe.ui.components.CafeTopBar

@Composable
internal fun CartScreen(
    state: CustomerState,
    sync: MenuSync,
    onQuantityChange: (String, Long, Int) -> Unit,
    onNoteChange: (String) -> Unit,
    tables: List<OrderTable>,
    selectTable: (Long?) -> Unit,
    submit: () -> Unit,
    onBack: () -> Unit,
    tableStatus: LoadStatus = LoadStatus.Ready,
    retryTables: () -> Unit = {}
) {
    Scaffold(
        snackbarHost = {
            CafeLoadFeedback(LoadStatus.combine(sync.status, tableStatus)) {
                if (sync.status == LoadStatus.Failed) sync.retry()
                if (tableStatus == LoadStatus.Failed) retryTables()
            }
        },
        topBar = { CafeTopBar("Giỏ hàng", onBack = onBack) },
        bottomBar = {
            Surface(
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
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tạm tính (${state.quantity} món)")
                        Text(dong(state.total), style = MaterialTheme.typography.titleMedium)
                    }
                    TablePicker(tables, state.tableId, false, selectTable, Modifier.fillMaxWidth())
                    Button(
                        onClick = submit,
                        enabled = sync.status == LoadStatus.Ready &&
                            state.rows.isNotEmpty() && state.rows.none { it.issue != null } &&
                            tables.any { it.id == state.tableId },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) { Text("Đặt món") }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {


            if (state.rows.isEmpty()) item { Text("Giỏ hàng trống") }
            items(state.rows, key = { "${it.item.productId}/${it.item.variantId}" }) { row ->
                val item = row.item
                CafeCard(verticalSpacing = 4.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Text(dong(row.amount))
                    }
                    Text("Size ${item.size} · ${dong(row.unitPrice)}")
                    row.issue?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (row.priceChanged) Text("Đơn giá đã cập nhật")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { onQuantityChange(item.productId, item.variantId, 0) }) { Text("Xoá") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { onQuantityChange(item.productId, item.variantId, item.quantity - 1) }) { Text("−") }
                        Text(item.quantity.toString())
                        TextButton(
                            enabled = row.issue == null && item.quantity < 99,
                            onClick = { onQuantityChange(item.productId, item.variantId, item.quantity + 1) }
                        ) { Text("+") }
                    }
                }
            }
            item {
                CafeTextField(
                    value = state.note,
                    onValueChange = onNoteChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = "Ghi chú cho quán"
                )
            }
        }
    }
}
