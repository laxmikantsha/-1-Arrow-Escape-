package com.laxmikantsah.arrowescape.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.laxmikantsah.arrowescape.game.Direction

/**
 * Draws an elongated arrow pointing in [direction] using a Compose [Path]
 * (shaft ~72% of cell, head width ~40% of cell, 3dp stroke with rounded caps and joins).
 * In [colorblindSafe] mode, adds direction-distinctive shaft/tail marks so directions
 * remain distinguishable without relying on color alone.
 */
@Composable
fun ArrowIcon(
    direction: Direction,
    tint: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 3.dp,
    colorblindSafe: Boolean = false
) {
    val headPath = remember { Path() }
    val notchPath = remember { Path() }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokePx = strokeWidth.toPx().coerceAtMost(minOf(w, h) * 0.14f)
        val cx = w / 2f
        val cy = h / 2f

        rotate(degrees = direction.angleDegrees, pivot = Offset(cx, cy)) {
            val headTipY = h * 0.14f
            val headBaseY = h * 0.36f
            val shaftStartY = h * 0.86f
            val shaftEndY = h * 0.22f
            val headHalfWidth = w * 0.20f

            // Elongated shaft (~72% of tile height)
            drawLine(
                color = tint,
                start = Offset(cx, shaftStartY),
                end = Offset(cx, shaftEndY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )

            // Open/filled crisp chevron-triangle head (~40% width) with rounded joins
            headPath.reset()
            headPath.moveTo(cx, headTipY)
            headPath.lineTo(cx - headHalfWidth, headBaseY)
            headPath.lineTo(cx + headHalfWidth, headBaseY)
            headPath.close()

            drawPath(path = headPath, color = tint)
            drawPath(
                path = headPath,
                color = tint,
                style = Stroke(
                    width = strokePx * 0.7f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Colorblind-safe geometric distinctions on the shaft/tail
            if (colorblindSafe) {
                when (direction) {
                    Direction.UP, Direction.DOWN -> {
                        // Single perpendicular tail bar
                        drawLine(
                            color = tint,
                            start = Offset(cx - w * 0.12f, shaftStartY),
                            end = Offset(cx + w * 0.12f, shaftStartY),
                            strokeWidth = strokePx * 0.85f,
                            cap = StrokeCap.Round
                        )
                    }
                    Direction.LEFT, Direction.RIGHT -> {
                        // Double cross-notch on shaft
                        val y1 = h * 0.68f
                        val y2 = h * 0.78f
                        drawLine(
                            color = tint,
                            start = Offset(cx - w * 0.10f, y1),
                            end = Offset(cx + w * 0.10f, y1),
                            strokeWidth = strokePx * 0.75f,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = tint,
                            start = Offset(cx - w * 0.10f, y2),
                            end = Offset(cx + w * 0.10f, y2),
                            strokeWidth = strokePx * 0.75f,
                            cap = StrokeCap.Round
                        )
                    }
                    Direction.UP_LEFT, Direction.UP_RIGHT -> {
                        // Tail chevron fletching
                        notchPath.reset()
                        notchPath.moveTo(cx - w * 0.12f, shaftStartY - h * 0.05f)
                        notchPath.lineTo(cx, shaftStartY - h * 0.13f)
                        notchPath.lineTo(cx + w * 0.12f, shaftStartY - h * 0.05f)
                        drawPath(
                            path = notchPath,
                            color = tint,
                            style = Stroke(
                                width = strokePx * 0.75f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                    Direction.DOWN_LEFT, Direction.DOWN_RIGHT -> {
                        // Tail circle dot + fletching
                        drawCircle(
                            color = tint,
                            radius = strokePx * 0.85f,
                            center = Offset(cx, shaftStartY - h * 0.04f)
                        )
                    }
                }
            }
        }
    }
}
