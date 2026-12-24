package com.se114.cafe.feature.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.se114.cafe.ui.components.CafeCard
import com.se114.cafe.ui.components.CafeSystemBarStyle
import com.se114.cafe.ui.theme.CafeRole
import com.se114.cafe.ui.theme.CafeTheme
import kotlinx.coroutines.CancellationException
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

private data class AdminRead<T>(val data: T? = null, val error: String? = null)

@Composable
private fun <T> adminRead(refresh: Int, revision: Int, period: Int = 0, fetch: suspend () -> T): AdminRead<T> {
    var result by remember(period) { mutableStateOf(AdminRead<T>()) }
    val preview = LocalInspectionMode.current
    LaunchedEffect(refresh, revision, period) {
        if (!preview) {
            result = result.copy(error = null)
            result = try {
                AdminRead(data = fetch())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                result.copy(error = adminError(e))
            }
        }
    }
    return result
}

@Composable
private fun ReadStatus(read: AdminRead<*>) {
    if (read.error != null) Banner(read.error, "Không tải được dữ liệu")
    else if (read.data == null) LinearProgressIndicator(Modifier.fillMaxWidth())
}

@Composable
private fun AdminContent(model: AdminViewModel, initialTab: Tab) {
    CafeSystemBarStyle(darkHeader = false)

    val write by model.write.collectAsState()
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    val holder = rememberSaveableStateHolder()
    val colors = MaterialTheme.colorScheme
    BackHandler(tab != Tab.Overview) { tab = Tab.Overview }

    Scaffold(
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
                var refresh by rememberSaveable { mutableIntStateOf(0) }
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
                    Tab.Overview -> {
                        val catalog = adminRead(refresh, write.revision) { model.catalog() }
                        val staff = adminRead(refresh, write.revision) { model.employees() }
                        val report = adminRead(refresh, write.revision) { model.report(14, rankingDays = 7) }
                        OverviewScreen(
                            catalog = catalog.data,
                            employeeCount = staff.data?.size,
                            report = report.data,
                            list = list,
                            header = header,
                            status = { ReadStatus(catalog); ReadStatus(staff); ReadStatus(report) },
                            openReports = { tab = Tab.Reports }
                        )
                    }
                    Tab.Products -> {
                        val catalog = adminRead(refresh, write.revision) { model.catalog() }
                        ReadStatus(catalog)
                        catalog.data?.let { ProductsScreen(it, list, model) }
                    }
                    Tab.Employees -> {
                        val staff = adminRead(refresh, write.revision) { model.employees() }
                        ReadStatus(staff)
                        staff.data?.let { EmployeesScreen(it, list, model) }
                    }
                    Tab.Reports -> {
                        var twoWeeks by rememberSaveable { mutableStateOf(false) }
                        val days = if (twoWeeks) 14 else 7
                        val report = adminRead(refresh, write.revision, days) { model.report(days) }
                        ReportsScreen(list, report.data, twoWeeks, { twoWeeks = it }) { ReadStatus(report) }
                    }
                }
            }
        }
    }
    if (write.busy || write.error != null) AlertDialog(
        onDismissRequest = { if (!write.busy) model.dismissError() },
        containerColor = colors.surface,
        tonalElevation = 0.dp,
        text = { Text(write.error ?: "Đang lưu…") },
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
internal fun Banner(message: String, title: String) {
    val colors = MaterialTheme.colorScheme
    CafeCard(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        containerColor = colors.errorContainer,
        border = BorderStroke(1.dp, colors.error),
        contentPadding = PaddingValues(12.dp),
        verticalSpacing = 2.dp
    ) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = colors.onErrorContainer)
        Text(message, style = MaterialTheme.typography.bodySmall, color = colors.onErrorContainer)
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
