package com.laxmikantsah.arrowescape.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.game.Direction
import com.laxmikantsah.arrowescape.navigation.DemoUiState
import com.laxmikantsah.arrowescape.ui.components.ArrowIcon
import com.laxmikantsah.arrowescape.ui.components.BoardView
import com.laxmikantsah.arrowescape.ui.components.SimpleTopBar
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * How to Play screen featuring 3 composable-illustrated rule cards and an interactive
 * 3x3 mini demo board.
 */
@Composable
fun HowToPlayScreen(
    demoState: DemoUiState,
    reduceMotion: Boolean,
    colorblindSafe: Boolean,
    onDemoTap: (row: Int, col: Int) -> Unit,
    onDemoFlyingFinished: (id: Long) -> Unit,
    onResetDemo: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors

    BackHandler { onBack() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SimpleTopBar(
                title = stringResource(R.string.how_to_play_title),
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StepCard(
                    title = stringResource(R.string.how_step_1_title),
                    description = stringResource(R.string.how_step_1_desc),
                    illustration = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniTilePreview(direction = Direction.RIGHT, highlighted = true)
                            MiniEmptySlot()
                            MiniEmptySlot()
                        }
                    }
                )

                StepCard(
                    title = stringResource(R.string.how_step_2_title),
                    description = stringResource(R.string.how_step_2_desc),
                    illustration = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniTilePreview(direction = Direction.UP, highlighted = false)
                            MiniTilePreview(direction = Direction.RIGHT, highlighted = true)
                        }
                    }
                )

                StepCard(
                    title = stringResource(R.string.how_step_3_title),
                    description = stringResource(R.string.how_step_3_desc),
                    illustration = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniWallPreview()
                            MiniTilePreview(direction = Direction.DOWN, layerDots = 2)
                        }
                    }
                )

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.tileBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.how_demo_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (demoState.isSolved) {
                                stringResource(R.string.how_demo_solved)
                            } else {
                                stringResource(R.string.how_demo_hint)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (demoState.isSolved) colors.success else colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        BoardView(
                            board = demoState.board,
                            hintedPosition = null,
                            shakeCell = demoState.shakeCell,
                            flyingArrows = demoState.flyingArrows,
                            reduceMotion = reduceMotion,
                            colorblindSafe = colorblindSafe,
                            onCellTap = onDemoTap,
                            onFlyingFinished = onDemoFlyingFinished,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onResetDemo,
                            border = BorderStroke(1.dp, colors.tileBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("how_demo_reset_button")
                        ) {
                            Text(
                                text = stringResource(R.string.how_demo_reset),
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun StepCard(
    title: String,
    description: String,
    illustration: @Composable () -> Unit
) {
    val colors = ArrowEscapeTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.tileBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            illustration()
        }
    }
}

@Composable
private fun MiniTilePreview(
    direction: Direction,
    highlighted: Boolean = false,
    layerDots: Int = 1
) {
    val colors = ArrowEscapeTheme.colors
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(shape)
            .background(colors.tile)
            .border(
                width = 2.dp,
                color = colors.tileOutline,
                shape = shape
            )
    ) {
        if (highlighted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .border(1.5.dp, colors.accent, RoundedCornerShape(5.dp))
            )
        }
        ArrowIcon(
            direction = direction,
            tint = colors.arrowColorFor(direction),
            strokeWidth = 2.2.dp,
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
        )
        if (layerDots > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                repeat(layerDots) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(colors.textSecondary)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniEmptySlot() {
    val colors = ArrowEscapeTheme.colors
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, colors.tileBorder.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
    )
}

@Composable
private fun MiniWallPreview() {
    val colors = ArrowEscapeTheme.colors
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(colors.wall)
            .border(2.dp, colors.tileOutline, RoundedCornerShape(8.dp))
    )
}
