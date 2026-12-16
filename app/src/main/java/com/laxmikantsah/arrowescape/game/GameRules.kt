package com.laxmikantsah.arrowescape.game

/**
 * Result of attempting to tap a cell at ([row], [col]).
 */
sealed interface TapOutcome {
    /** The tapped arrow had a clear ray to the edge and escaped. */
    data class Cleared(
        val newBoard: Board,
        val row: Int,
        val col: Int,
        val direction: Direction,
        val layer: Int,
        val underlyingDirections: List<Direction>,
        val revealedNextLayer: Boolean
    ) : TapOutcome

    /** The tapped arrow was blocked by a wall or another arrow along its ray. */
    data class Blocked(
        val row: Int,
        val col: Int,
        val direction: Direction
    ) : TapOutcome

    /** The tapped cell was Empty or a Wall and cannot be interacted with. */
    data object Ignored : TapOutcome
}

/**
 * Pure functions defining the exact Arrow Escape rules.
 */
object GameRules {

    /**
     * Returns true if every cell strictly between ([row], [col]) and the board edge
     * along [direction] is [Cell.Empty].
     */
    fun isRayClear(board: Board, row: Int, col: Int, direction: Direction): Boolean {
        var r = row + direction.dRow
        var c = col + direction.dCol
        while (board.inBounds(r, c)) {
            if (board[r, c] != Cell.Empty) {
                return false
            }
            r += direction.dRow
            c += direction.dCol
        }
        return true
    }

    /**
     * Returns true if ([row], [col]) holds an [Cell.Arrow] whose path to the board edge is clear.
     */
    fun isArrowFree(board: Board, row: Int, col: Int): Boolean {
        if (!board.inBounds(row, col)) return false
        val cell = board[row, col]
        return cell is Cell.Arrow && isRayClear(board, row, col, cell.direction)
    }

    /**
     * Returns all board [Position]s that currently contain a free (tappable) arrow.
     */
    fun freeArrowPositions(board: Board): List<Position> {
        val result = ArrayList<Position>()
        for (r in 0 until board.rows) {
            for (c in 0 until board.cols) {
                if (isArrowFree(board, r, c)) {
                    result.add(Position(r, c))
                }
            }
        }
        return result
    }

    /**
     * Evaluates tapping the cell at ([row], [col]) and returns the resulting [TapOutcome].
     */
    fun tapCell(board: Board, row: Int, col: Int): TapOutcome {
        if (!board.inBounds(row, col)) return TapOutcome.Ignored
        val cell = board[row, col] as? Cell.Arrow ?: return TapOutcome.Ignored
        return if (isRayClear(board, row, col, cell.direction)) {
            val nextCell = cell.popped()
            TapOutcome.Cleared(
                newBoard = board.withCell(row, col, nextCell),
                row = row,
                col = col,
                direction = cell.direction,
                layer = cell.layer,
                underlyingDirections = cell.underlyingDirections,
                revealedNextLayer = nextCell is Cell.Arrow
            )
        } else {
            TapOutcome.Blocked(row = row, col = col, direction = cell.direction)
        }
    }
}
