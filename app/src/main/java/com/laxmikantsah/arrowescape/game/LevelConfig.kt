package com.laxmikantsah.arrowescape.game

import kotlin.math.roundToInt

/**
 * Difficulty tiers 1 through 6 for campaign progression.
 */
enum class DifficultyTier(
    val number: Int,
    val title: String,
    val rows: Int,
    val cols: Int,
    val allowedDirections: List<Direction>,
    val minWalls: Int,
    val maxWalls: Int,
    val maxLayer: Int,
    val strictDefault: Boolean,
    val defaultHearts: Int,
    val hintBudget: Int,
    val defaultUndoLimit: Int?,
    val levelCount: Int,
    val startLevelNumber: Int
) {
    ROOKIE(
        number = 1,
        title = "Rookie",
        rows = 4,
        cols = 4,
        allowedDirections = Direction.CARDINAL,
        minWalls = 0,
        maxWalls = 0,
        maxLayer = 1,
        strictDefault = true,
        defaultHearts = 4,
        hintBudget = 3,
        defaultUndoLimit = null,
        levelCount = 10,
        startLevelNumber = 1
    ),
    EASY(
        number = 2,
        title = "Easy",
        rows = 5,
        cols = 5,
        allowedDirections = Direction.CARDINAL,
        minWalls = 0,
        maxWalls = 2,
        maxLayer = 1,
        strictDefault = true,
        defaultHearts = 4,
        hintBudget = 3,
        defaultUndoLimit = null,
        levelCount = 40,
        startLevelNumber = 11
    ),
    NORMAL(
        number = 3,
        title = "Normal",
        rows = 6,
        cols = 6,
        allowedDirections = Direction.CARDINAL,
        minWalls = 2,
        maxWalls = 4,
        maxLayer = 1,
        strictDefault = true,
        defaultHearts = 3,
        hintBudget = 2,
        defaultUndoLimit = null,
        levelCount = 50,
        startLevelNumber = 51
    ),
    HARD(
        number = 4,
        title = "Hard",
        rows = 7,
        cols = 7,
        allowedDirections = Direction.CARDINAL,
        minWalls = 4,
        maxWalls = 6,
        maxLayer = 2,
        strictDefault = true,
        defaultHearts = 3,
        hintBudget = 2,
        defaultUndoLimit = 3,
        levelCount = 50,
        startLevelNumber = 101
    ),
    EXPERT(
        number = 5,
        title = "Expert",
        rows = 8,
        cols = 8,
        allowedDirections = Direction.ALL,
        minWalls = 5,
        maxWalls = 8,
        maxLayer = 2,
        strictDefault = true,
        defaultHearts = 3,
        hintBudget = 1,
        defaultUndoLimit = 3,
        levelCount = 50,
        startLevelNumber = 151
    ),
    MASTER(
        number = 6,
        title = "Master",
        rows = 9,
        cols = 9,
        allowedDirections = Direction.ALL,
        minWalls = 6,
        maxWalls = 10,
        maxLayer = 3,
        strictDefault = true,
        defaultHearts = 2,
        hintBudget = 1,
        defaultUndoLimit = 0,
        levelCount = 50,
        startLevelNumber = 201
    );

    val endLevelNumber: Int get() = startLevelNumber + levelCount - 1
    val maxStars: Int get() = levelCount * 3
    val timedAvailable: Boolean get() = number >= 3

    companion object {
        const val TOTAL_CAMPAIGN_LEVELS: Int = 250

        /** Returns the [DifficultyTier] owning campaign [levelNumber] (1..250). */
        fun forLevel(levelNumber: Int): DifficultyTier {
            val clamped = levelNumber.coerceIn(1, TOTAL_CAMPAIGN_LEVELS)
            return entries.first { clamped in it.startLevelNumber..it.endLevelNumber }
        }
    }
}

/**
 * Play mode identifier for a generated puzzle.
 */
sealed interface GameMode {
    data class Campaign(val levelNumber: Int) : GameMode
    data class Endless(val index: Int, val seed: Long) : GameMode
    data class Challenging(val index: Int, val seed: Long) : GameMode
    data class Daily(val dateKey: String, val seed: Long) : GameMode
    data object MiniDemo : GameMode
}

/**
 * Full configuration and metadata for a single generated puzzle level.
 */
data class LevelConfig(
    val mode: GameMode,
    val tierLabel: String,
    val tierNumber: Int,
    val rows: Int,
    val cols: Int,
    val allowedDirections: List<Direction>,
    val wallCount: Int,
    val maxLayer: Int,
    val targetFillRatio: Float,
    val seed: Long,
    val strictDefault: Boolean,
    val maxHearts: Int,
    val hintBudget: Int,
    val undoLimit: Int?,
    val timedAllowed: Boolean
) {
    /** Computes par time in seconds for [totalArrows] (1.1 seconds per arrow, rounded). */
    fun parTimeSeconds(totalArrows: Int): Int = (totalArrows * 1.1f).roundToInt().coerceAtLeast(3)

    /** Computes countdown duration in seconds when Timed mode is enabled (par time * 1.6). */
    fun timedLimitSeconds(totalArrows: Int): Int =
        (parTimeSeconds(totalArrows) * 1.6f).roundToInt().coerceAtLeast(5)
}

