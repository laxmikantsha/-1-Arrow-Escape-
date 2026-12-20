package com.laxmikantsah.arrowescape.navigation

import android.provider.Settings
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.laxmikantsah.arrowescape.data.ProgressRepository
import com.laxmikantsah.arrowescape.ui.screens.GameScreen
import com.laxmikantsah.arrowescape.ui.screens.HomeScreen
import com.laxmikantsah.arrowescape.ui.screens.HowToPlayScreen
import com.laxmikantsah.arrowescape.ui.screens.LevelSelectScreen
import com.laxmikantsah.arrowescape.ui.screens.SettingsScreen
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * Top-level navigation router connecting [ArrowEscapeViewModel] state to the 5 stateless screens.
 */
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
fun AppNav(
    viewModel: ArrowEscapeViewModel,
    windowSizeClass: WindowSizeClass = WindowSizeClass.calculateFromSize(DpSize(400.dp, 800.dp))
) {
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val gameUiState by viewModel.gameUiState.collectAsStateWithLifecycle()
    val demoUiState by viewModel.demoUiState.collectAsStateWithLifecycle()
    val pendingUnlockSourceLevel by viewModel.pendingUnlockSourceLevel.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current
    val hapticFeedback = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val systemAnimationsDisabled = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val reduceMotionActive = settings.reduceMotion || systemAnimationsDisabled

    val noHintsMsg = context.getString(R.string.msg_no_hints_left)
    val noUndoMsg = context.getString(R.string.msg_no_undo_left)

    LaunchedEffect(viewModel) {
        viewModel.notices.collect { notice ->
            when (notice) {
                UiNotice.NoHintsLeft -> snackbarHostState.showSnackbar(noHintsMsg)
                UiNotice.NoUndoLeft -> snackbarHostState.showSnackbar(noUndoMsg)
            }
        }
    }

    ArrowEscapeTheme(themeMode = settings.themeMode) {
        when (val screen = currentScreen) {
            AppScreen.Home -> {
                val todayKey = ProgressRepository.todayDateKey()
                HomeScreen(
                    progress = progress,
                    dailyPlayedToday = progress.isDailyPlayedToday(todayKey),
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    onPlayContinue = { viewModel.startContinueCampaign() },
                    onLevelSelect = { viewModel.navigateToLevelSelect() },
                    onDailyChallenge = { viewModel.startDailyChallenge() },
                    onEndlessZen = { viewModel.startEndlessZen() },
                    onChallengingPhase = { viewModel.startChallengingPhase() },
                    onSettings = { viewModel.navigateToSettings(fromGame = false) },
                    onHowToPlay = { viewModel.navigateToHowToPlay() }
                )
            }

            is AppScreen.LevelSelect -> {
                LevelSelectScreen(
                    progress = progress,
                    selectedTier = screen.selectedTier,
                    pendingUnlockSourceLevel = pendingUnlockSourceLevel,
                    widthSizeClass = windowSizeClass.widthSizeClass,
                    onSelectTier = { tier -> viewModel.navigateToLevelSelect(tier) },
                    onSelectLevel = { level -> viewModel.startCampaignLevel(level) },
                    onRequestUnlockNext = { level -> viewModel.onRequestUnlockNextLevel(level) },
                    onConfirmUnlockNext = { level -> viewModel.confirmUnlockNextLevel(level) },
                    onDismissUnlockConfirm = { viewModel.dismissUnlockConfirm() },
                    onBackToHome = { viewModel.navigateToHome() }
                )
            }

            AppScreen.Game -> {
                val activeGame = gameUiState
                if (activeGame != null) {
                    GameScreen(
                        uiState = activeGame,
                        reduceMotion = reduceMotionActive,
                        colorblindSafe = settings.colorblindSafe,
                        pendingUnlockSourceLevel = pendingUnlockSourceLevel,
                        snackbarHostState = snackbarHostState,
                        widthSizeClass = windowSizeClass.widthSizeClass,
                        onCellTap = { r, c ->
                            viewModel.onBoardCellTap(
                                row = r,
                                col = c,
                                view = view,
                                hapticFeedback = hapticFeedback,
                                reduceMotionActive = reduceMotionActive
                            )
                        },
                        onFlyingFinished = { id -> viewModel.onFlyingFinished(id) },
                        onUndo = { viewModel.onUndo(view, hapticFeedback) },
                        onHint = { viewModel.onHint() },
                        onRestart = { viewModel.onRestartLevel() },
                        onSkip = { viewModel.onSkipLevel() },
                        onNextLevel = { viewModel.onNextCampaignLevel() },
                        onNextEndless = { viewModel.startNextEndlessRound() },
                        onNextChallenging = { viewModel.startNextChallengingRound() },
                        onRequestUnlockNext = { lvl -> viewModel.onRequestUnlockNextLevel(lvl) },
                        onConfirmUnlockNext = { lvl -> viewModel.confirmUnlockNextLevel(lvl) },
                        onDismissUnlockConfirm = { viewModel.dismissUnlockConfirm() },
                        onLevelSelect = { viewModel.navigateToLevelSelect() },
                        onSettings = { viewModel.navigateToSettings(fromGame = true) },
                        onBack = { viewModel.onGameBackRequested() },
                        onDismissExitConfirm = { viewModel.dismissExitConfirm() },
                        onConfirmExit = { viewModel.confirmLeaveGame() },
                        onDismissRewardedHintOffer = { viewModel.dismissRewardedHintOffer() },
                        onGrantRewardedHint = { viewModel.grantRewardedHint() },
                        onHome = { viewModel.navigateToHome() }
                    )
                } else {
                    viewModel.navigateToHome()
                }
            }

            is AppScreen.Settings -> {
                SettingsScreen(
                    settings = settings,
                    onThemeChange = { viewModel.setThemeMode(it) },
                    onSoundChange = { viewModel.setSoundEnabled(it) },
                    onHapticsChange = { viewModel.setHapticsEnabled(it) },
                    onReduceMotionChange = { viewModel.setReduceMotion(it) },
                    onColorblindSafeChange = { viewModel.setColorblindSafe(it) },
                    onStrictDefaultChange = { viewModel.setStrictModeDefault(it) },
                    onTimedDefaultChange = { viewModel.setTimedModeDefault(it) },
                    onAllowUndoInMasterChange = { viewModel.setAllowUndoInMaster(it) },
                    onResetProgress = { viewModel.resetProgress() },
                    onBack = { viewModel.navigateBackFromSettings() }
                )
            }

            AppScreen.HowToPlay -> {
                HowToPlayScreen(
                    demoState = demoUiState,
                    reduceMotion = reduceMotionActive,
                    colorblindSafe = settings.colorblindSafe,
                    onDemoTap = { r, c ->
                        viewModel.onDemoTap(
                            row = r,
                            col = c,
                            view = view,
                            hapticFeedback = hapticFeedback,
                            reduceMotionActive = reduceMotionActive
                        )
                    },
                    onDemoFlyingFinished = { id -> viewModel.onDemoFlyingFinished(id) },
                    onResetDemo = { viewModel.resetDemoBoard() },
                    onBack = { viewModel.navigateToHome() }
                )
            }
        }
    }
}
