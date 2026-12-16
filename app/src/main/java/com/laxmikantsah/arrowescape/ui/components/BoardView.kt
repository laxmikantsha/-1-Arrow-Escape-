package com.laxmikantsah.arrowescape.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.laxmikantsah.arrowescape.game.Board
import com.laxmikantsah.arrowescape.game.Direction
import com.laxmikantsah.arrowescape.game.GameRules
import com.laxmikantsah.arrowescape.game.Position
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme
import kotlin.math.roundToInt

/**
 * Transient animation model for an arrow sliding out along its ray after a legal tap.
 */
@Immutable
data class FlyingArrow(
    val id: Long,
    val row: Int,
    val col: Int,
    val direction: Direction
)

/**
 * Renders the interactive [board] grid centered within its available bounds without scrolling.
 * Uses [derivedStateOf] for free-arrow calculation and keys each cell individually for 60fps updates.
 */
@Composable
fun BoardView(
    board: Board,
    hintedPosition: Position?,
    shakeCell: Pair<Position, Int>?,
    flyingArrows: List<FlyingArrow>,
    reduceMotion: Boolean,
    colorblindSafe: Boolean,
    onCellTap: (row: Int, col: Int) -> Unit,
    onFlyingFinished: (id: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val freePositions by remember(board) {
        derivedStateOf { GameRules.freeArrowPositions(board).toSet() }
    }
    val hasFreeMoves = freePositions.isNotEmpty()

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val outerHorizontalPad = if (maxWidth < 380.dp && board.cols >= 8) 6.dp else 20.dp
        val boardInnerPad = if (maxWidth < 380.dp && board.cols >= 8) 8.dp else 16.dp
        val gap = 4.dp

        val availWidth = (maxWidth - outerHorizontalPad * 2 - boardInnerPad * 2).coerceAtLeast(120.dp)
        val availHeight = (maxHeight - boardInnerPad * 2).coerceAtLeast(120.dp)

        val cellFromWidth = (availWidth - gap * (board.cols - 1)) / board.cols
        val cellFromHeight = (availHeight - gap * (board.rows - 1)) / board.rows
        val rawCell = min(cellFromWidth, cellFromHeight)

        val maxFitCell = min(cellFromWidth, cellFromHeight)
        val cellSize: Dp = if (maxFitCell >= 40.dp) {
            rawCell.coerceIn(40.dp, 96.dp)
        } else {
            maxFitCell.coerceAtLeast(24.dp)
        }

        val gridWidth = cellSize * board.cols + gap * (board.cols - 1)
        val gridHeight = cellSize * board.rows + gap * (board.rows - 1)
        val boardShape = remember { RoundedCornerShape(16.dp) }

        Surface(
            modifier = Modifier
                .size(width = gridWidth + boardInnerPad * 2, height = gridHeight + boardInnerPad * 2),
            shape = boardShape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.tileBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(boardInnerPad)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(gap)
                ) {
                    for (r in 0 until board.rows) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            for (c in 0 until board.cols) {
                                key(r, c) {
                                    val cell = board[r, c]
                                    val isHinted = hintedPosition?.row == r && hintedPosition.col == c
                                    val shakeNonce = if (
                                        shakeCell != null &&
                                        shakeCell.first.row == r &&
                                        shakeCell.first.col == c
                                    ) {
                                        shakeCell.second
                                    } else {
                                        0
                                    }
                                    ArrowTile(
                                        row = r,
                                        col = c,
                                        cell = cell,
                                        cellSize = cellSize,
                                        isHinted = isHinted && hasFreeMoves,
                                        errorShakeNonce = shakeNonce,
                                        reduceMotion = reduceMotion,
                                        colorblindSafe = colorblindSafe,
                                        onTap = { onCellTap(r, c) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (!reduceMotion) {
                    val density = LocalDensity.current
                    val stridePx = with(density) { (cellSize + gap).toPx() }
                    val cornerRadius = cellSize * 0.18f
                    val flyingShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

                    for (flying in flyingArrows) {
                        key(flying.id) {
                            FlyingArrowOverlay(
                                flying = flying,
                                cellSize = cellSize,
                                stridePx = stridePx,
                                shape = flyingShape,
                                colorblindSafe = colorblindSafe,
                                onFinished = { onFlyingFinished(flying.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlyingArrowOverlay(
    flying: FlyingArrow,
    cellSize: Dp,
    stridePx: Float,
    shape: RoundedCornerShape,
    colorblindSafe: Boolean,
    onFinished: () -> Unit
) {
    val colors = ArrowEscapeTheme.colors
    val progress = remember { Animatable(0f) }
    LaunchedEffect(flying.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    val startX = flying.col * stridePx
    val startY = flying.row * stridePx
    val travel = stridePx * 1.45f
    val dx = flying.direction.dCol * travel * progress.value
    val dy = flying.direction.dRow * travel * progress.value

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (startX + dx).roundToInt(),
                    y = (startY + dy).roundToInt()
                )
            }
            .size(cellSize)
            .graphicsLayer { alpha = (1f - progress.value).coerceIn(0f, 1f) }
            .background(colors.tile, shape)
            .border(2.dp, colors.tileOutline, shape)
    ) {
        ArrowIcon(
            direction = flying.direction,
            tint = colors.arrowColorFor(flying.direction),
            strokeWidth = if (cellSize < 42.dp) 2.5.dp else 3.dp,
            colorblindSafe = colorblindSafe,
            modifier = Modifier
                .fillMaxSize()
                .padding(cellSize * 0.06f)
        )
    }
}
