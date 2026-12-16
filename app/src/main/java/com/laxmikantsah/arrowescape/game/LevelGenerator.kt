package com.laxmikantsah.arrowescape.game

import java.util.Random
import kotlin.math.ceil

/**
 * Generated puzzle artifact ready for gameplay.
 */
data class GeneratedLevel(
    val config: LevelConfig,
    val board: Board,
    val optimalTaps: Int,
    val parTimeSeconds: Int
)

/**
 * Deterministic reverse-construction generator for Arrow Escape boards.
 */
object LevelGenerator {

    private const val MAX_PLACEMENT_ATTEMPTS = 200
    private const val MAX_SEED_RETRIES = 50

    /**
     * Generates a guaranteed-solvable [GeneratedLevel] from [config] using seeded reverse construction.
     * The same [LevelConfig.seed] always produces the exact same board.
     */
    fun generate(config: LevelConfig): GeneratedLevel {
        var fallbackBoard: Board? = null

        for (offset in 0 until MAX_SEED_RETRIES) {
            val attemptSeed = config.seed + offset.toLong()
            val candidate = buildCandidate(config, attemptSeed)
            val solution = Solver.solve(candidate) ?: continue
            if (fallbackBoard == null) {
                fallbackBoard = candidate
            }
            if (passesQualityGates(candidate, config, solution)) {
                val totalArrows = candidate.totalArrowsRemaining
                return GeneratedLevel(
                    config = config,
                    board = candidate,
                    optimalTaps = totalArrows,
                    parTimeSeconds = config.parTimeSeconds(totalArrows)
                )
            }
        }

        val finalBoard = fallbackBoard ?: buildGuaranteedFallback(config)
        val totalArrows = finalBoard.totalArrowsRemaining
        return GeneratedLevel(
            config = config,
            board = finalBoard,
            optimalTaps = totalArrows,
            parTimeSeconds = config.parTimeSeconds(totalArrows)
        )
    }

