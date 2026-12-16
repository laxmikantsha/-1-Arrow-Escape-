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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.game.LossReason
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * Full-screen dim scrim overlay shown when the player loses (hearts reach 0 or timer reaches 0).
 */
@Composable
fun LoseDialog(
    reason: LossReason,
    canUndo: Boolean,
    canRetry: Boolean,
    showUnlockNext: Boolean,
    autoRestartSeconds: Int? = null,
    onRetry: () -> Unit,
    onUndo: () -> Unit,
    onUnlockNext: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val title = when (reason) {
        LossReason.OUT_OF_HEARTS -> stringResource(R.string.lose_title_hearts)
        LossReason.TIME_UP -> stringResource(R.string.lose_title_time)
    }
    val subtitle = when (reason) {
        LossReason.OUT_OF_HEARTS -> stringResource(R.string.lose_subtitle_hearts)
        LossReason.TIME_UP -> stringResource(R.string.lose_subtitle_time)
    }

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
                .widthIn(max = 360.dp),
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
                    color = colors.danger
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                if (autoRestartSeconds != null && canRetry) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.lose_restarting_in, autoRestartSeconds),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.accent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("lose_auto_restart_text")
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))

                if (canRetry) {
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.accentOn
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lose_retry_button")
                    ) {
                        Text(stringResource(R.string.action_retry))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (canUndo && reason == LossReason.OUT_OF_HEARTS) {
                        OutlinedButton(
                            onClick = onUndo,
                            border = BorderStroke(1.dp, colors.tileBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("lose_undo_button")
                        ) {
                            Text(stringResource(R.string.action_undo), color = colors.textPrimary)
                        }
                    }
                    TextButton(
                        onClick = onHome,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("lose_home_button")
                    ) {
                        Text(stringResource(R.string.action_home), color = colors.textSecondary)
                    }
                }

                if (showUnlockNext) {
                    TextButton(
                        onClick = onUnlockNext,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lose_unlock_next_button")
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

/**
 * Confirmation dialog shown when unlocking level N+1 before 3 failed attempts.
 */
@Composable
fun UnlockNextConfirmDialog(
    nextLevelNumber: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = ArrowEscapeTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text(
                text = stringResource(R.string.unlock_confirm_title, nextLevelNumber),
                color = colors.textPrimary
            )
        },
        text = {
            Text(
                text = stringResource(R.string.unlock_confirm_message, nextLevelNumber),
                color = colors.textSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.accentOn
                ),
                modifier = Modifier.testTag("unlock_confirm_button")
            ) {
                Text(stringResource(R.string.action_unlock_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
            }
        }
    )
}
