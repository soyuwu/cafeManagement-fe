package com.se114.cafe.feature.order

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.se114.cafe.network.dto.OrderTable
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
    when {
        result.error != null -> Row(Modifier.fillMaxWidth().padding(8.dp)) {
            Text(result.error, Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = retry) { Text("Thử lại") }
        }
        result.data == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
internal fun OrderFeedback(state: OrderActionState, dismiss: () -> Unit) {
    if (state.sending || state.error != null) AlertDialog(
        onDismissRequest = { if (!state.sending) dismiss() },
        text = { if (state.sending) Text("Đang gửi đến máy chủ…") else Text(state.error.orEmpty()) },
        confirmButton = { if (!state.sending) TextButton(onClick = dismiss) { Text("Đóng") } }
    )
}

@Composable
internal fun TablePicker(tables: List<OrderTable>, selected: Long?, takeaway: Boolean, select: (Long?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val label = tables.find { it.id == selected }?.name ?: when {
        selected != null -> "Bàn đã chọn không còn trống"
        takeaway -> "Mang đi"
        tables.isEmpty() -> "Chưa có bàn trống"
        else -> "Chọn bàn"
    }
    Box {
        OutlinedButton(onClick = { expanded = true }) { Text(label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (takeaway) DropdownMenuItem(text = { Text("Mang đi") }, onClick = { select(null); expanded = false })
            tables.forEach { table ->
                DropdownMenuItem(text = { Text(table.name) }, onClick = { select(table.id); expanded = false })
            }
        }
    }
}
