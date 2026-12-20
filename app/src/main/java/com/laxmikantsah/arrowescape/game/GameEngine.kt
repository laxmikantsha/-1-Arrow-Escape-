package com.laxmikantsah.arrowescape.game

/**
 * Recorded move entry on the Undo stack.
 */
data class MoveRecord(
    val row: Int,
    val col: Int,
    val direction: Direction,
    val layer: Int,
    val underlyingDirections: List<Direction>,
    val timestampMs: Long
)

/**
 * Outcome events emitted by [GameEngine] for sound, haptic, and UI animation feedback.
 */
sealed interface EngineEvent {
    data class ArrowEscaped(
        val row: Int,
        val col: Int,
        val direction: Direction,
        val revealedNextLayer: Boolean,
        val wonGame: Boolean
    ) : EngineEvent

    data class ArrowBlocked(
        val row: Int,
        val col: Int,
        val lostHeart: Boolean,
        val lostGame: Boolean
    ) : EngineEvent

    data object Undone : EngineEvent
    data class HintShown(val row: Int, val col: Int) : EngineEvent
    data object NoHintsLeft : EngineEvent
    data object NoUndoLeft : EngineEvent
    data object DeadlockDetected : EngineEvent
}

/**
 * Loss cause when [GamePhase.Lost] is reached.
 */
enum class LossReason {
    OUT_OF_HEARTS,
    TIME_UP
}

/**
 * High-level state machine phase for a game session.
 */
sealed interface GamePhase {
    data object Playing : GamePhase
    data class Won(
        val stars: Int,
        val moves: Int,
        val elapsedSeconds: Int,
        val isNewBestTime: Boolean
    ) : GamePhase

    data class Lost(val reason: LossReason) : GamePhase
}

/**
 * Immutable snapshot of an active game session managed by [GameEngine].
 */
data class GameState(
    val config: LevelConfig,
    val initialBoard: Board,
    val board: Board,
    val optimalTaps: Int,
    val parTimeSeconds: Int,
    val clearedCount: Int = 0,
    val totalMoves: Int = 0,
    val wrongTaps: Int = 0,
    val strictMode: Boolean,
    val heartsRemaining: Int,
    val maxHearts: Int,
    val timedMode: Boolean,
    val remainingSeconds: Int,
    val elapsedSeconds: Int = 0,
    val hintsRemaining: Int,
    val undoLimit: Int?,
    val undosUsed: Int = 0,
    val moveHistory: List<MoveRecord> = emptyList(),
    val hintedPosition: Position? = null,
    val isDeadlocked: Boolean = false,
    val phase: GamePhase = GamePhase.Playing
) {
    /** Remaining undo count, or `null` when unlimited. */
    val undosRemaining: Int?
        get() = undoLimit?.let { (it - undosUsed).coerceAtLeast(0) }

    /** True if the player can undo at least one move right now. */
    val canUndo: Boolean
        get() = moveHistory.isNotEmpty() &&
            (undosRemaining == null || undosRemaining!! > 0) &&
            (phase is GamePhase.Playing || phase is GamePhase.Lost)

    /** True if the Skip button should be offered (5+ wrong taps or 90+ seconds elapsed). */
    val canSkip: Boolean
        get() = config.mode is GameMode.Campaign &&
            phase is GamePhase.Playing &&
            (wrongTaps >= 5 || elapsedSeconds >= 90)
}

/**
 * Pure state machine driving Arrow Escape gameplay, undo, hints, timer, and win/loss transitions.
 */
