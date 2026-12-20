package com.laxmikantsah.arrowescape.navigation

import android.app.Application
import android.view.View
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.laxmikantsah.arrowescape.data.AppSettings
import com.laxmikantsah.arrowescape.data.PlayerProgress
import com.laxmikantsah.arrowescape.data.ProgressRepository
import com.laxmikantsah.arrowescape.data.SettingsRepository
import com.laxmikantsah.arrowescape.data.ThemeMode
import com.laxmikantsah.arrowescape.game.Board
import com.laxmikantsah.arrowescape.game.DifficultyTier
import com.laxmikantsah.arrowescape.game.EngineEvent
import com.laxmikantsah.arrowescape.game.GameEngine
import com.laxmikantsah.arrowescape.game.GameMode
import com.laxmikantsah.arrowescape.game.GamePhase
import com.laxmikantsah.arrowescape.game.GameRules
import com.laxmikantsah.arrowescape.game.GameState
import com.laxmikantsah.arrowescape.game.LevelConfigFactory
import com.laxmikantsah.arrowescape.game.LevelGenerator
import com.laxmikantsah.arrowescape.game.Position
import com.laxmikantsah.arrowescape.game.TapOutcome
import com.laxmikantsah.arrowescape.ui.components.FlyingArrow
import com.laxmikantsah.arrowescape.util.AdMobManager
import com.laxmikantsah.arrowescape.util.Haptics
import com.laxmikantsah.arrowescape.util.SoundPlayer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Navigation destinations in Arrow Escape.
 */
sealed interface AppScreen {
    data object Home : AppScreen
    data class LevelSelect(val selectedTier: DifficultyTier? = null) : AppScreen
    data object Game : AppScreen
    data class Settings(val returnToGame: Boolean = false) : AppScreen
    data object HowToPlay : AppScreen
}

/**
 * One-shot UI messages for snackbars/toasts.
 */
sealed interface UiNotice {
    data object NoHintsLeft : UiNotice
    data object NoUndoLeft : UiNotice
}

/**
 * Immutable UI state for the active Game screen.
 */
data class GameUiState(
    val gameState: GameState,
    val flyingArrows: List<FlyingArrow> = emptyList(),
    val shakeCell: Pair<Position, Int>? = null,
    val bestTimeSeconds: Int? = null,
    val showExitConfirm: Boolean = false,
    val showRewardedHintOffer: Boolean = false,
    val autoRestartSeconds: Int? = null
)

/**
 * Immutable UI state for the How to Play interactive 3x3 demo board.
 */
data class DemoUiState(
    val board: Board = LevelGenerator.miniDemoBoard(),
    val flyingArrows: List<FlyingArrow> = emptyList(),
    val shakeCell: Pair<Position, Int>? = null
) {
    val isSolved: Boolean get() = board.isCleared
}

/**
 * Single ViewModel orchestrating navigation, game engine state, persistence, sound, and haptics.
 */
class ArrowEscapeViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val progressRepo = ProgressRepository(application)
    private val settingsRepo = SettingsRepository(application)
    private val soundPlayer = SoundPlayer()

    val progress: StateFlow<PlayerProgress> = progressRepo.progress
    val settings: StateFlow<AppSettings> = settingsRepo.settings
    val isReady: StateFlow<Boolean> = combine(
        progressRepo.isLoaded,
        settingsRepo.isLoaded
    ) { progressLoaded, settingsLoaded ->
        progressLoaded && settingsLoaded
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _gameUiState = MutableStateFlow<GameUiState?>(null)
    val gameUiState: StateFlow<GameUiState?> = _gameUiState.asStateFlow()

    private val _demoUiState = MutableStateFlow(DemoUiState())
    val demoUiState: StateFlow<DemoUiState> = _demoUiState.asStateFlow()

    private val _pendingUnlockSourceLevel = MutableStateFlow<Int?>(null)
    val pendingUnlockSourceLevel: StateFlow<Int?> = _pendingUnlockSourceLevel.asStateFlow()

    private val _notices = MutableSharedFlow<UiNotice>(extraBufferCapacity = 4)
    val notices: SharedFlow<UiNotice> = _notices.asSharedFlow()

    private var engine: GameEngine? = null
    private var timerJob: Job? = null
    private var hintClearJob: Job? = null
    private var autoRestartJob: Job? = null
    private var flyingIdCounter = 0L
    private var shakeNonceCounter = 0
    private var endlessEpochSeed: Long = System.currentTimeMillis()
    private var endlessRoundIndex: Int = 0
    private var challengingEpochSeed: Long = System.currentTimeMillis()
    private var challengingRoundIndex: Int = 0
    private var dailyAttemptRecorded: Boolean = false

    init {
        restoreSavedDestination()
    }

    private fun restoreSavedDestination() {
        val route = savedStateHandle.get<String>(KEY_SAVED_ROUTE) ?: return
        when (route) {
            ROUTE_LEVEL_SELECT -> {
                val tierNum = savedStateHandle.get<Int>(KEY_SAVED_TIER)
                val tier = DifficultyTier.entries.firstOrNull { it.number == tierNum }
                _currentScreen.value = AppScreen.LevelSelect(tier)
            }
            ROUTE_SETTINGS -> _currentScreen.value = AppScreen.Settings(false)
            ROUTE_HOW_TO_PLAY -> _currentScreen.value = AppScreen.HowToPlay
            ROUTE_GAME -> {
                val modeType = savedStateHandle.get<String>(KEY_SAVED_MODE)
                when (modeType) {
                    MODE_CAMPAIGN -> {
                        val lvl = savedStateHandle.get<Int>(KEY_SAVED_LEVEL) ?: progress.value.maxUnlockedLevel
                        startCampaignLevel(lvl)
                    }
                    MODE_ENDLESS -> {
                        endlessEpochSeed = savedStateHandle.get<Long>(KEY_SAVED_SEED) ?: System.currentTimeMillis()
                        endlessRoundIndex = savedStateHandle.get<Int>(KEY_SAVED_ENDLESS_IDX) ?: 0
                        startEndlessRound(endlessRoundIndex)
                    }
                    MODE_CHALLENGING -> {
                        challengingEpochSeed = savedStateHandle.get<Long>(KEY_SAVED_SEED) ?: System.currentTimeMillis()
                        challengingRoundIndex = savedStateHandle.get<Int>(KEY_SAVED_ENDLESS_IDX) ?: 0
                        startChallengingRound(challengingRoundIndex)
                    }
                    MODE_DAILY -> {
                        val dateKey = savedStateHandle.get<String>(KEY_SAVED_DAILY_KEY)
                            ?: ProgressRepository.todayDateKey()
                        if (!progress.value.isDailyPlayedToday(dateKey)) {
                            startDailyChallenge()
                        }
                    }
                }
            }
        }
    }

    fun navigateToHome() {
        stopTimer()
        hintClearJob?.cancel()
        cancelAutoRestart()
        engine = null
        _gameUiState.value = null
        _pendingUnlockSourceLevel.value = null
        setScreen(AppScreen.Home)
    }

    fun navigateToLevelSelect(tier: DifficultyTier? = null) {
        stopTimer()
        cancelAutoRestart()
        _pendingUnlockSourceLevel.value = null
        setScreen(AppScreen.LevelSelect(tier))
    }

    fun navigateToSettings(fromGame: Boolean = false) {
        if (fromGame) {
            stopTimer()
            cancelAutoRestart()
        }
        setScreen(AppScreen.Settings(returnToGame = fromGame))
    }

    fun navigateBackFromSettings() {
        val current = _currentScreen.value
        if (current is AppScreen.Settings && current.returnToGame && _gameUiState.value != null) {
            setScreen(AppScreen.Game)
            if (engine?.state?.phase is GamePhase.Playing) {
                startTimer()
            }
        } else {
            setScreen(AppScreen.Home)
        }
    }

    fun navigateToHowToPlay() {
        _demoUiState.value = DemoUiState()
        setScreen(AppScreen.HowToPlay)
    }

    fun startContinueCampaign() {
        startCampaignLevel(progress.value.maxUnlockedLevel)
    }

    fun startCampaignLevel(levelNumber: Int) {
        val currentSettings = settings.value
        val config = LevelConfigFactory.campaign(
            levelNumber = levelNumber,
            allowUndoInMaster = currentSettings.allowUndoInMaster
        )
        val generated = LevelGenerator.generate(config)
        val existingBestSec = progress.value.levelRecords[levelNumber]?.bestTimeMs?.let { (it / 1000L).toInt() }
        val strictEnabled = config.strictDefault || currentSettings.strictModeDefault
        val timedEnabled = currentSettings.timedModeDefault && config.timedAllowed

        savedStateHandle[KEY_SAVED_MODE] = MODE_CAMPAIGN
        savedStateHandle[KEY_SAVED_LEVEL] = levelNumber

        launchEngine(
            engine = GameEngine(
                generatedLevel = generated,
                strictEnabled = strictEnabled,
                timedEnabled = timedEnabled,
                previousBestTimeSeconds = existingBestSec
            ),
            bestTimeSeconds = existingBestSec
        )
    }

    fun startEndlessZen() {
        endlessEpochSeed = System.currentTimeMillis()
        endlessRoundIndex = 0
        startEndlessRound(endlessRoundIndex)
    }

    fun startNextEndlessRound() {
        endlessRoundIndex++
        startEndlessRound(endlessRoundIndex)
    }

    private fun startEndlessRound(roundIndex: Int) {
        val config = LevelConfigFactory.endless(roundIndex, endlessEpochSeed)
        val generated = LevelGenerator.generate(config)
        savedStateHandle[KEY_SAVED_MODE] = MODE_ENDLESS
        savedStateHandle[KEY_SAVED_SEED] = endlessEpochSeed
        savedStateHandle[KEY_SAVED_ENDLESS_IDX] = roundIndex

        launchEngine(
            engine = GameEngine(
                generatedLevel = generated,
                strictEnabled = config.strictDefault || settings.value.strictModeDefault,
                timedEnabled = false,
                previousBestTimeSeconds = null
            ),
            bestTimeSeconds = null
        )
    }

    fun startChallengingPhase() {
        challengingEpochSeed = System.currentTimeMillis()
        challengingRoundIndex = 0
        startChallengingRound(challengingRoundIndex)
    }

    fun startNextChallengingRound() {
        challengingRoundIndex++
        startChallengingRound(challengingRoundIndex)
    }

    private fun startChallengingRound(roundIndex: Int) {
        val currentSettings = settings.value
        val config = LevelConfigFactory.challenging(
            roundIndex = roundIndex,
            epochSeed = challengingEpochSeed,
            allowUndoInMaster = currentSettings.allowUndoInMaster
        )
        val generated = LevelGenerator.generate(config)
        savedStateHandle[KEY_SAVED_MODE] = MODE_CHALLENGING
        savedStateHandle[KEY_SAVED_SEED] = challengingEpochSeed
        savedStateHandle[KEY_SAVED_ENDLESS_IDX] = roundIndex

        launchEngine(
            engine = GameEngine(
                generatedLevel = generated,
                strictEnabled = true,
                timedEnabled = currentSettings.timedModeDefault && config.timedAllowed,
                previousBestTimeSeconds = null
            ),
            bestTimeSeconds = null
        )
    }

    fun startDailyChallenge() {
        val dateKey = ProgressRepository.todayDateKey()
        if (progress.value.isDailyPlayedToday(dateKey)) return
        dailyAttemptRecorded = false
        val config = LevelConfigFactory.daily(dateKey)
        val generated = LevelGenerator.generate(config)

        savedStateHandle[KEY_SAVED_MODE] = MODE_DAILY
        savedStateHandle[KEY_SAVED_DAILY_KEY] = dateKey

        launchEngine(
            engine = GameEngine(
                generatedLevel = generated,
                strictEnabled = true,
                timedEnabled = false,
                previousBestTimeSeconds = null
            ),
            bestTimeSeconds = null
        )
    }

    private fun launchEngine(engine: GameEngine, bestTimeSeconds: Int?) {
        this.engine = engine
        hintClearJob?.cancel()
        cancelAutoRestart()
        _pendingUnlockSourceLevel.value = null
        _gameUiState.value = GameUiState(
            gameState = engine.state,
            bestTimeSeconds = bestTimeSeconds
        )
        setScreen(AppScreen.Game)
        startTimer()
    }

    fun onBoardCellTap(
        row: Int,
        col: Int,
        view: View,
        hapticFeedback: HapticFeedback,
        reduceMotionActive: Boolean
    ) {
        val activeEngine = engine ?: return
        val event = activeEngine.tap(row, col, System.currentTimeMillis()) ?: return
        val currentSettings = settings.value

        when (event) {
            is EngineEvent.ArrowEscaped -> {
                if (event.wonGame) {
                    stopTimer()
                    soundPlayer.playClearAll(currentSettings.soundEnabled)
                    soundPlayer.playWin(currentSettings.soundEnabled)
                    Haptics.performWin(currentSettings.hapticsEnabled, view)
                    persistWin(activeEngine.state)
                } else {
                    soundPlayer.playTap(currentSettings.soundEnabled)
                    Haptics.performTap(currentSettings.hapticsEnabled, view, hapticFeedback)
                }

                val currentUi = _gameUiState.value ?: return
                val updatedFlying = if (!reduceMotionActive) {
                    currentUi.flyingArrows + FlyingArrow(
                        id = ++flyingIdCounter,
                        row = event.row,
                        col = event.col,
                        direction = event.direction
                    )
                } else {
                    currentUi.flyingArrows
                }
                _gameUiState.value = currentUi.copy(
                    gameState = activeEngine.state,
                    flyingArrows = updatedFlying
                )
            }

            is EngineEvent.ArrowBlocked -> {
                soundPlayer.playError(currentSettings.soundEnabled)
                Haptics.performError(currentSettings.hapticsEnabled, view, hapticFeedback)
                if (event.lostGame) {
                    stopTimer()
                    persistLossOrDeadlock(activeEngine.state)
                }
                val currentUi = _gameUiState.value ?: return
                _gameUiState.value = currentUi.copy(
                    gameState = activeEngine.state,
                    shakeCell = Position(event.row, event.col) to (++shakeNonceCounter)
                )
                if (event.lostGame && activeEngine.state.config.mode !is GameMode.Daily) {
                    startAutoRestartCountdown()
                }
            }

            is EngineEvent.DeadlockDetected -> {
                stopTimer()
                persistLossOrDeadlock(activeEngine.state)
                val currentUi = _gameUiState.value ?: return
                _gameUiState.value = currentUi.copy(gameState = activeEngine.state)
            }

            else -> Unit
        }
    }

    fun onFlyingFinished(id: Long) {
        val currentUi = _gameUiState.value ?: return
        _gameUiState.value = currentUi.copy(
            flyingArrows = currentUi.flyingArrows.filterNot { it.id == id }
        )
    }

    fun onUndo(view: View, hapticFeedback: HapticFeedback) {
        val activeEngine = engine ?: return
        cancelAutoRestart()
        val result = activeEngine.undo()
        if (result is EngineEvent.NoUndoLeft) {
            _notices.tryEmit(UiNotice.NoUndoLeft)
            return
        }
        soundPlayer.playTap(settings.value.soundEnabled)
        Haptics.performTap(settings.value.hapticsEnabled, view, hapticFeedback)
        val currentUi = _gameUiState.value ?: return
        _gameUiState.value = currentUi.copy(
            gameState = activeEngine.state,
            autoRestartSeconds = null
        )
        if (activeEngine.state.phase is GamePhase.Playing) {
            startTimer()
        }
    }

    fun onHint() {
        val activeEngine = engine ?: return
        when (activeEngine.requestHint()) {
            is EngineEvent.HintShown -> {
                val currentUi = _gameUiState.value ?: return
                _gameUiState.value = currentUi.copy(gameState = activeEngine.state)
                hintClearJob?.cancel()
                hintClearJob = viewModelScope.launch {
                    delay(2000L)
                    activeEngine.clearHintHighlight()
                    _gameUiState.value = _gameUiState.value?.copy(gameState = activeEngine.state)
                }
            }
            is EngineEvent.NoHintsLeft -> {
                if (activeEngine.state.phase is GamePhase.Playing && AdMobManager.canOfferRewardedHint()) {
                    _gameUiState.value = _gameUiState.value?.copy(showRewardedHintOffer = true)
                } else {
                    _notices.tryEmit(UiNotice.NoHintsLeft)
                }
            }
            is EngineEvent.DeadlockDetected -> {
                stopTimer()
                persistLossOrDeadlock(activeEngine.state)
                _gameUiState.value = _gameUiState.value?.copy(gameState = activeEngine.state)
            }
            else -> Unit
        }
    }

    fun dismissRewardedHintOffer() {
        _gameUiState.value = _gameUiState.value?.copy(showRewardedHintOffer = false)
    }

    fun grantRewardedHint() {
        val activeEngine = engine ?: return
        activeEngine.grantExtraHint(1)
        _gameUiState.value = _gameUiState.value?.copy(
            gameState = activeEngine.state,
            showRewardedHintOffer = false
        )
    }

    fun onRestartLevel() {
        val activeEngine = engine ?: return
        if (activeEngine.state.config.mode is GameMode.Daily) return
        cancelAutoRestart()
        val prevState = activeEngine.state
        if (prevState.phase is GamePhase.Playing && prevState.elapsedSeconds > 0) {
            progressRepo.addPlayTime(prevState.elapsedSeconds * 1000L, 0)
        }
        val currentSettings = settings.value
        val strict = prevState.config.strictDefault || currentSettings.strictModeDefault
        val timed = currentSettings.timedModeDefault && prevState.config.timedAllowed
        activeEngine.restart(strictEnabled = strict, timedEnabled = timed)
        hintClearJob?.cancel()
        _gameUiState.value = _gameUiState.value?.copy(
            gameState = activeEngine.state,
            flyingArrows = emptyList(),
            shakeCell = null,
            showExitConfirm = false,
            autoRestartSeconds = null
        )
        startTimer()
    }

    fun onNextCampaignLevel() {
        val currentLevel = (engine?.state?.config?.mode as? GameMode.Campaign)?.levelNumber ?: return
        if (currentLevel < DifficultyTier.TOTAL_CAMPAIGN_LEVELS) {
            startCampaignLevel(currentLevel + 1)
        } else {
            navigateToLevelSelect(DifficultyTier.MASTER)
        }
    }

    /**
     * Handles the "Unlock next level" action from Lose dialog, Win dialog, or Level Select.
     * Unlocks and opens N+1 immediately if 3+ failed attempts are recorded (or N+1 is already unlocked),
     * otherwise prompts the confirmation dialog.
     */
    fun onRequestUnlockNextLevel(sourceLevelNumber: Int) {
        if (sourceLevelNumber >= DifficultyTier.TOTAL_CAMPAIGN_LEVELS) return
        cancelAutoRestart()
        val failed = progress.value.failedAttemptsForLevel(sourceLevelNumber)
        if (failed >= 3 || sourceLevelNumber < progress.value.maxUnlockedLevel) {
            confirmUnlockNextLevel(sourceLevelNumber)
        } else {
            _pendingUnlockSourceLevel.value = sourceLevelNumber
        }
    }

    fun dismissUnlockConfirm() {
        _pendingUnlockSourceLevel.value = null
    }

    fun confirmUnlockNextLevel(sourceLevelNumber: Int) {
        _pendingUnlockSourceLevel.value = null
        if (sourceLevelNumber >= DifficultyTier.TOTAL_CAMPAIGN_LEVELS) return
        val activeState = engine?.state
        val sameLevelActive = (activeState?.config?.mode as? GameMode.Campaign)?.levelNumber == sourceLevelNumber
        val elapsedMs = if (sameLevelActive && activeState?.phase is GamePhase.Playing) {
            (activeState.elapsedSeconds * 1000L)
        } else {
            0L
        }
        progressRepo.unlockNextLevel(
            levelNumber = sourceLevelNumber,
            timeMs = elapsedMs,
            arrowsClearedInRun = 0
        )
        startCampaignLevel(sourceLevelNumber + 1)
    }

    fun onSkipLevel() {
        val activeEngine = engine ?: return
        val state = activeEngine.state
        val mode = state.config.mode as? GameMode.Campaign ?: return
        stopTimer()
        progressRepo.recordCampaignSkip(
            levelNumber = mode.levelNumber,
            arrowsClearedInRun = state.clearedCount,
            timeMs = state.elapsedSeconds * 1000L
        )
        if (mode.levelNumber < DifficultyTier.TOTAL_CAMPAIGN_LEVELS) {
            startCampaignLevel(mode.levelNumber + 1)
        } else {
            navigateToLevelSelect(DifficultyTier.MASTER)
        }
    }

    fun onGameBackRequested() {
        val ui = _gameUiState.value
        if (ui != null &&
            ui.gameState.phase is GamePhase.Playing &&
            ui.gameState.moveHistory.isNotEmpty()
        ) {
            _gameUiState.value = ui.copy(showExitConfirm = true)
        } else {
            leaveGameToPrevious()
        }
    }

    fun dismissExitConfirm() {
        _gameUiState.value = _gameUiState.value?.copy(showExitConfirm = false)
    }

    fun confirmLeaveGame() {
        val state = engine?.state
        if (state != null) {
            if (state.config.mode is GameMode.Daily && state.moveHistory.isNotEmpty()) {
                persistLossOrDeadlock(state)
            } else if (state.phase is GamePhase.Playing && state.elapsedSeconds > 0) {
                progressRepo.addPlayTime(state.elapsedSeconds * 1000L, 0)
            }
        }
        leaveGameToPrevious()
    }

    private fun leaveGameToPrevious() {
        val mode = engine?.state?.config?.mode
        if (mode is GameMode.Campaign) {
            navigateToLevelSelect(DifficultyTier.forLevel(mode.levelNumber))
        } else {
            navigateToHome()
        }
    }

    fun onDemoTap(row: Int, col: Int, view: View, hapticFeedback: HapticFeedback, reduceMotionActive: Boolean) {
        val current = _demoUiState.value
        when (val outcome = GameRules.tapCell(current.board, row, col)) {
            is TapOutcome.Ignored -> Unit
            is TapOutcome.Cleared -> {
                soundPlayer.playTap(settings.value.soundEnabled)
                Haptics.performTap(settings.value.hapticsEnabled, view, hapticFeedback)
                val flying = if (!reduceMotionActive) {
                    current.flyingArrows + FlyingArrow(
                        id = ++flyingIdCounter,
                        row = row,
                        col = col,
                        direction = outcome.direction
                    )
                } else {
                    current.flyingArrows
                }
                _demoUiState.value = current.copy(board = outcome.newBoard, flyingArrows = flying)
            }
            is TapOutcome.Blocked -> {
                soundPlayer.playError(settings.value.soundEnabled)
                Haptics.performError(settings.value.hapticsEnabled, view, hapticFeedback)
                _demoUiState.value = current.copy(
                    shakeCell = Position(row, col) to (++shakeNonceCounter)
                )
            }
        }
    }

    fun onDemoFlyingFinished(id: Long) {
        val current = _demoUiState.value
        _demoUiState.value = current.copy(
            flyingArrows = current.flyingArrows.filterNot { it.id == id }
        )
    }

    fun resetDemoBoard() {
        _demoUiState.value = DemoUiState()
    }

    fun setThemeMode(mode: ThemeMode) = settingsRepo.setThemeMode(mode)
    fun setSoundEnabled(enabled: Boolean) = settingsRepo.setSoundEnabled(enabled)
    fun setHapticsEnabled(enabled: Boolean) = settingsRepo.setHapticsEnabled(enabled)
    fun setReduceMotion(enabled: Boolean) = settingsRepo.setReduceMotion(enabled)
    fun setColorblindSafe(enabled: Boolean) = settingsRepo.setColorblindSafe(enabled)
    fun setStrictModeDefault(enabled: Boolean) = settingsRepo.setStrictModeDefault(enabled)
    fun setTimedModeDefault(enabled: Boolean) = settingsRepo.setTimedModeDefault(enabled)
    fun setAllowUndoInMaster(enabled: Boolean) = settingsRepo.setAllowUndoInMaster(enabled)
    fun resetProgress() = progressRepo.resetProgress()

    private fun persistWin(state: GameState) {
        val phase = state.phase as? GamePhase.Won ?: return
        val elapsedMs = phase.elapsedSeconds * 1000L
        when (val mode = state.config.mode) {
            is GameMode.Campaign -> {
                progressRepo.recordCampaignWin(
                    levelNumber = mode.levelNumber,
                    stars = phase.stars,
                    timeMs = elapsedMs,
                    moves = phase.moves,
                    arrowsClearedInRun = state.clearedCount
                )
            }
            is GameMode.Endless -> {
                progressRepo.recordEndlessClear(
                    arrowsClearedInRun = state.clearedCount,
                    timeMs = elapsedMs
                )
            }
            is GameMode.Challenging -> {
                progressRepo.recordChallengingClear(
                    arrowsClearedInRun = state.clearedCount,
                    timeMs = elapsedMs
                )
            }
            is GameMode.Daily -> {
                if (!dailyAttemptRecorded) {
                    dailyAttemptRecorded = true
                    progressRepo.recordDailyResult(
                        dateKey = mode.dateKey,
                        won = true,
                        arrowsClearedInRun = state.clearedCount,
                        timeMs = elapsedMs
                    )
                }
            }
            is GameMode.MiniDemo -> Unit
        }
        if (state.config.mode !is GameMode.MiniDemo) {
            AdMobManager.onLevelCompleted()
        }
    }

    private fun persistLossOrDeadlock(state: GameState) {
        val elapsedMs = state.elapsedSeconds * 1000L
        when (val mode = state.config.mode) {
            is GameMode.Campaign -> {
                progressRepo.recordCampaignFailure(
                    levelNumber = mode.levelNumber,
                    timeMs = elapsedMs,
                    arrowsClearedInRun = state.clearedCount
                )
            }
            is GameMode.Daily -> {
                if (!dailyAttemptRecorded) {
                    dailyAttemptRecorded = true
                    progressRepo.recordDailyResult(
                        dateKey = mode.dateKey,
                        won = false,
                        arrowsClearedInRun = state.clearedCount,
                        timeMs = elapsedMs
                    )
                }
            }
            else -> progressRepo.addPlayTime(elapsedMs, state.clearedCount)
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val activeEngine = engine ?: break
                if (activeEngine.state.phase !is GamePhase.Playing) break
                val timedOut = activeEngine.tickSecond()
                _gameUiState.value = _gameUiState.value?.copy(gameState = activeEngine.state)
                if (timedOut) {
                    soundPlayer.playError(settings.value.soundEnabled)
                    persistLossOrDeadlock(activeEngine.state)
                    if (activeEngine.state.config.mode !is GameMode.Daily) {
                        startAutoRestartCountdown()
                    }
                    break
                }
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    private fun startAutoRestartCountdown() {
        autoRestartJob?.cancel()
        autoRestartJob = viewModelScope.launch {
            for (secondsLeft in 2 downTo 1) {
                val active = engine?.state
                if (active == null || active.phase !is GamePhase.Lost) {
                    _gameUiState.value = _gameUiState.value?.copy(autoRestartSeconds = null)
                    return@launch
                }
                _gameUiState.value = _gameUiState.value?.copy(autoRestartSeconds = secondsLeft)
                delay(1000L)
            }
            val active = engine?.state
            if (active != null && active.phase is GamePhase.Lost && active.config.mode !is GameMode.Daily) {
                onRestartLevel()
            } else {
                _gameUiState.value = _gameUiState.value?.copy(autoRestartSeconds = null)
            }
        }
    }

    private fun cancelAutoRestart() {
        autoRestartJob?.cancel()
        autoRestartJob = null
        _gameUiState.value = _gameUiState.value?.copy(autoRestartSeconds = null)
    }

    private fun setScreen(screen: AppScreen) {
        _currentScreen.value = screen
        savedStateHandle[KEY_SAVED_ROUTE] = when (screen) {
            AppScreen.Home -> ROUTE_HOME
            is AppScreen.LevelSelect -> {
                savedStateHandle[KEY_SAVED_TIER] = screen.selectedTier?.number
                ROUTE_LEVEL_SELECT
            }
            AppScreen.Game -> ROUTE_GAME
            is AppScreen.Settings -> ROUTE_SETTINGS
            AppScreen.HowToPlay -> ROUTE_HOW_TO_PLAY
        }
    }

    override fun onCleared() {
        stopTimer()
        hintClearJob?.cancel()
        autoRestartJob?.cancel()
        soundPlayer.release()
        super.onCleared()
    }

    companion object {
        private const val KEY_SAVED_ROUTE = "saved_route"
        private const val KEY_SAVED_TIER = "saved_tier"
        private const val KEY_SAVED_MODE = "saved_mode"
        private const val KEY_SAVED_LEVEL = "saved_level"
        private const val KEY_SAVED_SEED = "saved_seed"
        private const val KEY_SAVED_ENDLESS_IDX = "saved_endless_idx"
        private const val KEY_SAVED_DAILY_KEY = "saved_daily_key"

        private const val ROUTE_HOME = "home"
        private const val ROUTE_LEVEL_SELECT = "level_select"
        private const val ROUTE_GAME = "game"
        private const val ROUTE_SETTINGS = "settings"
        private const val ROUTE_HOW_TO_PLAY = "how_to_play"

        private const val MODE_CAMPAIGN = "campaign"
        private const val MODE_ENDLESS = "endless"
        private const val MODE_CHALLENGING = "challenging"
        private const val MODE_DAILY = "daily"
    }
}
