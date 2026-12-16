package com.laxmikantsah.arrowescape.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * Full-screen dim scrim overlay shown when the player clears a puzzle.
 */
@Composable
fun WinDialog(
    title: String,
    stars: Int,
    showStars: Boolean,
    moves: Int,
    elapsedSeconds: Int,
    bestTimeSeconds: Int?,
    isNewBestTime: Boolean,
    primaryActionLabel: String,
    showUnlockNext: Boolean,
    reduceMotion: Boolean,
    onPrimaryAction: () -> Unit,
    onUnlockNext: () -> Unit,
    onReplay: (() -> Unit)?,
    onLevelSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.scrim)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.tileBorder)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )

                if (showStars) {
                    Spacer(modifier = Modifier.height(16.dp))
                    StarRow(
                        stars = stars,
                        starSize = 40.dp,
                        animated = true,
                        reduceMotion = reduceMotion
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    StatColumn(
                        label = stringResource(R.string.stat_moves),
                        value = moves.toString()
                    )
                    StatColumn(
                        label = stringResource(R.string.stat_time),
                        value = stringResource(R.string.timer_seconds, elapsedSeconds)
                    )
                    if (bestTimeSeconds != null) {
                        StatColumn(
                            label = stringResource(R.string.stat_best_time),
                            value = stringResource(R.string.timer_seconds, bestTimeSeconds)
                        )
                    }
                }

                if (isNewBestTime) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.stat_new_best),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.success
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onPrimaryAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.accentOn
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("win_primary_button")
                ) {
                    Text(primaryActionLabel)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onReplay != null) {
                        OutlinedButton(
                            onClick = onReplay,
                            border = BorderStroke(1.dp, colors.tileBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("win_replay_button")
                        ) {
                            Text(stringResource(R.string.action_replay), color = colors.textPrimary)
                        }
                    }
                    TextButton(
                        onClick = onLevelSelect,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("win_levels_button")
                    ) {
                        Text(stringResource(R.string.action_level_select), color = colors.textSecondary)
                    }
                }

                if (showUnlockNext) {
                    TextButton(
                        onClick = onUnlockNext,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("win_unlock_next_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_unlock_next_level),
                            color = colors.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    val colors = ArrowEscapeTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )
    }
}
