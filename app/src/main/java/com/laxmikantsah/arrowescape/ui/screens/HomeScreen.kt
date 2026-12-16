package com.laxmikantsah.arrowescape.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.data.PlayerProgress
import com.laxmikantsah.arrowescape.game.DifficultyTier
import com.laxmikantsah.arrowescape.ui.components.AdBannerSlot
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme
import kotlin.math.roundToInt

/**
 * Home dashboard displaying the Compose-drawn arrow logo, current tier header,
 * Continue primary CTA, full progress & achievements card, badges row,
 * mode shortcuts, and reserved AdBannerSlot.
 */
@Composable
fun HomeScreen(
    progress: PlayerProgress,
    dailyPlayedToday: Boolean,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onPlayContinue: () -> Unit,
    onLevelSelect: () -> Unit,
    onDailyChallenge: () -> Unit,
    onEndlessZen: () -> Unit,
    onChallengingPhase: () -> Unit,
    onSettings: () -> Unit,
    onHowToPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val currentTier = DifficultyTier.forLevel(progress.maxUnlockedLevel)
    val totalCampaignStars = DifficultyTier.entries.sumOf { it.maxStars }
    val isExpandedWidth = widthSizeClass == WindowWidthSizeClass.Expanded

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
            if (isExpandedWidth) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 1040.dp)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        HomeHeaderSection(
                            currentTierTitle = currentTier.title,
                            maxUnlockedLevel = progress.maxUnlockedLevel,
                            progress = progress,
                            dailyPlayedToday = dailyPlayedToday,
                            onPlayContinue = onPlayContinue,
                            onLevelSelect = onLevelSelect,
                            onDailyChallenge = onDailyChallenge,
                            onEndlessZen = onEndlessZen,
                            onChallengingPhase = onChallengingPhase,
                            onSettings = onSettings,
                            onHowToPlay = onHowToPlay
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        HomeAchievementsCard(
                            progress = progress,
                            totalCampaignStars = totalCampaignStars
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    HomeHeaderSection(
                        currentTierTitle = currentTier.title,
                        maxUnlockedLevel = progress.maxUnlockedLevel,
                        progress = progress,
                        dailyPlayedToday = dailyPlayedToday,
                        onPlayContinue = onPlayContinue,
                        onLevelSelect = onLevelSelect,
                        onDailyChallenge = onDailyChallenge,
                        onEndlessZen = onEndlessZen,
                        onChallengingPhase = onChallengingPhase,
                        onSettings = onSettings,
                        onHowToPlay = onHowToPlay
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    HomeAchievementsCard(
                        progress = progress,
                        totalCampaignStars = totalCampaignStars
                    )
                }
            }

            AdBannerSlot()
        }
    }
}

