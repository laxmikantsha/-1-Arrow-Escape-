package com.laxmikantsah.arrowescape.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.util.AdMobManager
import com.laxmikantsah.arrowescape.util.findActivity
import com.laxmikantsah.arrowescape.game.DifficultyTier
import com.laxmikantsah.arrowescape.game.GameMode
import com.laxmikantsah.arrowescape.game.GamePhase
import com.laxmikantsah.arrowescape.navigation.GameUiState
import com.laxmikantsah.arrowescape.ui.components.BoardView
import com.laxmikantsah.arrowescape.ui.components.GameTopBar
import com.laxmikantsah.arrowescape.ui.components.HeartRow
import com.laxmikantsah.arrowescape.ui.components.LoseDialog
import com.laxmikantsah.arrowescape.ui.components.UnlockNextConfirmDialog
import com.laxmikantsah.arrowescape.ui.components.WinDialog
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * Primary puzzle gameplay screen supporting portrait and landscape (60% board / 40% controls)
 * with zero scrolling and full-screen win/lose/deadlock overlays.
 */
@Composable
fun GameScreen(
    uiState: GameUiState,
    reduceMotion: Boolean,
    colorblindSafe: Boolean,
    pendingUnlockSourceLevel: Int?,
    snackbarHostState: SnackbarHostState,
    widthSizeClass: WindowWidthSizeClass = WindowWidthSizeClass.Compact,
    onCellTap: (row: Int, col: Int) -> Unit,
    onFlyingFinished: (id: Long) -> Unit,
    onUndo: () -> Unit,
    onHint: () -> Unit,
    onRestart: () -> Unit,
    onSkip: () -> Unit,
    onNextLevel: () -> Unit,
    onNextEndless: () -> Unit,
    onNextChallenging: () -> Unit,
    onRequestUnlockNext: (Int) -> Unit,
    onConfirmUnlockNext: (Int) -> Unit,
    onDismissUnlockConfirm: () -> Unit,
    onLevelSelect: () -> Unit,
    onSettings: () -> Unit,
    onBack: () -> Unit,
    onDismissExitConfirm: () -> Unit,
    onConfirmExit: () -> Unit,
    onDismissRewardedHintOffer: () -> Unit,
    onGrantRewardedHint: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val gameState = uiState.gameState
    val screenContext = LocalContext.current
    var isLoadingRewardedHint by remember { mutableStateOf(false) }
    val campaignMode = gameState.config.mode as? GameMode.Campaign
    val canUnlockNext = campaignMode != null && campaignMode.levelNumber < DifficultyTier.TOTAL_CAMPAIGN_LEVELS

    BackHandler { onBack() }

    val title = when (val mode = gameState.config.mode) {
        is GameMode.Campaign -> stringResource(
            R.string.game_level_title,
            mode.levelNumber,
            gameState.config.tierLabel
        )
        is GameMode.Daily -> stringResource(R.string.game_daily_title, mode.dateKey)
        is GameMode.Endless -> stringResource(
            R.string.game_endless_title,
            mode.index + 1,
            gameState.config.rows,
            gameState.config.cols
        )
        is GameMode.Challenging -> stringResource(
            R.string.game_challenging_title,
            mode.index + 1,
            gameState.config.rows,
            gameState.config.cols
        )
        is GameMode.MiniDemo -> stringResource(R.string.how_demo_title)
    }

    val progressFraction = if (gameState.optimalTaps > 0) {
        (gameState.clearedCount.toFloat() / gameState.optimalTaps.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(modifier = modifier.fillMaxSize()) {
        val gameInsets = WindowInsets.safeDrawing.union(
            WindowInsets.systemGestures.only(WindowInsetsSides.Horizontal)
        )
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            contentWindowInsets = gameInsets,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                val isLandscape = (maxWidth > maxHeight && maxWidth >= 520.dp) ||
                    (widthSizeClass == WindowWidthSizeClass.Expanded && maxWidth > maxHeight)

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BoardView(
                            board = gameState.board,
                            hintedPosition = gameState.hintedPosition,
                            shakeCell = uiState.shakeCell,
                            flyingArrows = uiState.flyingArrows,
                            reduceMotion = reduceMotion,
                            colorblindSafe = colorblindSafe,
                            onCellTap = onCellTap,
                            onFlyingFinished = onFlyingFinished,
                            modifier = Modifier
                                .weight(0.60f)
                                .fillMaxHeight()
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier
                                .weight(0.40f)
                                .fillMaxHeight()
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            GameTopBar(
                                title = title,
                                strictMode = false,
                                heartsRemaining = gameState.heartsRemaining,
                                maxHearts = gameState.maxHearts,
                                timedMode = false,
                                remainingSeconds = gameState.remainingSeconds,
                                canUndo = gameState.canUndo,
                                undosRemaining = gameState.undosRemaining,
                                hintsRemaining = gameState.hintsRemaining,
                                onBack = onBack,
                                onUndo = onUndo,
                                onHint = onHint,
                                onSettings = onSettings
                            )

                            LandscapeStatsCard(
                                clearedCount = gameState.clearedCount,
                                optimalTaps = gameState.optimalTaps,
                                progressFraction = progressFraction,
                                strictMode = gameState.strictMode,
                                heartsRemaining = gameState.heartsRemaining,
                                maxHearts = gameState.maxHearts,
                                timedMode = gameState.timedMode,
                                remainingSeconds = gameState.remainingSeconds,
                                elapsedSeconds = gameState.elapsedSeconds
                            )

                            BottomActionRow(
                                hintsRemaining = gameState.hintsRemaining,
                                canSkip = gameState.canSkip,
                                showRestart = gameState.phase is GamePhase.Lost &&
                                    gameState.config.mode !is GameMode.Daily,
                                onHint = onHint,
                                onSkip = onSkip,
                                onRestart = onRestart
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        GameTopBar(
                            title = title,
                            strictMode = gameState.strictMode,
                            heartsRemaining = gameState.heartsRemaining,
                            maxHearts = gameState.maxHearts,
                            timedMode = gameState.timedMode,
                            remainingSeconds = gameState.remainingSeconds,
                            canUndo = gameState.canUndo,
                            undosRemaining = gameState.undosRemaining,
                            hintsRemaining = gameState.hintsRemaining,
                            onBack = onBack,
                            onUndo = onUndo,
                            onHint = onHint,
                            onSettings = onSettings
                        )

                        BoardView(
                            board = gameState.board,
                            hintedPosition = gameState.hintedPosition,
                            shakeCell = uiState.shakeCell,
                            flyingArrows = uiState.flyingArrows,
                            reduceMotion = reduceMotion,
                            colorblindSafe = colorblindSafe,
                            onCellTap = onCellTap,
                            onFlyingFinished = onFlyingFinished,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = colors.accent,
                                trackColor = colors.tileBorder,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(
                                    R.string.progress_arrows,
                                    gameState.clearedCount,
                                    gameState.optimalTaps
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }

                        BottomActionRow(
                            hintsRemaining = gameState.hintsRemaining,
                            canSkip = gameState.canSkip,
                            showRestart = gameState.phase is GamePhase.Lost &&
                                gameState.config.mode !is GameMode.Daily,
                            onHint = onHint,
                            onSkip = onSkip,
                            onRestart = onRestart,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Win Overlay
        val phase = gameState.phase
        if (phase is GamePhase.Won) {
            val context = LocalContext.current
            LaunchedEffect(phase) {
                AdMobManager.preloadInterstitial(context)
            }
            val winTitle = when (gameState.config.mode) {
                is GameMode.Daily -> stringResource(R.string.win_daily_title)
                is GameMode.Endless -> stringResource(R.string.win_endless_title)
                is GameMode.Challenging -> stringResource(R.string.win_challenging_title)
                else -> stringResource(R.string.win_title)
            }
            val primaryLabel = when (gameState.config.mode) {
                is GameMode.Endless -> stringResource(R.string.action_next_zen)
                is GameMode.Challenging -> stringResource(R.string.action_next_challenge)
                is GameMode.Daily -> stringResource(R.string.action_home)
                else -> stringResource(R.string.action_next_level)
            }
            val onPrimary = when (gameState.config.mode) {
                is GameMode.Endless -> {
                    { AdMobManager.maybeShowInterstitialAfterWin(context.findActivity(), onNextEndless) }
                }
                is GameMode.Challenging -> {
                    { AdMobManager.maybeShowInterstitialAfterWin(context.findActivity(), onNextChallenging) }
                }
                is GameMode.Daily -> onHome
                else -> {
                    { AdMobManager.maybeShowInterstitialAfterWin(context.findActivity(), onNextLevel) }
                }
            }
            val onReplayAction: (() -> Unit)? = if (gameState.config.mode is GameMode.Daily) {
                null
            } else {
                { AdMobManager.maybeShowInterstitialAfterWin(context.findActivity(), onRestart) }
            }
            WinDialog(
                title = winTitle,
                stars = phase.stars,
                showStars = gameState.config.mode is GameMode.Campaign,
                moves = phase.moves,
                elapsedSeconds = phase.elapsedSeconds,
                bestTimeSeconds = uiState.bestTimeSeconds ?: phase.elapsedSeconds,
                isNewBestTime = phase.isNewBestTime && gameState.config.mode is GameMode.Campaign,
                primaryActionLabel = primaryLabel,
                showUnlockNext = canUnlockNext,
                reduceMotion = reduceMotion,
                onPrimaryAction = onPrimary,
                onUnlockNext = {
                    if (campaignMode != null) {
                        onRequestUnlockNext(campaignMode.levelNumber)
                    }
                },
                onReplay = onReplayAction,
                onLevelSelect = onLevelSelect
            )
        }

        // Lose Overlay
        if (phase is GamePhase.Lost) {
            LoseDialog(
                reason = phase.reason,
                canUndo = gameState.canUndo,
                canRetry = gameState.config.mode !is GameMode.Daily,
                showUnlockNext = canUnlockNext,
                autoRestartSeconds = uiState.autoRestartSeconds,
                onRetry = onRestart,
                onUndo = onUndo,
                onUnlockNext = {
                    if (campaignMode != null) {
                        onRequestUnlockNext(campaignMode.levelNumber)
                    }
                },
                onHome = onHome
            )
        }

        // Deadlock safety dialog
        if (gameState.isDeadlocked && phase is GamePhase.Playing) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = colors.surface,
                title = {
                    Text(
                        text = stringResource(R.string.deadlock_title),
                        color = colors.textPrimary
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.deadlock_message),
                        color = colors.textSecondary
                    )
                },
                confirmButton = {
                    if (gameState.config.mode !is GameMode.Daily) {
                        Button(
                            onClick = onRestart,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = colors.accentOn
                            )
                        ) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }
                },
                dismissButton = {
                    if (gameState.canUndo) {
                        TextButton(onClick = onUndo) {
                            Text(stringResource(R.string.action_undo), color = colors.textPrimary)
                        }
                    } else {
                        TextButton(onClick = onHome) {
                            Text(stringResource(R.string.action_home), color = colors.textSecondary)
                        }
                    }
                }
            )
        }

        // Mid-game exit confirmation
        if (uiState.showExitConfirm) {
            AlertDialog(
                onDismissRequest = onDismissExitConfirm,
                containerColor = colors.surface,
                title = {
                    Text(
                        text = stringResource(R.string.exit_confirm_title),
                        color = colors.textPrimary
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.exit_confirm_message),
                        color = colors.textSecondary
                    )
                },
                confirmButton = {
                    TextButton(onClick = onConfirmExit) {
                        Text(stringResource(R.string.action_leave), color = colors.danger)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissExitConfirm) {
                        Text(stringResource(R.string.action_stay), color = colors.textPrimary)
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

        if (uiState.showRewardedHintOffer) {
            AlertDialog(
                onDismissRequest = {
                    if (!isLoadingRewardedHint) {
                        onDismissRewardedHintOffer()
                    }
                },
                containerColor = colors.surface,
                title = {
                    Text(
                        text = stringResource(R.string.rewarded_hint_offer_title),
                        color = colors.textPrimary
                    )
                },
                text = {
                    if (isLoadingRewardedHint) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.accent,
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(20.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = stringResource(R.string.rewarded_hint_loading),
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.rewarded_hint_offer_message),
                            color = colors.textSecondary
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (!isLoadingRewardedHint) {
                                isLoadingRewardedHint = true
                                AdMobManager.loadAndShowRewardedHint(
                                    activity = screenContext.findActivity(),
                                    onRewardEarned = onGrantRewardedHint,
                                    onFinished = {
                                        isLoadingRewardedHint = false
                                        onDismissRewardedHintOffer()
                                    }
                                )
                            }
                        },
                        enabled = !isLoadingRewardedHint,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = colors.accentOn
                        ),
                        modifier = Modifier.testTag("rewarded_hint_watch_button")
                    ) {
                        Text(stringResource(R.string.action_watch_ad_hint))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            if (!isLoadingRewardedHint) {
                                onDismissRewardedHintOffer()
                            }
                        },
                        enabled = !isLoadingRewardedHint,
                        modifier = Modifier.testTag("rewarded_hint_cancel_button")
                    ) {
                        Text(stringResource(R.string.action_cancel), color = colors.textSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun LandscapeStatsCard(
    clearedCount: Int,
    optimalTaps: Int,
    progressFraction: Float,
    strictMode: Boolean,
    heartsRemaining: Int,
    maxHearts: Int,
    timedMode: Boolean,
    remainingSeconds: Int,
    elapsedSeconds: Int
) {
    val colors = ArrowEscapeTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.tileBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.progress_arrows, clearedCount, optimalTaps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
                Text(
                    text = stringResource(
                        R.string.timer_seconds,
                        if (timedMode) remainingSeconds else elapsedSeconds
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (timedMode && remainingSeconds <= 10) colors.danger else colors.textSecondary
                )
            }
            LinearProgressIndicator(
                progress = { progressFraction },
                color = colors.accent,
                trackColor = colors.tileBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            if (strictMode && maxHearts > 0) {
                HeartRow(heartsRemaining = heartsRemaining, maxHearts = maxHearts)
            }
        }
    }
}

@Composable
private fun BottomActionRow(
    hintsRemaining: Int,
    canSkip: Boolean,
    showRestart: Boolean,
    onHint: () -> Unit,
    onSkip: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(
            onClick = onHint,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("game_bottom_hint_button")
        ) {
            Text(
                text = stringResource(R.string.action_hint_count, hintsRemaining),
                style = MaterialTheme.typography.bodyMedium,
                color = if (hintsRemaining > 0) colors.accent else colors.textSecondary
            )
        }

        if (canSkip) {
            OutlinedButton(
                onClick = onSkip,
                border = BorderStroke(1.dp, colors.tileBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("game_skip_button")
            ) {
                Text(
                    text = stringResource(R.string.action_skip),
                    color = colors.textPrimary
                )
            }
        }

        if (showRestart) {
            Button(
                onClick = onRestart,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.accent,
                    contentColor = colors.accentOn
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("game_restart_button")
            ) {
                Text(stringResource(R.string.action_restart))
            }
        }
    }
}
