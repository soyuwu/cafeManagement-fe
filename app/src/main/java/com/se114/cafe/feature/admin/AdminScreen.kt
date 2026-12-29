package com.se114.cafe.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.se114.cafe.network.AdminDataResource
import com.se114.cafe.network.AdminRealtimeEvent
import com.se114.cafe.network.RetrofitClient
import com.se114.cafe.ui.components.CafeLoadFeedback
import com.se114.cafe.ui.components.CafeLoadingIndicator
import com.se114.cafe.ui.components.LoadStatus
import com.se114.cafe.ui.components.CafeCard
import com.se114.cafe.ui.components.CafeSystemBarStyle
import com.se114.cafe.ui.theme.CafeRole
import com.se114.cafe.ui.theme.CafeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

private enum class Tab(val label: String, val icon: ImageVector) {
    Overview("Tổng quan", Icons.Outlined.Dashboard),
    Products("Sản phẩm", Icons.Outlined.Inventory2),
    Employees("Nhân viên", Icons.Outlined.Badge),
    Reports("Báo cáo", Icons.Outlined.BarChart)
}

@Composable
internal fun AdminScreen(model: AdminViewModel = viewModel()) {
    AdminContent(model, Tab.Overview)
}

private data class AdminRead<T>(val data: T? = null, val status: LoadStatus = LoadStatus.Loading)

@Composable
private fun <T> adminRead(refresh: Int, revision: Int, sourceKey: Any? = null, fetch: suspend () -> T): AdminRead<T> {
    var result by remember(sourceKey) { mutableStateOf(AdminRead<T>()) }
    val preview = LocalInspectionMode.current
    LaunchedEffect(refresh, revision, sourceKey) {
        if (!preview) {
            result = result.copy(status = LoadStatus.Loading)
            result = try {
                AdminRead(data = fetch(), status = LoadStatus.Ready)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                result.copy(status = LoadStatus.Failed)
            }
        }
    }
    return result
}