/**
 * Maps campaign levels, endless rounds, challenging rounds, and daily challenges to deterministic [LevelConfig]s.
 */
object LevelConfigFactory {

    /**
     * Builds the deterministic [LevelConfig] for campaign [levelNumber] (1..250).
     */
    fun campaign(levelNumber: Int, allowUndoInMaster: Boolean = false): LevelConfig {
        val level = levelNumber.coerceIn(1, DifficultyTier.TOTAL_CAMPAIGN_LEVELS)
        val tier = DifficultyTier.forLevel(level)
        val localIndex = level - tier.startLevelNumber
        val progress = if (tier.levelCount <= 1) 0f else localIndex.toFloat() / (tier.levelCount - 1)
        val wallSpan = tier.maxWalls - tier.minWalls
        val wallCount = tier.minWalls + (wallSpan * progress).roundToInt()
        val targetFill = (0.64f + 0.16f * progress).coerceIn(0.60f, 0.82f)
        val undoLimit = if (tier == DifficultyTier.MASTER && allowUndoInMaster) {
            3
        } else {
            tier.defaultUndoLimit
        }
        return LevelConfig(
            mode = GameMode.Campaign(level),
            tierLabel = tier.title,
            tierNumber = tier.number,
            rows = tier.rows,
            cols = tier.cols,
            allowedDirections = tier.allowedDirections,
            wallCount = wallCount,
            maxLayer = tier.maxLayer,
            targetFillRatio = targetFill,
            seed = 100_000L + level * 7_919L,
            strictDefault = tier.strictDefault,
            maxHearts = if (tier.defaultHearts > 0) tier.defaultHearts else 3,
            hintBudget = tier.hintBudget,
            undoLimit = undoLimit,
            timedAllowed = tier.timedAvailable
        )
    }

    /**
     * Builds a procedural Endless "Zen" level seeded from [epochSeed] + [roundIndex].
     */
    fun endless(roundIndex: Int, epochSeed: Long): LevelConfig {
        val sizes = intArrayOf(5, 6, 7, 8, 9)
        val size = sizes[(roundIndex.coerceAtLeast(0)) % sizes.size]
        val useAllDirs = size >= 8
        val maxLayer = when {
            size >= 9 -> 3
            size >= 7 -> 2
            else -> 1
        }
        val walls = (size - 3).coerceIn(1, 8)
        return LevelConfig(
            mode = GameMode.Endless(roundIndex, epochSeed),
            tierLabel = "Zen",
            tierNumber = 0,
            rows = size,
            cols = size,
            allowedDirections = if (useAllDirs) Direction.ALL else Direction.CARDINAL,
            wallCount = walls,
            maxLayer = maxLayer,
            targetFillRatio = 0.70f,
            seed = epochSeed + roundIndex * 31_337L,
            strictDefault = true,
            maxHearts = 4,
            hintBudget = 3,
            undoLimit = null,
            timedAllowed = false
        )
    }

    /**
     * Builds an ultra-hard 9x9 Challenging Phase puzzle with all 8 directions, 3 layers,
     * dense walls, Strict 2-heart mode, and 1 hint.
     */
    fun challenging(roundIndex: Int, epochSeed: Long, allowUndoInMaster: Boolean = false): LevelConfig {
        val safeRound = roundIndex.coerceAtLeast(0)
        val walls = 8 + (safeRound % 4)
        return LevelConfig(
            mode = GameMode.Challenging(safeRound, epochSeed),
            tierLabel = "Challenging",
            tierNumber = 6,
            rows = 9,
            cols = 9,
            allowedDirections = Direction.ALL,
            wallCount = walls,
            maxLayer = 3,
            targetFillRatio = 0.80f,
            seed = epochSeed + safeRound * 49_999L + 777L,
            strictDefault = true,
            maxHearts = 2,
            hintBudget = 1,
            undoLimit = if (allowUndoInMaster) 2 else 0,
            timedAllowed = true
        )
    }

    /**
     * Builds the deterministic Daily 7x7 puzzle for [dateKey] (formatted yyyyMMdd).
     */
    fun daily(dateKey: String): LevelConfig {
        val numericSeed = dateKey.toLongOrNull() ?: 20260101L
        return LevelConfig(
            mode = GameMode.Daily(dateKey = dateKey, seed = numericSeed),
            tierLabel = "Daily",
            tierNumber = 4,
            rows = 7,
            cols = 7,
            allowedDirections = Direction.ALL,
            wallCount = 5,
            maxLayer = 2,
            targetFillRatio = 0.72f,
            seed = numericSeed * 1_04729L,
            strictDefault = true,
            maxHearts = 3,
            hintBudget = 2,
            undoLimit = 3,
            timedAllowed = false
        )
    }
}
