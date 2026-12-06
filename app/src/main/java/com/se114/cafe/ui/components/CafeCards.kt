package com.se114.cafe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.se114.cafe.ui.theme.cafeColors

enum class CafeStatusTone { Success, Warning, Info, Error, Neutral }

/**
 * Flat status pill pairing semantic foreground text with a muted tinted container (DESIGN.md section 5).
 * Neutral badges add a 1px outline so they remain legible when placed inside selected secondaryContainer cards.
 */
@Composable
fun StatusBadge(
    label: String,
    tone: CafeStatusTone = CafeStatusTone.Neutral,
    modifier: Modifier = Modifier
) {
    val extended = MaterialTheme.cafeColors
    val scheme = MaterialTheme.colorScheme
    val (ink, fill) = when (tone) {
        CafeStatusTone.Success -> extended.ok to extended.okBg
        CafeStatusTone.Warning -> extended.warn to extended.warnBg
        CafeStatusTone.Info -> extended.info to extended.infoBg
        CafeStatusTone.Error -> extended.err to extended.errBg
        CafeStatusTone.Neutral -> scheme.onSurface to scheme.surfaceVariant
    }
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = fill,
        contentColor = ink,
        border = if (tone == CafeStatusTone.Neutral) BorderStroke(1.dp, scheme.outline) else null
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

/**
 * Flat Material 3 OutlinedCard wrapper enforcing 0.dp elevation, strict 1dp borders (DESIGN.md §1.1 & §6),
 * and proper Material 3 disabled visual feedback when [enabled] is false.
 */
@Composable
fun CafeCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
    useSurfaceContainer: Boolean = false,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = when {
        selected -> MaterialTheme.colorScheme.secondaryContainer
        useSurfaceContainer -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surface
    },
    border: BorderStroke = BorderStroke(
        width = 1.dp,
        color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline
    ),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    verticalSpacing: Dp = 8.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val colors = CardDefaults.outlinedCardColors(
        containerColor = containerColor,
        contentColor = scheme.onSurface,
        disabledContainerColor = scheme.surfaceContainerLow,
        disabledContentColor = scheme.onSurface.copy(alpha = 0.38f)
    )
    val effectiveBorder = if (enabled) {
        border
    } else {
        BorderStroke(1.dp, scheme.outline.copy(alpha = 0.38f))
    }
    val elevation = CardDefaults.outlinedCardElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        draggedElevation = 0.dp,
        disabledElevation = 0.dp
    )
    val body: @Composable ColumnScope.() -> Unit = {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content
        )
    }
    if (onClick == null) {
        OutlinedCard(
            modifier = modifier,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = effectiveBorder,
            content = body
        )
    } else {
        OutlinedCard(
            onClick = onClick,
            modifier = modifier.semantics { this.selected = selected },
            enabled = enabled,
            shape = shape,
            colors = colors,
            elevation = elevation,
            border = effectiveBorder,
            content = body
        )
    }
}
