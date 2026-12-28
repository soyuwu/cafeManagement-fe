package com.se114.cafe.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

internal enum class LoadStatus {
    Loading, Ready, Failed;

    companion object {
        fun combine(vararg sources: LoadStatus): LoadStatus = when {
            Failed in sources -> Failed
            Loading in sources -> Loading
            else -> Ready
        }
    }
}

@Composable
internal fun CafeLoadingIndicator() {
    Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(
            modifier = Modifier.size(28.dp).semantics { contentDescription = "Đang tải" },
            strokeWidth = 3.dp
        )
    }
}

@Composable
internal fun CafeLoadFeedback(status: LoadStatus, onRetry: () -> Unit) {
    when (status) {
        LoadStatus.Ready -> Unit
        LoadStatus.Loading -> CafeLoadingIndicator()
        LoadStatus.Failed -> {
            val host = remember { SnackbarHostState() }
            val retry by rememberUpdatedState(onRetry)
            var attempt by remember { mutableIntStateOf(0) }
            LaunchedEffect(attempt) {
                val result = host.showSnackbar(
                    message = "Kiểm tra kết nối mạng",
                    actionLabel = "Thử lại",
                    duration = SnackbarDuration.Long
                )
                if (result == SnackbarResult.ActionPerformed) {
                    attempt++
                    retry()
                }
            }
            SnackbarHost(host)
        }
    }
}
