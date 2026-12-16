package com.laxmikantsah.arrowescape.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.laxmikantsah.arrowescape.game.Direction

/**
 * Resolved visual theme variant used for token and direction-palette lookup.
 */
enum class ResolvedTheme {
    LIGHT,
    DARK,
    AMOLED
}

/**
 * Single source-of-truth direction color palette keyed by [ResolvedTheme] and [Direction].
 */
val DirectionArrowPalette: Map<ResolvedTheme, Map<Direction, Color>> = mapOf(
    ResolvedTheme.LIGHT to mapOf(
        Direction.UP to Color(0xFF16A34A),
        Direction.RIGHT to Color(0xFF2563EB),
        Direction.DOWN to Color(0xFFEA580C),
        Direction.LEFT to Color(0xFF9333EA),
        Direction.UP_LEFT to Color(0xFF0D9488),
        Direction.UP_RIGHT to Color(0xFF4F46E5),
        Direction.DOWN_LEFT to Color(0xFFDB2777),
        Direction.DOWN_RIGHT to Color(0xFF65A30D)
    ),
    ResolvedTheme.DARK to mapOf(
        Direction.UP to Color(0xFF4ADE80),
        Direction.RIGHT to Color(0xFF60A5FA),
        Direction.DOWN to Color(0xFFFB923C),
        Direction.LEFT to Color(0xFFC084FC),
        Direction.UP_LEFT to Color(0xFF2DD4BF),
        Direction.UP_RIGHT to Color(0xFF818CF8),
        Direction.DOWN_LEFT to Color(0xFFF472B6),
        Direction.DOWN_RIGHT to Color(0xFFA3E635)
    ),
    ResolvedTheme.AMOLED to mapOf(
        Direction.UP to Color(0xFF22C55E),
        Direction.RIGHT to Color(0xFF3B82F6),
        Direction.DOWN to Color(0xFFF97316),
        Direction.LEFT to Color(0xFFA855F7),
        Direction.UP_LEFT to Color(0xFF14B8A6),
        Direction.UP_RIGHT to Color(0xFF6366F1),
        Direction.DOWN_LEFT to Color(0xFFEC4899),
        Direction.DOWN_RIGHT to Color(0xFF84CC16)
    )
)

/**
 * Exact design tokens for Light, Dark, and AMOLED themes.
 */
@Immutable
data class ArrowEscapeColors(
    val resolvedTheme: ResolvedTheme,
    val background: Color,
    val surface: Color,
    val tile: Color,
    val tileBorder: Color,
    val tileOutline: Color,
    val arrow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentOn: Color,
    val success: Color,
    val danger: Color,
    val wall: Color,
    val scrim: Color,
    val tileElevation: Dp,
    val isDark: Boolean
) {
    /** Returns the direction-specific arrow glyph color for the current theme. */
    fun arrowColorFor(direction: Direction): Color =
        DirectionArrowPalette[resolvedTheme]?.get(direction) ?: arrow
}

val LightArrowEscapeColors = ArrowEscapeColors(
    resolvedTheme = ResolvedTheme.LIGHT,
    background = Color(0xFFF5F7FB),
    surface = Color(0xFFFFFFFF),
    tile = Color(0xFFFFFFFF),
    tileBorder = Color(0xFFE2E7F2),
    tileOutline = Color(0xFF000000),
    arrow = Color(0xFF1B2130),
    textPrimary = Color(0xFF11151F),
    textSecondary = Color(0xFF5A6478),
    accent = Color(0xFF4F6BFF),
    accentOn = Color(0xFFFFFFFF),
    success = Color(0xFF17C964),
    danger = Color(0xFFF0444B),
    wall = Color(0xFFC9D0DE),
    scrim = Color(0xCC11151F),
    tileElevation = 2.dp,
    isDark = false
)

val DarkArrowEscapeColors = ArrowEscapeColors(
    resolvedTheme = ResolvedTheme.DARK,
    background = Color(0xFF0E1116),
    surface = Color(0xFF171C24),
    tile = Color(0xFF1F2632),
    tileBorder = Color(0xFF2B3442),
    tileOutline = Color(0xE6000000),
    arrow = Color(0xFFE8EEF9),
    textPrimary = Color(0xFFF2F5FA),
    textSecondary = Color(0xFF98A3B5),
    accent = Color(0xFF6C8CFF),
    accentOn = Color(0xFF0B0F16),
    success = Color(0xFF2ED47A),
    danger = Color(0xFFFF5C63),
    wall = Color(0xFF2A3240),
    scrim = Color(0xAA000000),
    tileElevation = 0.dp,
    isDark = true
)

val AmoledArrowEscapeColors = ArrowEscapeColors(
    resolvedTheme = ResolvedTheme.AMOLED,
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0C),
    tile = Color(0xFF101114),
    tileBorder = Color(0xFF1C1E23),
    tileOutline = Color(0xFF000000),
    arrow = Color(0xFFFFFFFF),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF8B93A1),
    accent = Color(0xFF8B5CF6),
    accentOn = Color(0xFFFFFFFF),
    success = Color(0xFF34D399),
    danger = Color(0xFFFB7185),
    wall = Color(0xFF15171B),
    scrim = Color(0xCC000000),
    tileElevation = 0.dp,
    isDark = true
)
