package com.se114.cafe.feature.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.se114.cafe.ui.components.CafeCard
import com.se114.cafe.ui.components.CafeStatusTone
import com.se114.cafe.ui.components.CafeTopBar
import com.se114.cafe.ui.components.StatusBadge

@Composable
internal fun StaffHeader(
    title: String,
    back: (() -> Unit)? = null,
    subtitle: String? = null,
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) = CafeTopBar(
    title = title,
    subtitle = subtitle,
    onBack = back,
    darkHeader = true,
    actions = trailing,
    bottomContent = bottomContent
)

@Composable
internal fun OrderPanel(
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    CafeCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (emphasized) colors.secondary else colors.outline
        ),
        onClick = onClick,
        content = content
    )
}

@Composable
internal fun OrderAction(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null
) = Button(
    onClick = onClick,
    modifier = modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp),
    enabled = enabled,
    shape = MaterialTheme.shapes.medium
) {
    if (leadingIcon != null) {
        Icon(
            imageVector = leadingIcon,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.IconSize)
        )
        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
    }
    Text(label)
}

@Composable
internal fun PaymentTag(status: String) {
    val (label, tone) = when (status) {
        "PAID" -> "Đã thanh toán" to CafeStatusTone.Success
        "REFUNDED" -> "Đã hoàn tiền" to CafeStatusTone.Error
        "UNPAID" -> "Chưa thanh toán" to CafeStatusTone.Warning
        else -> status to CafeStatusTone.Neutral
    }
    StatusBadge(label, tone)
}

@Composable
internal fun PriceRow(label: String, amount: String) = Row(
    Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp)
) {
    Text(label, Modifier.weight(1f))
    Text(amount, style = MaterialTheme.typography.titleMedium)
}
