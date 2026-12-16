package com.laxmikantsah.arrowescape.game

/**
 * Represents a single legal move in a puzzle solution.
 */
data class Move(
    val row: Int,
    val col: Int,
    val direction: Direction,
    val layer: Int
)

/**
 * Deterministic solver for Arrow Escape boards.
 */
object Solver {

    /**
     * Solves [board] by greedily removing free arrows (revealing stacked layers when present)
     * until the board is cleared or no free arrows remain.
     *
     * @return Complete ordered list of [Move]s that clears [board], or `null` if unsolvable.
     */
    fun solve(board: Board): List<Move>? {
        var current = board
        val solution = ArrayList<Move>(board.totalArrowsRemaining)
        while (!current.isCleared) {
            val freePositions = GameRules.freeArrowPositions(current)
            if (freePositions.isEmpty()) {
                return null
            }
            val pos = freePositions.first()
            val cell = current[pos.row, pos.col] as Cell.Arrow
            solution.add(
                Move(
                    row = pos.row,
                    col = pos.col,
                    direction = cell.direction,
                    layer = cell.layer
                )
            )
            current = current.withCell(pos.row, pos.col, cell.popped())
        }
        return solution
    }
}
