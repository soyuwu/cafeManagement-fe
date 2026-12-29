package com.se114.cafe.feature.menu

import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.se114.cafe.ui.components.LoadStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

internal data class MenuSync(val status: LoadStatus, val retry: () -> Unit)

@Composable
internal fun rememberMenuSync(refreshProducts: suspend () -> Unit, refreshAvailability: suspend () -> Unit, revision: Int = 0): MenuSync {
    var attempt by remember { mutableIntStateOf(0) }
    var status by remember(attempt, revision) { mutableStateOf(LoadStatus.Loading) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, attempt, revision) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var needsSnapshot = true
            while (true) {
                status = LoadStatus.Loading
                status = try {
                    if (needsSnapshot) refreshProducts() else refreshAvailability()
                    needsSnapshot = false
                    LoadStatus.Ready
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    LoadStatus.Failed
                }
                delay(30_000)
            }
        }
    }
    return MenuSync(status) { attempt++ }
}
