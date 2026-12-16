package com.laxmikantsah.arrowescape.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.data.PlayerProgress
import com.laxmikantsah.arrowescape.game.DifficultyTier
import com.laxmikantsah.arrowescape.ui.components.AdBannerSlot
import com.laxmikantsah.arrowescape.ui.components.SimpleTopBar
import com.laxmikantsah.arrowescape.ui.components.StarRow
import com.laxmikantsah.arrowescape.ui.components.UnlockNextConfirmDialog
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * Displays either the 6 difficulty tier cards or the 5-column level grid for a chosen tier.
 * Long-pressing an unlocked level tile opens a menu with an "Unlock next level" option.
 */
@Composable
fun LevelSelectScreen(
    progress: PlayerProgress,
    selectedTier: DifficultyTier?,
    pendingUnlockSourceLevel: Int?,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onSelectTier: (DifficultyTier?) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onRequestUnlockNext: (Int) -> Unit,
    onConfirmUnlockNext: (Int) -> Unit,
    onDismissUnlockConfirm: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    var longPressedLevel by remember { mutableStateOf<Int?>(null) }
    val contentMaxWidth = if (widthSizeClass == WindowWidthSizeClass.Expanded) 860.dp else 600.dp
    val gridColumnCount = when (widthSizeClass) {
        WindowWidthSizeClass.Expanded -> 9
        WindowWidthSizeClass.Medium -> 7
        else -> 5
    }

    BackHandler {
        if (selectedTier != null) {
            onSelectTier(null)
        } else {
            onBackToHome()
        }
    }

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
                title = if (selectedTier != null) {
                    stringResource(R.string.tier_levels_header, selectedTier.title)
                } else {
                    stringResource(R.string.level_select_title)
                },
                onBack = {
                    if (selectedTier != null) onSelectTier(null) else onBackToHome()
                }
            )

            if (selectedTier == null) {
                TierListContent(
                    progress = progress,
                    onTierClick = { tier -> onSelectTier(tier) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = contentMaxWidth)
                )
            } else {
                TierLevelGridContent(
                    tier = selectedTier,
                    progress = progress,
                    columnCount = gridColumnCount,
                    onLevelClick = onSelectLevel,
                    onLevelLongClick = { lvl -> longPressedLevel = lvl },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = contentMaxWidth)
                )
            }

            AdBannerSlot()
        }
    }

    val menuLevel = longPressedLevel
    if (menuLevel != null) {
        AlertDialog(
            onDismissRequest = { longPressedLevel = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = stringResource(R.string.level_tile_menu_title, menuLevel),
                    color = colors.textPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        longPressedLevel = null
                        onSelectLevel(menuLevel)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        contentColor = colors.accentOn
                    )
                ) {
                    Text(stringResource(R.string.action_play_level))
                }
            },
            dismissButton = {
                if (menuLevel < DifficultyTier.TOTAL_CAMPAIGN_LEVELS) {
                    TextButton(
                        onClick = {
                            longPressedLevel = null
                            onRequestUnlockNext(menuLevel)
                        },
                        modifier = Modifier.testTag("level_menu_unlock_next")
                    ) {
                        Text(
                            text = stringResource(R.string.action_unlock_next_level),
                            color = colors.accent
                        )
                    }
                }
            }
        )
    }

    if (pendingUnlockSourceLevel != null) {
        UnlockNextConfirmDialog(
            nextLevelNumber = pendingUnlockSourceLevel + 1,
            onConfirm = { onConfirmUnlockNext(pendingUnlockSourceLevel) },
            onDismiss = onDismissUnlockConfirm
        )
    }
}

@Composable
private fun TierListContent(
    progress: PlayerProgress,
    onTierClick: (DifficultyTier) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(DifficultyTier.entries, key = { it.number }) { tier ->
            val unlocked = progress.isTierUnlocked(tier)
            val starsEarned = progress.starsForTier(tier)
            val clearedCount = progress.clearedCountForTier(tier)
            val fraction = clearedCount.toFloat() / tier.levelCount.toFloat()

            Surface(
                onClick = { if (unlocked) onTierClick(tier) },
                enabled = unlocked,
                shape = RoundedCornerShape(18.dp),
                color = if (unlocked) colors.surface else colors.surface.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, colors.tileBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tier_card_${tier.number}")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${tier.number}. ${tier.title}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) colors.textPrimary else colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (unlocked) {
                                    pluralStringResource(
                                        R.plurals.tier_grid_info,
                                        tier.levelCount,
                                        tier.rows,
                                        tier.cols,
                                        tier.levelCount
                                    )
                                } else {
                                    stringResource(R.string.tier_locked)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }

                        if (!unlocked) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.tier_locked),
                                tint = colors.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = colors.success,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(
                                        R.string.tier_stars_progress,
                                        starsEarned,
                                        tier.maxStars
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    LinearProgressIndicator(
                        progress = { fraction },
                        color = colors.accent,
                        trackColor = colors.tileBorder,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TierLevelGridContent(
    tier: DifficultyTier,
    progress: PlayerProgress,
    columnCount: Int,
    onLevelClick: (Int) -> Unit,
    onLevelLongClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val levels = (tier.startLevelNumber..tier.endLevelNumber).toList()

    LazyVerticalGrid(
        columns = GridCells.Fixed(columnCount),
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(levels, key = { it }) { levelNumber ->
            val unlocked = levelNumber <= progress.maxUnlockedLevel
            val record = progress.levelRecords[levelNumber]
            val stars = record?.stars ?: 0
            val skipped = record?.skipped == true

            val shape = RoundedCornerShape(14.dp)
            Surface(
                shape = shape,
                color = if (unlocked) colors.tile else colors.surface.copy(alpha = 0.55f),
                border = BorderStroke(
                    width = if (levelNumber == progress.maxUnlockedLevel) 2.dp else 1.dp,
                    color = if (levelNumber == progress.maxUnlockedLevel) colors.accent else colors.tileBorder
                ),
                modifier = Modifier
                    .heightIn(min = 60.dp)
                    .clip(shape)
                    .combinedClickable(
                        enabled = unlocked,
                        onClick = { onLevelClick(levelNumber) },
                        onLongClick = { onLevelLongClick(levelNumber) }
                    )
                    .testTag("level_tile_$levelNumber")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (!unlocked) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.level_number_label, levelNumber),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (skipped && stars == 0) {
                            Text(
                                text = stringResource(R.string.level_skipped_tag),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                                maxLines = 1
                            )
                        } else {
                            StarRow(stars = stars, starSize = 11.dp)
                        }
                    }
                }
            }
        }
    }
}
