package com.laxmikantsah.arrowescape.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * Row of filled and outlined hearts displayed below the game title in Strict mode.
 */
@Composable
fun HeartRow(
    heartsRemaining: Int,
    maxHearts: Int,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val fullCd = stringResource(R.string.cd_heart_full)
    val emptyCd = stringResource(R.string.cd_heart_empty)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until maxHearts) {
            val filled = i < heartsRemaining
            Icon(
                imageVector = if (filled) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = if (filled) fullCd else emptyCd,
                tint = if (filled) colors.danger else colors.textSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Top bar for the Game screen (56dp min height): Back, centered title + hearts/timer,
 * and right-aligned Undo, Hint, and Settings actions.
 */
@Composable
fun GameTopBar(
    title: String,
    strictMode: Boolean,
    heartsRemaining: Int,
    maxHearts: Int,
    timedMode: Boolean,
    remainingSeconds: Int,
    canUndo: Boolean,
    undosRemaining: Int?,
    hintsRemaining: Int,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("game_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = colors.textPrimary
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (strictMode || timedMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (strictMode && maxHearts > 0) {
                        HeartRow(heartsRemaining = heartsRemaining, maxHearts = maxHearts)
                    }
                    if (timedMode) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (remainingSeconds <= 10) {
                                colors.danger.copy(alpha = 0.16f)
                            } else {
                                colors.surface
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = if (remainingSeconds <= 10) colors.danger else colors.textSecondary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = stringResource(R.string.timer_seconds, remainingSeconds),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (remainingSeconds <= 10) colors.danger else colors.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        Box(contentAlignment = Alignment.TopEnd) {
            IconButton(
                onClick = onUndo,
                enabled = canUndo,
                modifier = Modifier.testTag("game_undo_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = stringResource(R.string.cd_undo),
                    tint = if (canUndo) colors.textPrimary else colors.textSecondary.copy(alpha = 0.4f)
                )
            }
            if (undosRemaining != null) {
                Text(
                    text = stringResource(R.string.undo_badge, undosRemaining),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = 6.dp, end = 6.dp)
                )
            }
        }

        IconButton(
            onClick = onHint,
            modifier = Modifier.testTag("game_top_hint_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Lightbulb,
                contentDescription = stringResource(R.string.cd_hint),
                tint = if (hintsRemaining > 0) colors.textPrimary else colors.textSecondary.copy(alpha = 0.4f)
            )
        }

        IconButton(
            onClick = onSettings,
            modifier = Modifier.testTag("game_settings_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                tint = colors.textPrimary
            )
        }
    }
}

/**
 * Simple top bar used by Level Select, Settings, and How to Play screens.
 */
@Composable
fun SimpleTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("screen_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = colors.textPrimary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}
