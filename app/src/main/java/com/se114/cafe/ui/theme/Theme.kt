package com.se114.cafe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalTonalElevationEnabled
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

/** Exposes extended café colors directly on [MaterialTheme] alongside colorScheme, typography, and shapes. */
val MaterialTheme.cafeColors: CafeExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalCafeExtendedColors.current

/**
 * Maps all 48 Material 3 lightColorScheme slots explicitly to DESIGN.md role tokens so no component
 * ever falls back to M3's baseline purple/lavender palette.
 */
private fun cafeLightPalette(
    primary: Color,
    selected: Color,
    tertiary: Color,
    background: Color,
    ink: Color,
    muted: Color,
    line: Color,
    tint: Color,
    surfaceContainer: Color = Color.White
): ColorScheme = lightColorScheme(
    primary = primary,
    onPrimary = Color.White,
    primaryContainer = tint,
    onPrimaryContainer = ink,
    inversePrimary = tint,
    secondary = selected,
    onSecondary = Color.White,
    secondaryContainer = tint,
    onSecondaryContainer = ink,
    tertiary = tertiary,
    onTertiary = Color.White,
    tertiaryContainer = tint,
    onTertiaryContainer = ink,
    background = background,
    onBackground = ink,
    surface = Color.White,
    onSurface = ink,
    surfaceVariant = tint,
    onSurfaceVariant = muted,
    surfaceTint = Color.Transparent,
    inverseSurface = ink,
    inverseOnSurface = Color.White,
    error = StatusErr,
    onError = Color.White,
    errorContainer = StatusErrBg,
    onErrorContainer = StatusErr,
    outline = line,
    outlineVariant = line,
    scrim = ink,
    surfaceBright = Color.White,
    surfaceDim = tint,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = background,
    surfaceContainer = surfaceContainer,
    surfaceContainerHigh = surfaceContainer,
    surfaceContainerHighest = tint,
    primaryFixed = tint,
    primaryFixedDim = line,
    onPrimaryFixed = ink,
    onPrimaryFixedVariant = muted,
    secondaryFixed = tint,
    secondaryFixedDim = line,
    onSecondaryFixed = ink,
    onSecondaryFixedVariant = muted,
    tertiaryFixed = tint,
    tertiaryFixedDim = line,
    onTertiaryFixed = ink,
    onTertiaryFixedVariant = muted
)

private val staffColorScheme = cafeLightPalette(
    primary = StaffEspresso,
    selected = StaffWalnut,
    tertiary = StaffDarkRoast,
    background = StaffLinen,
    ink = StaffInk,
    muted = StaffMuted,
    line = StaffLine,
    tint = StaffTint
)

private val customerColorScheme = cafeLightPalette(
    primary = CustMocha,
    selected = CustRoast,
    tertiary = CustTerracotta,
    background = CustCream,
    ink = CustInk,
    muted = CustMuted,
    line = CustLine,
    tint = CustLatte
)

private val adminColorScheme = cafeLightPalette(
    primary = AdminInk,
    selected = AdminBrown,
    tertiary = AdminCharcoal,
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

// Lock all 5 Material 3 shape slots (including extraSmall & extraLarge for dialogs/menus) to DESIGN.md §6.
private val defaultShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(14.dp)
)

// DESIGN.md section 6: Admin uses tighter 6/8/10dp corners for data-dense surfaces.
private val adminShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(10.dp)
)

/**
 * Applies the flat Material 3 theme locked to light role palettes (no dynamicColor, no Dark Mode override,
 * and tonal elevation globally disabled per DESIGN.md section 1.1).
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

    CompositionLocalProvider(
        LocalCafeExtendedColors provides extendedColors,
        LocalTonalElevationEnabled provides false
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapes,
            content = content
        )
    }
}