    private fun buildCandidate(config: LevelConfig, seed: Long): Board {
        val random = Random(seed)
        val rows = config.rows
        val cols = config.cols
        val totalCells = rows * cols
        var board = Board.empty(rows, cols)

        // Step a: place walls on random non-corner cells.
        val cornerPositions = setOf(
            Position(0, 0),
            Position(0, cols - 1),
            Position(rows - 1, 0),
            Position(rows - 1, cols - 1)
        )
        val wallCandidates = ArrayList<Position>(totalCells)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val p = Position(r, c)
                if (p !in cornerPositions) {
                    wallCandidates.add(p)
                }
            }
        }
        shuffleWithRandom(wallCandidates, random)
        val maxAllowedWalls = (totalCells - ceil(totalCells * 0.58f).toInt()).coerceAtLeast(0)
        val wallsToPlace = config.wallCount.coerceAtMost(maxAllowedWalls).coerceAtMost(wallCandidates.size)
        for (i in 0 until wallsToPlace) {
            val wp = wallCandidates[i]
            board = board.withCell(wp.row, wp.col, Cell.Wall)
        }

        // Step b: reverse-construct base layer-1 arrows whose ray is clear at placement time.
        val minRequiredArrows = ceil(totalCells * 0.55f).toInt()
        val targetArrows = (totalCells * config.targetFillRatio).toInt()
            .coerceIn(minRequiredArrows, totalCells - wallsToPlace)

        val arrowPositions = ArrayList<Position>()
        var attempts = 0
        while (arrowPositions.size < targetArrows && attempts < MAX_PLACEMENT_ATTEMPTS) {
            attempts++
            val emptyCells = emptyCellsOf(board)
            if (emptyCells.isEmpty()) break
            val pos = emptyCells[random.nextInt(emptyCells.size)]
            val dirs = config.allowedDirections.toMutableList()
            shuffleWithRandom(dirs, random)
            val chosenDir = dirs.firstOrNull { dir ->
                GameRules.isRayClear(board, pos.row, pos.col, dir)
            }
            if (chosenDir != null) {
                board = board.withCell(pos.row, pos.col, Cell.Arrow(chosenDir))
                arrowPositions.add(pos)
            }
        }

        // Step c: add stacked layers (layer 2 and layer 3) where the extra layer's ray is clear.
        if (config.maxLayer > 1 && arrowPositions.isNotEmpty()) {
            val stackCandidates = arrowPositions.toMutableList()
            shuffleWithRandom(stackCandidates, random)
            val stackTargetCount = (arrowPositions.size * 0.35f).toInt().coerceAtLeast(1)
            var stacked = 0
            for (pos in stackCandidates) {
                if (stacked >= stackTargetCount) break
                val existing = board[pos.row, pos.col] as? Cell.Arrow ?: continue
                if (existing.layer >= config.maxLayer) continue

                val dirs = config.allowedDirections.toMutableList()
                shuffleWithRandom(dirs, random)
                val extraDir = dirs.firstOrNull { dir ->
                    dir != existing.direction && GameRules.isRayClear(board, pos.row, pos.col, dir)
                }
                if (extraDir != null) {
                    var updated = existing.pushed(extraDir)
                    // Optional layer 3 in Master tier
                    if (config.maxLayer >= 3 && random.nextFloat() < 0.35f) {
                        shuffleWithRandom(dirs, random)
                        val thirdDir = dirs.firstOrNull { dir ->
                            dir != updated.direction && GameRules.isRayClear(board, pos.row, pos.col, dir)
                        }
                        if (thirdDir != null) {
                            updated = updated.pushed(thirdDir)
                        }
                    }
                    board = board.withCell(pos.row, pos.col, updated)
                    stacked++
                }
            }
        }

        return board
    }

    private fun passesQualityGates(
        board: Board,
        config: LevelConfig,
        solution: List<Move>
    ): Boolean {
        val totalCells = config.rows * config.cols
        val minFilled = ceil(totalCells * 0.55f).toInt()
        if (board.arrowCellCount < minFilled) return false
        if (GameRules.freeArrowPositions(board).size < 3) return false
        if (solution.size != board.totalArrowsRemaining) return false
        return true
    }

    private fun buildGuaranteedFallback(config: LevelConfig): Board {
        var board = Board.empty(config.rows, config.cols)
        val centerRow = config.rows / 2
        val centerCol = config.cols / 2
        for (r in 0 until config.rows) {
            for (c in 0 until config.cols) {
                val dir = when {
                    r < centerRow -> Direction.UP
                    r > centerRow -> Direction.DOWN
                    c < centerCol -> Direction.LEFT
                    else -> Direction.RIGHT
                }
                board = board.withCell(r, c, Cell.Arrow(dir))
            }
        }
        return board
    }

    private fun emptyCellsOf(board: Board): List<Position> {
        val list = ArrayList<Position>(board.rows * board.cols)
        for (r in 0 until board.rows) {
            for (c in 0 until board.cols) {
                if (board[r, c] == Cell.Empty) {
                    list.add(Position(r, c))
                }
            }
        }
        return list
    }

    private fun <T> shuffleWithRandom(list: MutableList<T>, random: Random) {
        for (i in list.size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = list[i]
            list[i] = list[j]
            list[j] = tmp
        }
    }

    /**
     * Returns a fixed 3x3 interactive mini demo board for the How to Play screen.
     */
    fun miniDemoBoard(): Board {
        val cells = listOf(
            Cell.Arrow(Direction.UP), Cell.Arrow(Direction.RIGHT), Cell.Empty,
            Cell.Arrow(Direction.LEFT), Cell.Arrow(Direction.LEFT), Cell.Wall,
            Cell.Empty, Cell.Arrow(Direction.DOWN), Cell.Arrow(Direction.DOWN)
        )
        return Board(rows = 3, cols = 3, cells = cells)
    }
}
