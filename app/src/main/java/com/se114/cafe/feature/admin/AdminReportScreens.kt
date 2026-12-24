package com.se114.cafe.feature.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.se114.cafe.feature.menu.dong
import com.se114.cafe.network.api.RankedProduct
import com.se114.cafe.ui.components.CafeCard
import com.se114.cafe.ui.components.CafeDropdown
import com.se114.cafe.ui.components.CafeSegmentedRow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil

@Composable
internal fun OverviewScreen(
    catalog: Catalog?,
    employeeCount: Int?,
    report: AdminReport?,
    list: LazyListState,
    header: @Composable () -> Unit,
    status: @Composable () -> Unit,
    openReports: () -> Unit
) {
    LazyColumn(
        state = list,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { header() }
        item { Column { status() } }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Statistic("Sản phẩm", catalog?.products?.size, Modifier.weight(1f))
                Statistic("Còn bán", catalog?.products?.count { it.status == Availability.Available }, Modifier.weight(1f))
                Statistic("Nhân viên", employeeCount, Modifier.weight(1f))
            }
        }
        if (report == null) return@LazyColumn
        item { RevenueTotal(report.days.takeLast(7), "Doanh thu 7 ngày", openReports) }
        item { RevenueChart(report.days, overview = true) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Top 3 sản phẩm", style = MaterialTheme.typography.titleLarge)
                Muted("Theo số lượng bán trong 7 ngày")
            }
        }
        if (report.ranking.isEmpty()) item { Muted("Chưa có sản phẩm bán trong kỳ.") }
        itemsIndexed(report.ranking.take(3)) { index, product -> RankingCard(index + 1, product) }
    }
}

