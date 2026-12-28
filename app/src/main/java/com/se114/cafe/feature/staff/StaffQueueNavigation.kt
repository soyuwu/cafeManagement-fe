package com.se114.cafe.feature.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.se114.cafe.network.dto.OrderResponse

internal val StaffOrderTab.icon get() = when (this) {
    StaffOrderTab.NEW -> Icons.AutoMirrored.Outlined.ReceiptLong
    StaffOrderTab.PREPARING -> Icons.Outlined.Coffee
    StaffOrderTab.READY -> Icons.Outlined.CheckCircle
    StaffOrderTab.PAYMENT -> Icons.Outlined.Payments
}

@Composable
internal fun StaffQueueNavigation(
    selected: StaffOrderTab,
    orders: List<OrderResponse>?,
    onSelect: (StaffOrderTab) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        val columns = if (maxWidth >= 680.dp * LocalDensity.current.fontScale) 4 else 2
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            StaffOrderTab.entries.chunked(columns).forEach { group ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { tab ->
                        val active = tab == selected
                        Surface(
                            modifier = Modifier.weight(1f).fillMaxHeight().clip(shape)
                                .selectable(active, role = Role.Tab) { onSelect(tab) },
                            shape = shape,
                            color = if (active) colors.secondary else colors.surface,
                            contentColor = if (active) colors.onSecondary else colors.onSurface,
                            border = BorderStroke(1.dp, if (active) colors.secondary else colors.outline)
                        ) {
                            Row(
                                Modifier.heightIn(min = 52.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(tab.icon, null, Modifier.size(20.dp))
                                Text(tab.label, Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                                if (orders != null) {
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = colors.secondaryContainer,
                                        contentColor = colors.onSecondaryContainer
                                    ) {
                                        Text(
                                            orders.count(tab::includes).toString(),
                                            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
