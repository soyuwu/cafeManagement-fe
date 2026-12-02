package com.se114.cafe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class CafeRole { Staff, Customer, Admin }

/**
 * Extended design tokens outside Material 3 standard slots: shared semantic status colors
 * and role-specific accent/decorative colors defined in DESIGN.md.
 */
@Immutable
data class CafeExtendedColors(
    val emphasis: Color,
    val pressed: Color,
    val decorative: Color,
    val decorativeAlt: Color,
    val ok: Color = StatusOk,
    val okBg: Color = StatusOkBg,
    val warn: Color = StatusWarn,
    val warnBg: Color = StatusWarnBg,
    val info: Color = StatusInfo,
    val infoBg: Color = StatusInfoBg,
    val err: Color = StatusErr,
    val errBg: Color = StatusErrBg
)

val LocalCafeExtendedColors = staticCompositionLocalOf {
    CafeExtendedColors(
        emphasis = StaffDarkRoast,
        pressed = StaffWalnut,
        decorative = StaffCaramel,
        decorativeAlt = StaffTint
    )
}

/** Exposes extended cafe colors directly on [MaterialTheme] alongside colorScheme, typography, and shapes. **/
val MaterialTheme.cafeColors: CafeExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCafeExtendedColors.current

private fun cafeLightPalette(
    primary: Color,
    selected: Color,
    background: Color,
    ink: Color,
    muted: Color,
    line: Color,
    tint: Color,
    surfaceContainer: Color = Color.White
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    secondary = selected,
    onSecondary = Color.White,
    secondaryContainer = tint,
    onSecondaryContainer = ink,
    background = background,
    onBackground = ink,
    surface = Color.White,
    onSurface = ink,
    surfaceVariant = tint,
    onSurfaceVariant = muted,
    surfaceContainer = surfaceContainer,
    surfaceTint = Color.Transparent,
    outline = line,
    outlineVariant = line,
    error = StatusErr,
    onError = Color.White,
    errorContainer = StatusErrBg,
    onErrorContainer = StatusErr
)

private val staffColorScheme = cafeLightPalette(
    primary = StaffEspresso,
    selected = StaffWalnut,
    background = StaffLinen,
    ink = StaffInk,
    muted = StaffMuted,
    line = StaffLine,
    tint = StaffTint
)

private val customerColorScheme = cafeLightPalette(
    primary = CustMocha,
    selected = CustRoast,
    background = CustCream,
    ink = CustInk,
    muted = CustMuted,
    line = CustLine,
    tint = CustLatte
)

private val adminColorScheme = cafeLightPalette(
    primary = AdminInk,
    selected = AdminBrown,
    background = AdminWhite,
    ink = AdminInk,
    muted = AdminMuted,
    line = AdminLine,
    tint = AdminSand,
    surfaceContainer = AdminPaper
)

private val staffExtendedColors = CafeExtendedColors(
    emphasis = StaffDarkRoast,
    pressed = StaffWalnut,
    decorative = StaffCaramel,
    decorativeAlt = StaffTint
)

private val customerExtendedColors = CafeExtendedColors(
    emphasis = CustTerracotta,
    pressed = CustRoast,
    decorative = CustCaramel,
    decorativeAlt = CustSage
)

private val adminExtendedColors = CafeExtendedColors(
    emphasis = AdminInk,
    pressed = AdminCharcoal,
    decorative = AdminTan,
    decorativeAlt = AdminSand
)

private val defaultShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp)
)

// DESIGN.md section 6: Admin uses tighter 6/8/10dp corners for data-dense surfaces.
private val adminShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp)
)

/**
 * Applies the flat Material 3 theme locked to light role palettes (no dynamicColor or Dark Mode override).
 */
@Composable
fun CafeTheme(role: CafeRole = CafeRole.Staff, content: @Composable () -> Unit) {
    val colorScheme = when (role) {
        CafeRole.Staff -> staffColorScheme
        CafeRole.Customer -> customerColorScheme
        CafeRole.Admin -> adminColorScheme
    }
    val extendedColors = when (role) {
        CafeRole.Staff -> staffExtendedColors
        CafeRole.Customer -> customerExtendedColors
        CafeRole.Admin -> adminExtendedColors
    }
    val shapes = if (role == CafeRole.Admin) adminShapes else defaultShapes

    CompositionLocalProvider(LocalCafeExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapes,
            content = content
        )
    }
}
