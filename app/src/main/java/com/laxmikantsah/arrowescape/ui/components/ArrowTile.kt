package com.laxmikantsah.arrowescape.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.laxmikantsah.arrowescape.game.Cell
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme
import kotlin.math.roundToInt

/**
 * Renders a single board cell ([Cell.Empty], [Cell.Wall], or [Cell.Arrow]) with
 * a solid 2dp black outline drawn strictly inside the tile bounds, 18% corner radius,
 * direction-specific arrow colors, hint glow, error shake, and stacked-layer dots.
 */
@Composable
fun ArrowTile(
    row: Int,
    col: Int,
    cell: Cell,
    cellSize: Dp,
    isHinted: Boolean,
    errorShakeNonce: Int,
    reduceMotion: Boolean,
    colorblindSafe: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val cornerRadius = cellSize * 0.18f
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    when (cell) {
        is Cell.Empty -> {
            Box(modifier = modifier.size(cellSize))
        }

        is Cell.Wall -> {
            val wallCd = stringResource(R.string.cd_wall_tile)
            Box(
                modifier = modifier
                    .size(cellSize)
                    .clip(shape)
                    .background(colors.wall)
                    .border(2.dp, colors.tileOutline, shape)
                    .semantics { contentDescription = wallCd }
                    .testTag("wall_cell_${row}_${col}")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = size.minDimension * 0.28f
                    var x = -size.height
                    while (x < size.width + size.height) {
                        drawLine(
                            color = colors.tileBorder.copy(alpha = 0.55f),
                            start = Offset(x, 0f),
                            end = Offset(x + size.height, size.height),
                            strokeWidth = 1.5.dp.toPx()
                        )
                        x += step
                    }
                }
            }
        }

        is Cell.Arrow -> {
            val shakeOffset = remember { Animatable(0f) }
            LaunchedEffect(errorShakeNonce) {
                if (errorShakeNonce > 0 && !reduceMotion) {
                    val offsets = floatArrayOf(-10f, 10f, -8f, 8f, -4f, 0f)
                    for (target in offsets) {
                        shakeOffset.animateTo(
                            targetValue = target,
                            animationSpec = tween(durationMillis = 32)
                        )
                    }
                } else {
                    shakeOffset.snapTo(0f)
                }
            }

            val scaleAnim = remember { Animatable(1f) }
            LaunchedEffect(cell.layer, cell.direction) {
                if (!reduceMotion) {
                    scaleAnim.snapTo(0.80f)
                    scaleAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                } else {
                    scaleAnim.snapTo(1f)
                }
            }

            val hintPulse = if (isHinted && !reduceMotion) {
                val transition = rememberInfiniteTransition(label = "hintPulse")
                val pulse by transition.animateFloat(
                    initialValue = 0.45f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(550, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "hintAlpha"
                )
                pulse
            } else if (isHinted) {
                1f
            } else {
                0f
            }

            val arrowCd = stringResource(R.string.cd_arrow_tile, cell.direction.glyph, cell.layer)
            val arrowColor = colors.arrowColorFor(cell.direction)

            Surface(
                modifier = modifier
                    .size(cellSize)
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .graphicsLayer {
                        scaleX = scaleAnim.value
                        scaleY = scaleAnim.value
                    }
                    .clip(shape)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = androidx.compose.material3.ripple(),
                        onClick = onTap
                    )
                    .semantics { contentDescription = arrowCd }
                    .testTag("arrow_cell_${row}_${col}"),
                shape = shape,
                color = colors.tile,
                shadowElevation = colors.tileElevation,
                border = BorderStroke(2.dp, colors.tileOutline)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Inner hint highlight ring so the 2dp black tile border remains visible
                    if (isHinted) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val insetPx = 3.5.dp.toPx()
                            val innerCorner = (cornerRadius.toPx() - insetPx).coerceAtLeast(2f)
                            drawRoundRect(
                                color = colors.accent.copy(alpha = hintPulse),
                                topLeft = Offset(insetPx, insetPx),
                                size = Size(size.width - insetPx * 2, size.height - insetPx * 2),
                                cornerRadius = CornerRadius(innerCorner, innerCorner),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                        }
                    }

                    ArrowIcon(
                        direction = cell.direction,
                        tint = arrowColor,
                        strokeWidth = if (cellSize < 42.dp) 2.5.dp else 3.dp,
                        colorblindSafe = colorblindSafe,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(cellSize * 0.06f)
                    )

                    if (cell.layer > 1) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(
                                    top = (cellSize * 0.11f).coerceAtLeast(4.dp),
                                    end = (cellSize * 0.11f).coerceAtLeast(4.dp)
                                ),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            val dotSize = (cellSize * 0.095f).coerceIn(3.5.dp, 6.dp)
                            repeat(cell.layer) {
                                Box(
                                    modifier = Modifier
                                        .size(dotSize)
                                        .clip(CircleShape)
                                        .background(colors.textSecondary)
                                )
                            }
                        }
                    }

                    if (colorblindSafe) {
                        Text(
                            text = cell.direction.glyph,
                            color = colors.textSecondary,
                            fontSize = (cellSize.value * 0.17f).coerceIn(7f, 11f).sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 5.dp, bottom = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
