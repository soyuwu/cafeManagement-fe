package com.se114.cafe.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Synchronizes status bar icon contrast with the active screen header:
 * white icons on dark Espresso headers (Staff), dark icons on light surfaces (Customer/Admin).
 */
@Composable
fun CafeSystemBarStyle(darkHeader: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(view, darkHeader) {
            val window = view.context.findActivity()?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            val previous = controller?.isAppearanceLightStatusBars
            controller?.isAppearanceLightStatusBars = !darkHeader
            onDispose {
                if (previous != null) controller.isAppearanceLightStatusBars = previous
            }
        }
    }
}

/**
 * Single source of truth for Material 3 top chrome across Customer, Staff, and Admin.
 * Supports optional [subtitle], [actions], and [bottomContent] (e.g. Staff order-stage tabs)
 * while automatically synchronizing status bar icon contrast and TopAppBarDefaults.windowInsets.
 */
@Composable
fun CafeTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    darkHeader: Boolean = false,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    actions: @Composable RowScope.() -> Unit = {},
    bottomContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    CafeSystemBarStyle(darkHeader = darkHeader)

    val scheme = MaterialTheme.colorScheme
    val container = if (darkHeader) scheme.primary else scheme.background
    val content = if (darkHeader) scheme.onPrimary else scheme.onBackground
    val subtitleColor = if (darkHeader) scheme.onPrimary else scheme.onSurfaceVariant

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(container)
    ) {
        TopAppBar(
            windowInsets = windowInsets,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = container,
                scrolledContainerColor = container,
                navigationIconContentColor = content,
                titleContentColor = content,
                actionIconContentColor = content
            ),
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Quay lại"
                        )
                    }
                }
            },
            title = {
                if (subtitle == null) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                } else {
                    Column {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = subtitleColor
                        )
                        Text(title, style = MaterialTheme.typography.titleLarge)
                    }
                }
            },
            actions = actions
        )
        if (bottomContent != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                content = bottomContent
            )
        }
    }
}

/**
 * Flat Material 3 ModalBottomSheet deriving top corners from MaterialTheme.shapes.large
 * (14dp Customer/Staff, 10dp Admin) with 0.dp tonal elevation, standard M3 DragHandle,
 * and a 1px divider separating the sheet header from its body content.
 */
@Composable
fun CafeBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val sheetShape = MaterialTheme.shapes.large.copy(
        bottomStart = CornerSize(0.dp),
        bottomEnd = CornerSize(0.dp)
    )
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        shape = sheetShape,
        containerColor = scheme.surface,
        contentColor = scheme.onSurface,
        tonalElevation = 0.dp,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = scheme.outline)
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (title != null) {
                Text(title, style = MaterialTheme.typography.titleLarge)
            }
            HorizontalDivider(thickness = 1.dp, color = scheme.outline)
            content()
        }
    }
}