@Composable
private fun AdminContent(model: AdminViewModel, initialTab: Tab) {
    CafeSystemBarStyle(darkHeader = false)

    val write by model.write.collectAsState()
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    val holder = rememberSaveableStateHolder()
    val colors = MaterialTheme.colorScheme
    BackHandler(tab != Tab.Overview) { tab = Tab.Overview }

    var refresh by rememberSaveable { mutableIntStateOf(0) }
    var catalogRealtimeRefresh by remember { mutableIntStateOf(0) }
    var staffRealtimeRefresh by remember { mutableIntStateOf(0) }
    var reportsRealtimeRefresh by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val preview = LocalInspectionMode.current
    LaunchedEffect(lifecycle, preview) {
        if (!preview) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                RetrofitClient.adminRealtime.events().collect { event ->
                    when (event) {
                        AdminRealtimeEvent.Connected -> {
                            catalogRealtimeRefresh++
                            staffRealtimeRefresh++
                            reportsRealtimeRefresh++
                        }
                        AdminRealtimeEvent.Disconnected -> Unit
                        is AdminRealtimeEvent.DataChanged -> when (event.resource) {
                            AdminDataResource.CATALOG -> catalogRealtimeRefresh++
                            AdminDataResource.STAFF -> staffRealtimeRefresh++
                            AdminDataResource.REPORTS -> reportsRealtimeRefresh++
                        }
                    }
                }
            }
        }
    }
    var twoWeeks by rememberSaveable { mutableStateOf(false) }
    val catalog = if (tab == Tab.Overview || tab == Tab.Products) {
        adminRead(refresh + catalogRealtimeRefresh, write.revision, tab) { model.catalog() }
    } else null
    val staff = if (tab == Tab.Overview || tab == Tab.Employees) {
        adminRead(refresh + staffRealtimeRefresh, write.revision, tab) { model.employees() }
    } else null
    val report = when (tab) {
        Tab.Overview -> adminRead(refresh + reportsRealtimeRefresh, write.revision) { model.report(14, rankingDays = 7) }
        Tab.Reports -> {
            val days = if (twoWeeks) 14 else 7
            adminRead(refresh + reportsRealtimeRefresh, write.revision, days) { model.report(days) }
        }
        else -> null
    }
    val status = LoadStatus.combine(
        catalog?.status ?: LoadStatus.Ready,
        staff?.status ?: LoadStatus.Ready,
        report?.status ?: LoadStatus.Ready
    )
    Scaffold(
        snackbarHost = { key(tab, refresh, twoWeeks) { CafeLoadFeedback(status) { refresh++ } } },
        bottomBar = {
            Column {
                HorizontalDivider(color = colors.outlineVariant)
                NavigationBar(
                    containerColor = colors.surface,
                    tonalElevation = 0.dp
                ) {
                    Tab.entries.forEach { item ->
                        val active = item == tab
                        NavigationBarItem(
                            selected = active,
                            onClick = { tab = item },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.onSurface,
                                selectedTextColor = colors.onSurface,
                                indicatorColor = colors.secondaryContainer,
                                unselectedIconColor = colors.onSurfaceVariant,
                                unselectedTextColor = colors.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            holder.SaveableStateProvider(tab.name) {
                val list = rememberLazyListState()
                val scope = rememberCoroutineScope()
                val overview = tab == Tab.Overview
                val header: @Composable () -> Unit = {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (overview) 0.dp else 16.dp)
                            .padding(top = 16.dp, bottom = if (overview) 0.dp else 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Muted("CAFE ADMIN")
                            Text(tab.label, style = MaterialTheme.typography.headlineSmall)
                        }
                        TextButton(onClick = {
                            refresh++
                            scope.launch { list.scrollToItem(0) }
                        }) { Text("Tải lại", color = colors.secondary) }
                    }
                }
                if (!overview) header()
                when (tab) {
                    Tab.Overview -> OverviewScreen(
                        catalog = catalog?.data,
                        employeeCount = staff?.data?.size,
                        report = report?.data,
                        list = list,
                        header = header,
                        openReports = { tab = Tab.Reports }
                    )
                    Tab.Products -> catalog?.data?.let { ProductsScreen(it, list, model) }
                    Tab.Employees -> staff?.data?.let { EmployeesScreen(it, list, model) }
                    Tab.Reports -> ReportsScreen(list, report?.data, twoWeeks) { twoWeeks = it }
                }
            }
        }
    }
    if (write.busy || write.error != null) AlertDialog(
        onDismissRequest = { if (!write.busy) model.dismissError() },
        containerColor = colors.surface,
        tonalElevation = 0.dp,
        text = { if (write.busy) CafeLoadingIndicator() else Text(write.error.orEmpty()) },
        confirmButton = { if (!write.busy) TextButton(model::dismissError) { Text("Đóng") } }
    )
}

@Preview(name = "Tổng quan", group = "Admin", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
private fun OverviewScreenPreview() = AdminPreview(Tab.Overview)

@Preview(name = "Sản phẩm", group = "Admin", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
private fun ProductsScreenPreview() = AdminPreview(Tab.Products)

@Preview(name = "Nhân viên", group = "Admin", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
private fun EmployeesScreenPreview() = AdminPreview(Tab.Employees)

@Preview(name = "Báo cáo", group = "Admin", widthDp = 393, heightDp = 850, showBackground = true)
@Composable
private fun ReportsScreenPreview() = AdminPreview(Tab.Reports)

@Composable
private fun AdminPreview(initialTab: Tab) {
    CafeTheme(CafeRole.Admin) {
        AdminContent(remember { AdminViewModel() }, initialTab)
    }
}

@Composable
internal fun Muted(value: String) {
    Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun Panel(
    modifier: Modifier = Modifier.fillMaxWidth(),
    active: Boolean = false,
    plain: Boolean = false,
    click: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    CafeCard(
        modifier = modifier,
        selected = active,
        useSurfaceContainer = !plain,
        border = BorderStroke(1.dp, if (active) colors.onSurface else colors.outline),
        onClick = click,
        content = content
    )
}
