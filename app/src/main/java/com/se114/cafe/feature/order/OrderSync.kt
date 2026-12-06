package com.se114.cafe.feature.order

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.se114.cafe.network.dto.OrderTable
import com.se114.cafe.ui.components.CafeDropdown
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal data class OrderRead<T>(val data: T? = null, val error: String? = null)

@Composable
internal fun <T> rememberOrderRead(key: Any?, revision: Int, read: suspend () -> T): OrderRead<T> {
    var result by remember(key, revision) { mutableStateOf(OrderRead<T>()) }
    val latestRead by rememberUpdatedState(read)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(key, revision, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                result = try {
                    OrderRead(data = latestRead())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    OrderRead(error = orderError(error))
                }
                delay(30_000)
            }
        }
    }
    return result
}

@Composable
internal fun OrderReadStatus(result: OrderRead<*>, retry: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    when {
        result.error != null -> Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.small,
            color = colors.errorContainer,
            contentColor = colors.onErrorContainer,
            border = BorderStroke(1.dp, colors.error)
        ) {
            Row(
                Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(result.error, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                TextButton(
                    onClick = retry,
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.onErrorContainer)
                ) { Text("Thử lại") }
            }
        }
        result.data == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
internal fun OrderFeedback(state: OrderActionState, dismiss: () -> Unit) {
    if (state.sending || state.error != null) AlertDialog(
        onDismissRequest = { if (!state.sending) dismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        text = { if (state.sending) Text("Đang gửi đến máy chủ…") else Text(state.error.orEmpty()) },
        confirmButton = { if (!state.sending) TextButton(onClick = dismiss) { Text("Đóng") } }
    )
}

@Composable
internal fun TablePicker(
    tables: List<OrderTable>,
    selected: Long?,
    takeaway: Boolean,
    select: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedTable = tables.find { it.id == selected }
    val label = selectedTable?.name ?: when {
        selected != null -> "Bàn đã chọn không còn trống"
        takeaway -> "Mang đi"
        tables.isEmpty() -> "Chưa có bàn trống"
        else -> "Chọn bàn"
    }
    val options: List<OrderTable?> = if (takeaway) listOf(null) + tables else tables
    CafeDropdown(
        selectedLabel = label,
        items = options,
        itemLabel = { it?.name ?: "Mang đi" },
        onSelect = { select(it?.id) },
        modifier = modifier,
        selectedItem = if (takeaway && selected == null) null else selectedTable,
        enabled = takeaway || tables.isNotEmpty()
    )
}