@Composable
private fun HomeHeaderSection(
    currentTierTitle: String,
    maxUnlockedLevel: Int,
    progress: PlayerProgress,
    dailyPlayedToday: Boolean,
    onPlayContinue: () -> Unit,
    onLevelSelect: () -> Unit,
    onDailyChallenge: () -> Unit,
    onEndlessZen: () -> Unit,
    onChallengingPhase: () -> Unit,
    onSettings: () -> Unit,
    onHowToPlay: () -> Unit
) {
    val colors = ArrowEscapeTheme.colors
    // Header: logo + app name + current tier
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArrowEscapeLogo(modifier = Modifier.size(56.dp))
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = stringResource(R.string.home_current_tier, currentTierTitle),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.accent
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Continue primary button
    Button(
        onClick = onPlayContinue,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = colors.accent,
            contentColor = colors.accentOn
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .testTag("home_play_button")
    ) {
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.action_continue_level, maxUnlockedLevel),
            style = MaterialTheme.typography.titleMedium
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    // Secondary buttons
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeSecondaryButton(
            label = stringResource(R.string.action_level_select),
            icon = Icons.Filled.GridView,
            onClick = onLevelSelect,
            modifier = Modifier
                .weight(1f)
                .testTag("home_level_select_button")
        )
        val dailyLabel = when {
            dailyPlayedToday && progress.dailyLastWon -> stringResource(R.string.action_daily_done)
            dailyPlayedToday -> stringResource(R.string.action_daily_attempted)
            else -> stringResource(R.string.action_daily_challenge)
        }
        HomeSecondaryButton(
            label = dailyLabel,
            icon = Icons.Filled.CalendarToday,
            enabled = !dailyPlayedToday,
            onClick = onDailyChallenge,
            modifier = Modifier
                .weight(1f)
                .testTag("home_daily_button")
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeSecondaryButton(
            label = stringResource(R.string.action_how_to_play),
            icon = Icons.AutoMirrored.Filled.HelpOutline,
            onClick = onHowToPlay,
            modifier = Modifier
                .weight(1f)
                .testTag("home_how_to_play_button")
        )
        HomeSecondaryButton(
            label = stringResource(R.string.action_settings),
            icon = Icons.Filled.Settings,
            onClick = onSettings,
            modifier = Modifier
                .weight(1f)
                .testTag("home_settings_button")
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeSecondaryButton(
            label = stringResource(R.string.action_endless_zen),
            icon = Icons.Filled.AllInclusive,
            onClick = onEndlessZen,
            modifier = Modifier
                .weight(1f)
                .testTag("home_endless_button")
        )
        HomeSecondaryButton(
            label = stringResource(R.string.action_challenging_phase),
            icon = Icons.Filled.Whatshot,
            onClick = onChallengingPhase,
            modifier = Modifier
                .weight(1f)
                .testTag("home_challenging_button")
        )
    }
}

@Composable
private fun HomeAchievementsCard(
    progress: PlayerProgress,
    totalCampaignStars: Int
) {
    val colors = ArrowEscapeTheme.colors
    // Achievements & Progress Card
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_achievements_card"),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.tileBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                        Text(
                            text = stringResource(R.string.home_achievements_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )

                        // Key aggregate metrics grid (2 rows x 3 columns)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DashboardMetric(
                                label = stringResource(R.string.stat_cleared),
                                value = stringResource(
                                    R.string.home_levels_progress,
                                    progress.levelsClearedCount,
                                    DifficultyTier.TOTAL_CAMPAIGN_LEVELS
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            DashboardMetric(
                                label = stringResource(R.string.stat_stars),
                                value = stringResource(
                                    R.string.home_stars_progress,
                                    progress.totalStars,
                                    totalCampaignStars
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            DashboardMetric(
                                label = stringResource(R.string.stat_best_tier),
                                value = progress.bestTierTitle,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DashboardMetric(
                                label = stringResource(R.string.stat_daily_streak),
                                value = stringResource(
                                    R.string.stat_daily_streak_value,
                                    progress.dailyStreak
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            DashboardMetric(
                                label = stringResource(R.string.stat_play_time),
                                value = formatPlayTime(progress.totalPlayTimeMs),
                                modifier = Modifier.weight(1f)
                            )
                            DashboardMetric(
                                label = stringResource(R.string.stat_arrows_cleared),
                                value = progress.totalCleared.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val bestSecText = progress.bestAnyLevelTimeMs?.let {
                                stringResource(R.string.timer_seconds, (it / 1000L).toInt())
                            } ?: stringResource(R.string.stat_none)
                            DashboardMetric(
                                label = stringResource(R.string.stat_any_best_time),
                                value = bestSecText,
                                modifier = Modifier.weight(1f)
                            )
                            DashboardMetric(
                                label = stringResource(R.string.stat_challenging_cleared),
                                value = progress.challengingCleared.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        HorizontalDivider(color = colors.tileBorder)

                        // Per-tier progress bars for all 6 tiers
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (tier in DifficultyTier.entries) {
                                val starsInTier = progress.starsForTier(tier)
                                val clearedInTier = progress.clearedCountForTier(tier)
                                val pct = ((clearedInTier.toFloat() / tier.levelCount.toFloat()) * 100f)
                                    .roundToInt()
                                    .coerceIn(0, 100)
                                val fraction = (clearedInTier.toFloat() / tier.levelCount.toFloat())
                                    .coerceIn(0f, 1f)

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${tier.number}. ${tier.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.home_tier_progress_line,
                                                starsInTier,
                                                tier.maxStars,
                                                pct
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        color = colors.accent,
                                        trackColor = colors.tileBorder,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = colors.tileBorder)

                        // Badges Row
                        Text(
                            text = stringResource(R.string.home_badges_title),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BadgePill(
                                label = stringResource(R.string.badge_first_clear),
                                unlocked = progress.levelsClearedCount >= 1
                            )
                            BadgePill(
                                label = stringResource(R.string.badge_100_arrows),
                                unlocked = progress.totalCleared >= 100
                            )
                            BadgePill(
                                label = stringResource(R.string.badge_3_stars_10),
                                unlocked = progress.threeStarCount >= 10
                            )
                            BadgePill(
                                label = stringResource(R.string.badge_7_day_streak),
                                unlocked = progress.dailyStreak >= 7
                            )
                BadgePill(
                    label = stringResource(R.string.badge_master_tier),
                    unlocked = progress.maxUnlockedLevel >= DifficultyTier.MASTER.startLevelNumber
                )
            }
        }
    }
}

@Composable
private fun DashboardMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    Column(
        modifier = modifier.padding(end = 6.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BadgePill(
    label: String,
    unlocked: Boolean
) {
    val colors = ArrowEscapeTheme.colors
    val lockedCd = stringResource(R.string.cd_badge_locked)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (unlocked) colors.success.copy(alpha = 0.14f) else colors.tile.copy(alpha = 0.6f),
        border = BorderStroke(
            width = 1.dp,
            color = if (unlocked) colors.success else colors.tileBorder
        ),
        modifier = Modifier.heightIn(min = 36.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (unlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                contentDescription = if (unlocked) null else lockedCd,
                tint = if (unlocked) colors.success else colors.textSecondary.copy(alpha = 0.65f),
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = if (unlocked) colors.textPrimary else colors.textSecondary.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HomeSecondaryButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = ArrowEscapeTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.tileBorder),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
            disabledContainerColor = colors.surface.copy(alpha = 0.6f),
            disabledContentColor = colors.textSecondary
        ),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatPlayTime(totalMs: Long): String {
    val totalSec = (totalMs / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return when {
        hours > 0L -> "${hours}h ${mins}m"
        mins > 0L -> "${mins}m ${secs}s"
        else -> "${secs}s"
    }
}

/**
 * Vector logo drawn purely with Compose Path (rounded tile + escaping diagonal arrow).
 */
@Composable
private fun ArrowEscapeLogo(modifier: Modifier = Modifier) {
    val colors = ArrowEscapeTheme.colors
    val logoCd = stringResource(R.string.cd_app_logo)
    val arrowPath = remember { Path() }

    Canvas(
        modifier = modifier.semantics { contentDescription = logoCd }
    ) {
        val w = size.width
        val h = size.height
        val corner = w * 0.22f

        drawRoundRect(
            color = colors.surface,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(corner, corner)
        )
        drawRoundRect(
            color = colors.tileOutline,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = 2.dp.toPx())
        )

        val strokePx = 3.2.dp.toPx()
        drawLine(
            color = colors.accent,
            start = Offset(w * 0.24f, h * 0.76f),
            end = Offset(w * 0.70f, h * 0.30f),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )

        arrowPath.reset()
        arrowPath.moveTo(w * 0.76f, h * 0.24f)
        arrowPath.lineTo(w * 0.44f, h * 0.27f)
        arrowPath.lineTo(w * 0.73f, h * 0.56f)
        arrowPath.close()

        drawPath(path = arrowPath, color = colors.accent)
        drawPath(
            path = arrowPath,
            color = colors.accent,
            style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
        )
    }
}
