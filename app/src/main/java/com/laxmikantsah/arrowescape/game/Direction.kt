package com.laxmikantsah.arrowescape.game

/**
 * Represents the 8 possible arrow directions on the puzzle board.
 *
 * @property dRow Row delta per step along the ray.
 * @property dCol Column delta per step along the ray.
 * @property angleDegrees Clockwise rotation in degrees relative to [UP] (0 degrees).
 * @property isDiagonal True for the four 45-degree diagonal directions.
 * @property glyph Compact directional symbol used in colorblind-safe mode and accessibility labels.
 */
enum class Direction(
    val dRow: Int,
    val dCol: Int,
    val angleDegrees: Float,
    val isDiagonal: Boolean,
    val glyph: String
) {
    UP(dRow = -1, dCol = 0, angleDegrees = 0f, isDiagonal = false, glyph = "N"),
    UP_RIGHT(dRow = -1, dCol = 1, angleDegrees = 45f, isDiagonal = true, glyph = "NE"),
    RIGHT(dRow = 0, dCol = 1, angleDegrees = 90f, isDiagonal = false, glyph = "E"),
    DOWN_RIGHT(dRow = 1, dCol = 1, angleDegrees = 135f, isDiagonal = true, glyph = "SE"),
    DOWN(dRow = 1, dCol = 0, angleDegrees = 180f, isDiagonal = false, glyph = "S"),
    DOWN_LEFT(dRow = 1, dCol = -1, angleDegrees = 225f, isDiagonal = true, glyph = "SW"),
    LEFT(dRow = 0, dCol = -1, angleDegrees = 270f, isDiagonal = false, glyph = "W"),
    UP_LEFT(dRow = -1, dCol = -1, angleDegrees = 315f, isDiagonal = true, glyph = "NW");

    companion object {
        /** Cardinal directions (4-way movement). */
        val CARDINAL: List<Direction> = listOf(UP, DOWN, LEFT, RIGHT)

        /** All 8 directions (cardinal + diagonal). */
        val ALL: List<Direction> = entries.toList()
    }
}
