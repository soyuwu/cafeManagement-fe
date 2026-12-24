package com.se114.cafe.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * Standard OutlinedTextField enforcing the active role's medium corner shape (12dp or 8dp in Admin).
 */
@Composable
fun CafeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    singleLine: Boolean = true,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    isError: Boolean = false,
    shape: Shape = MaterialTheme.shapes.medium,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        isError = isError,
        shape = shape,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it, style = MaterialTheme.typography.bodyMedium) } },
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        keyboardOptions = keyboardOptions,
        visualTransformation = visualTransformation
    )
}

/**
 * Flat Material 3 FilterChip with a minimum 44dp touch target, 1dp border, and proper disabled visuals.
 */
@Composable
fun CafeFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.small,
    useContainerHighlight: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center
            )
        },
        modifier = modifier.heightIn(min = 44.dp),
        shape = shape,
        elevation = null,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = scheme.surface,
            labelColor = scheme.onSurface,
            selectedContainerColor = if (useContainerHighlight) scheme.secondaryContainer else scheme.primary,
            selectedLabelColor = if (useContainerHighlight) scheme.onSurface else scheme.onPrimary,
            disabledContainerColor = scheme.surfaceContainerLow,
            disabledLabelColor = scheme.onSurface.copy(alpha = 0.38f),
            disabledSelectedContainerColor = scheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = enabled,
            selected = selected,
            borderColor = scheme.outline,
            selectedBorderColor = if (useContainerHighlight) scheme.onSurface else scheme.primary,
            disabledBorderColor = scheme.outline.copy(alpha = 0.38f),
            disabledSelectedBorderColor = scheme.outline.copy(alpha = 0.38f),
            borderWidth = 1.dp,
            selectedBorderWidth = 1.dp
        )
    )
}

/**
 * Unified single-choice Material 3 SegmentedButton row shared across Staff, Admin, and Customer.
 */
@Composable
fun <T> CafeSegmentedRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onDarkContainer: Boolean = false,
    compact: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val colors = if (onDarkContainer) {
        SegmentedButtonDefaults.colors(
            activeContainerColor = scheme.surface,
            activeContentColor = scheme.primary,
            activeBorderColor = scheme.outline,
            inactiveContainerColor = scheme.primary,
            inactiveContentColor = scheme.onPrimary,
            inactiveBorderColor = scheme.outline,
            disabledActiveContainerColor = scheme.surface.copy(alpha = 0.5f),
            disabledActiveContentColor = scheme.primary.copy(alpha = 0.38f),
            disabledActiveBorderColor = scheme.outline.copy(alpha = 0.38f),
            disabledInactiveContainerColor = scheme.primary,
            disabledInactiveContentColor = scheme.onPrimary.copy(alpha = 0.38f),
            disabledInactiveBorderColor = scheme.outline.copy(alpha = 0.38f)
        )
    } else {
        SegmentedButtonDefaults.colors(
            activeContainerColor = scheme.secondaryContainer,
            activeContentColor = scheme.onSecondaryContainer,
            activeBorderColor = scheme.secondary,
            inactiveContainerColor = scheme.surface,
            inactiveContentColor = scheme.onSurface,
            inactiveBorderColor = scheme.outline,
            disabledActiveContainerColor = scheme.surfaceVariant.copy(alpha = 0.5f),
            disabledActiveContentColor = scheme.onSurface.copy(alpha = 0.38f),
            disabledActiveBorderColor = scheme.outline.copy(alpha = 0.38f),
            disabledInactiveContainerColor = scheme.surfaceContainerLow,
            disabledInactiveContentColor = scheme.onSurface.copy(alpha = 0.38f),
            disabledInactiveBorderColor = scheme.outline.copy(alpha = 0.38f)
        )
    }

    SingleChoiceSegmentedButtonRow(modifier = modifier) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = options.size,
                    baseShape = MaterialTheme.shapes.medium
                ),
                icon = {},
                contentPadding = PaddingValues(horizontal = if (compact) 4.dp else 8.dp),
                colors = colors
            ) {
                Text(
                    text = label(option),
                    style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Material 3 ExposedDropdownMenuBox wrapper with flat 1px outlined menu styling and disabled support.
 */
@Composable
fun <T> CafeDropdown(
    selectedLabel: String,
    items: List<T>,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    selectedItem: T? = null,
    label: String? = null,
    enabled: Boolean = true,
    extraItems: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null
) {
    var expanded by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme

    ExposedDropdownMenuBox(
        expanded = enabled && expanded,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = modifier
    ) {
        CafeTextField(
            value = selectedLabel,
            onValueChange = {},
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = enabled),
            label = label,
            readOnly = true,
            enabled = enabled,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = enabled && expanded) }
        )
        ExposedDropdownMenu(
            expanded = enabled && expanded,
            onDismissRequest = { expanded = false },
            shape = MaterialTheme.shapes.medium,
            containerColor = scheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, scheme.outline)
        ) {
            items.forEach { item ->
                val isSelected = item == selectedItem
                DropdownMenuItem(
                    text = { Text(itemLabel(item)) },
                    modifier = if (isSelected) Modifier.background(scheme.secondaryContainer) else Modifier,
                    onClick = {
                        onSelect(item)
                        expanded = false
                    }
                )
            }
            extraItems?.invoke(this) { expanded = false }
        }
    }
}