class GameEngine(
    generatedLevel: GeneratedLevel,
    strictEnabled: Boolean,
    timedEnabled: Boolean,
    private val previousBestTimeSeconds: Int? = null
) {
    private val initialConfig = generatedLevel.config
    private val initialBoard = generatedLevel.board

    var state: GameState = createInitialState(
        generatedLevel = generatedLevel,
        strictEnabled = strictEnabled,
        timedEnabled = timedEnabled
    )
        private set

    private fun createInitialState(
        generatedLevel: GeneratedLevel,
        strictEnabled: Boolean,
        timedEnabled: Boolean
    ): GameState {
        val cfg = generatedLevel.config
        val strict = strictEnabled
        val timed = timedEnabled && cfg.timedAllowed
        val hearts = if (strict) cfg.maxHearts.coerceAtLeast(1) else 0
        val limitSec = if (timed) cfg.timedLimitSeconds(generatedLevel.optimalTaps) else 0
        return GameState(
            config = cfg,
            initialBoard = generatedLevel.board,
            board = generatedLevel.board,
            optimalTaps = generatedLevel.optimalTaps,
            parTimeSeconds = generatedLevel.parTimeSeconds,
            strictMode = strict,
            heartsRemaining = hearts,
            maxHearts = hearts,
            timedMode = timed,
            remainingSeconds = limitSec,
            hintsRemaining = cfg.hintBudget,
            undoLimit = cfg.undoLimit,
            isDeadlocked = GameRules.freeArrowPositions(generatedLevel.board).isEmpty() &&
                !generatedLevel.board.isCleared
        )
    }

    /**
     * Resets the current puzzle back to its initial board and counters.
     */
    fun restart(strictEnabled: Boolean = state.strictMode, timedEnabled: Boolean = state.timedMode) {
        val level = GeneratedLevel(initialConfig, initialBoard, state.optimalTaps, state.parTimeSeconds)
        state = createInitialState(level, strictEnabled, timedEnabled)
    }

    /**
     * Handles a tap on ([row], [col]) at [timestampMs] and returns an optional [EngineEvent].
     */
    fun tap(row: Int, col: Int, timestampMs: Long): EngineEvent? {
        if (state.phase !is GamePhase.Playing) return null
        return when (val outcome = GameRules.tapCell(state.board, row, col)) {
            is TapOutcome.Ignored -> null
            is TapOutcome.Cleared -> {
                val record = MoveRecord(
                    row = row,
                    col = col,
                    direction = outcome.direction,
                    layer = outcome.layer,
                    underlyingDirections = outcome.underlyingDirections,
                    timestampMs = timestampMs
                )
                val newCleared = state.clearedCount + 1
                val newMoves = state.totalMoves + 1
                val won = outcome.newBoard.isCleared
                val deadlocked = !won && GameRules.freeArrowPositions(outcome.newBoard).isEmpty()
                val newPhase = if (won) {
                    val stars = computeStars(
                        wrongTaps = state.wrongTaps,
                        elapsedSeconds = state.elapsedSeconds,
                        parTimeSeconds = state.parTimeSeconds,
                        strictMode = state.strictMode
                    )
                    val isBest = previousBestTimeSeconds == null ||
                        state.elapsedSeconds < previousBestTimeSeconds
                    GamePhase.Won(
                        stars = stars,
                        moves = newMoves,
                        elapsedSeconds = state.elapsedSeconds,
                        isNewBestTime = isBest
                    )
                } else {
                    GamePhase.Playing
                }
                state = state.copy(
                    board = outcome.newBoard,
                    clearedCount = newCleared,
                    totalMoves = newMoves,
                    moveHistory = state.moveHistory + record,
                    hintedPosition = null,
                    isDeadlocked = deadlocked,
                    phase = newPhase
                )
                if (deadlocked) {
                    EngineEvent.DeadlockDetected
                } else {
                    EngineEvent.ArrowEscaped(
                        row = row,
                        col = col,
                        direction = outcome.direction,
                        revealedNextLayer = outcome.revealedNextLayer,
                        wonGame = won
                    )
                }
            }
            is TapOutcome.Blocked -> {
                val newWrong = state.wrongTaps + 1
                val newMoves = state.totalMoves + 1
                val newHearts = if (state.strictMode) (state.heartsRemaining - 1).coerceAtLeast(0) else 0
                val lost = state.strictMode && newHearts <= 0
                state = state.copy(
                    wrongTaps = newWrong,
                    totalMoves = newMoves,
                    heartsRemaining = newHearts,
                    phase = if (lost) GamePhase.Lost(LossReason.OUT_OF_HEARTS) else GamePhase.Playing
                )
                EngineEvent.ArrowBlocked(
                    row = row,
                    col = col,
                    lostHeart = state.strictMode,
                    lostGame = lost
                )
            }
        }
    }

    /**
     * Undoes the most recent cleared arrow move, restoring stacked layers and recovering from loss if applicable.
     */
    fun undo(): EngineEvent {
        if (!state.canUndo) return EngineEvent.NoUndoLeft
        val last = state.moveHistory.last()
        val restoredCell = Cell.Arrow(
            direction = last.direction,
            underlyingDirections = last.underlyingDirections
        )
        val restoredBoard = state.board.withCell(last.row, last.col, restoredCell)
        val restoredHearts = if (state.phase is GamePhase.Lost && state.strictMode) {
            state.heartsRemaining.coerceAtLeast(1)
        } else {
            state.heartsRemaining
        }
        state = state.copy(
            board = restoredBoard,
            clearedCount = (state.clearedCount - 1).coerceAtLeast(0),
            undosUsed = state.undosUsed + 1,
            moveHistory = state.moveHistory.dropLast(1),
            hintedPosition = null,
            isDeadlocked = false,
            heartsRemaining = restoredHearts,
            phase = GamePhase.Playing
        )
        return EngineEvent.Undone
    }

    /**
     * Consumes one hint if available and highlights the first move returned by [Solver.solve].
     */
    fun requestHint(): EngineEvent {
        if (state.phase !is GamePhase.Playing) return EngineEvent.NoHintsLeft
        if (state.hintsRemaining <= 0) return EngineEvent.NoHintsLeft
        val solution = Solver.solve(state.board)
        if (solution.isNullOrEmpty()) {
            state = state.copy(isDeadlocked = true)
            return EngineEvent.DeadlockDetected
        }
        val firstMove = solution.first()
        val pos = Position(firstMove.row, firstMove.col)
        state = state.copy(
            hintsRemaining = state.hintsRemaining - 1,
            hintedPosition = pos
        )
        return EngineEvent.HintShown(pos.row, pos.col)
    }

    /**
     * Grants extra hint(s) (e.g. from a completed rewarded video ad).
     */
    fun grantExtraHint(amount: Int = 1) {
        if (amount <= 0) return
        state = state.copy(hintsRemaining = state.hintsRemaining + amount)
    }

    /**
     * Clears the active hint highlight after its 2-second display window expires.
     */
    fun clearHintHighlight() {
        if (state.hintedPosition != null) {
            state = state.copy(hintedPosition = null)
        }
    }

    /**
     * Advances the game clock by 1 second when in [GamePhase.Playing].
     * Triggers [GamePhase.Lost] with [LossReason.TIME_UP] if Timed mode hits 0.
     */
    fun tickSecond(): Boolean {
        if (state.phase !is GamePhase.Playing) return false
        val nextElapsed = state.elapsedSeconds + 1
        if (state.timedMode) {
            val nextRemaining = (state.remainingSeconds - 1).coerceAtLeast(0)
            val lost = nextRemaining <= 0
            state = state.copy(
                elapsedSeconds = nextElapsed,
                remainingSeconds = nextRemaining,
                phase = if (lost) GamePhase.Lost(LossReason.TIME_UP) else GamePhase.Playing
            )
            return lost
        } else {
            state = state.copy(elapsedSeconds = nextElapsed)
            return false
        }
    }

    companion object {
        /**
         * Computes 1 to 3 stars based on mistakes and completion time relative to par.
         */
        fun computeStars(
            wrongTaps: Int,
            elapsedSeconds: Int,
            parTimeSeconds: Int,
            strictMode: Boolean
        ): Int {
            return when {
                wrongTaps == 0 && elapsedSeconds <= (parTimeSeconds * 1.4f).toInt().coerceAtLeast(parTimeSeconds + 3) -> 3
                wrongTaps <= if (strictMode) 1 else 2 -> 2
                else -> 1
            }
        }
    }
}