@Composable
internal fun ReportsScreen(
    list: LazyListState,
    report: AdminReport?,
    twoWeeks: Boolean,
    changePeriod: (Boolean) -> Unit,
    status: @Composable () -> Unit
) {
    var showRanking by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val reset: () -> Unit = { scope.launch { list.scrollToItem(0) } }
    Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        status()
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            CafeSegmentedRow(
                options = listOf(false, true),
                selected = showRanking,
                label = { if (it) "Top sản phẩm" else "Doanh thu" },
                onSelect = { rankingTab ->
                    showRanking = rankingTab
                    reset()
                },
                modifier = Modifier.weight(1.55f),
                compact = true
            )
            CafeDropdown(
                selectedLabel = if (twoWeeks) "14 ngày" else "7 ngày",
                items = listOf(false, true),
                itemLabel = { if (it) "14 ngày" else "7 ngày" },
                onSelect = { option ->
                    changePeriod(option)
                    reset()
                },
                modifier = Modifier.weight(1f),
                selectedItem = twoWeeks
            )
        }
    }
    HorizontalDivider()
    LazyColumn(state = list, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (report == null) return@LazyColumn
        val products = report.ranking
        val days = report.days
        if (showRanking) {
            item {
                Panel {
                    Text("Top sản phẩm theo số lượng bán", style = MaterialTheme.typography.titleMedium)
                    Muted("Trục dọc: số món • Trục ngang: thứ hạng")
                    if (products.isEmpty()) Muted("Chưa có sản phẩm bán trong kỳ.")
                    else BarChart(products.mapIndexed { index, product -> Bar("#${index + 1}", product.quantity.toDouble()) })
                }
            }
            item { Text("Chi tiết xếp hạng", style = MaterialTheme.typography.titleMedium) }
            itemsIndexed(products) { index, product -> RankingCard(index + 1, product) }
        } else {
            item { RevenueTotal(days, "Tổng doanh thu") }
            item { RevenueChart(days) }
            item { Text("Chi tiết theo ngày", style = MaterialTheme.typography.titleMedium) }
            items(days, key = { it.date.toEpochDay() }) { day ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth()) {
                        Text(day.label, Modifier.weight(1f), color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                        Text(dong(day.amount), style = MaterialTheme.typography.labelLarge)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun Statistic(label: String, value: Int?, modifier: Modifier) {
    CafeCard(
        modifier = modifier,
        useSurfaceContainer = true,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        contentPadding = PaddingValues(12.dp)
    ) {
        Muted(label)
        Text(value?.toString() ?: "—", style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun RevenueTotal(days: List<DayRevenue>, title: String, open: (() -> Unit)? = null) {
    Panel {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        Text(dong(days.sumOf { it.amount }), style = MaterialTheme.typography.headlineSmall)
        Muted("${days.first().date.format(fullDate)} – ${days.last().date.format(fullDate)}")
        if (open != null) TextButton(open) { Text("Xem báo cáo", color = MaterialTheme.colorScheme.secondary) }
    }
}

@Composable
private fun RevenueChart(days: List<DayRevenue>, overview: Boolean = false) {
    Panel(plain = overview) {
        Text("Doanh thu theo ngày", style = MaterialTheme.typography.titleMedium)
        Muted("Trục dọc: nghìn đồng")
        key(days.size) {
            BarChart(days.map { Bar(it.label, it.amount.movePointLeft(3).toDouble()) }, overview)
        }
        if (days.size > 7) Muted("Vuốt ngang biểu đồ để xem thêm ngày.")
    }
}

@Composable
private fun RankingCard(position: Int, product: RankedProduct) {
    Panel {
        Text("#$position · ${product.productName}", style = MaterialTheme.typography.titleMedium)
        Text("Đã bán: ${product.quantity} món", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Doanh thu: ${dong(product.revenue)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
    }
}

private val fullDate = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
private data class Bar(val label: String, val value: Double)

@Composable
private fun BarChart(bars: List<Bar>, latestFirst: Boolean = false) {
    if (bars.isEmpty()) return
    val step = ceil(bars.maxOf { it.value } / 4).coerceAtLeast(1.0)
    val ticks = (0..4).map { it * step }
    val maximum = ticks.last()
    val number = remember { NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN")) }

    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodySmall.copy(color = colors.onSurfaceVariant)
    val measurer = rememberTextMeasurer()
    val axes = ticks.map { measurer.measure(number.format(it), style) }
    val labels = bars.map { measurer.measure(it.label, style) }
    val description = bars.joinToString(", ") { "${it.label}: ${number.format(it.value)}" }
    val axisWidth = axes.maxOf { it.size.width }
    val density = LocalDensity.current
    val axisDp = with(density) { axisWidth.toDp() } + 4.dp
    val minSlot = with(density) { labels.maxOf { it.size.width }.toDp() } + 4.dp
    val scroll = rememberScrollState(if (latestFirst) Int.MAX_VALUE else 0)
    val top = axes.first().size.height / 2f
    BoxWithConstraints(Modifier.fillMaxWidth().semantics { contentDescription = description }) {
        val slot = maxOf(minSlot, (maxWidth - axisDp) / minOf(bars.size, 7))
        Row(Modifier.fillMaxWidth().height(240.dp)) {
            Canvas(Modifier.width(axisDp).fillMaxHeight()) {
                val bottom = size.height - labels.first().size.height - 8.dp.toPx()
                ticks.forEachIndexed { index, tick ->
                    val y = bottom - (bottom - top) * (tick / maximum).toFloat()
                    val label = axes[index]
                    drawText(label, topLeft = Offset(axisWidth - label.size.width.toFloat(), y - label.size.height / 2f))
                }
                drawLine(colors.outline, Offset(size.width, top), Offset(size.width, bottom), 1.dp.toPx())
            }
            Row(Modifier.weight(1f).horizontalScroll(scroll)) {
                Canvas(Modifier.width(slot * bars.size).fillMaxHeight()) {
                    val bottom = size.height - labels.first().size.height - 8.dp.toPx()
                    val height = bottom - top
                    ticks.forEach { tick ->
                        val y = bottom - height * (tick / maximum).toFloat()
                        drawLine(colors.outline, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                    }
                    val slotPx = slot.toPx()
                    bars.forEachIndexed { index, bar ->
                        val center = slotPx * (index + 0.5f)
                        val barHeight = height * (bar.value / maximum).toFloat()
                        drawRect(colors.secondary, Offset(center - slotPx / 4, bottom - barHeight), Size(slotPx / 2, barHeight))
                        val label = labels[index]
                        drawText(label, topLeft = Offset(center - label.size.width / 2f, bottom + 6.dp.toPx()))
                    }
                }
            }
        }
    }
}
