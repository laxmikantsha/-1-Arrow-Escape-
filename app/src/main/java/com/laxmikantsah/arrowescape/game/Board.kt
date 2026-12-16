package com.laxmikantsah.arrowescape.game

/**
 * Immutable coordinate on a [Board].
 */
data class Position(val row: Int, val col: Int)

/**
 * Immutable representation of an Arrow Escape puzzle board.
 *
 * @property rows Number of rows on the grid.
 * @property cols Number of columns on the grid.
 * @property cells Row-major flat list of [rows] * [cols] cells.
 */
data class Board(
    val rows: Int,
    val cols: Int,
    val cells: List<Cell>
) {
    init {
        require(rows > 0 && cols > 0) { "Board dimensions must be positive: ${rows}x${cols}" }
        require(cells.size == rows * cols) {
            "Expected ${rows * cols} cells, got ${cells.size}"
        }
    }

    /** Returns the [Cell] at ([row], [col]). */
    operator fun get(row: Int, col: Int): Cell = cells[row * cols + col]

    /** Returns true if ([row], [col]) lies inside the board boundaries. */
    fun inBounds(row: Int, col: Int): Boolean =
        row in 0 until rows && col in 0 until cols

    /** Returns a copy of this board with ([row], [col]) replaced by [cell]. */
    fun withCell(row: Int, col: Int, cell: Cell): Board {
        require(inBounds(row, col)) { "Out of bounds: ($row, $col)" }
        val mutable = cells.toMutableList()
        mutable[row * cols + col] = cell
        return copy(cells = mutable)
    }

    /** Total number of individual arrows remaining across all layers on the board. */
    val totalArrowsRemaining: Int
        get() {
            var count = 0
            for (cell in cells) {
                if (cell is Cell.Arrow) {
                    count += cell.layer
                }
            }
            return count
        }

    /** Number of cells currently occupied by at least one arrow. */
    val arrowCellCount: Int
        get() = cells.count { it is Cell.Arrow }

    /** Number of permanent wall cells on the board. */
    val wallCount: Int
        get() = cells.count { it is Cell.Wall }

    /** True when all arrow cells have been cleared. */
    val isCleared: Boolean
        get() = cells.none { it is Cell.Arrow }

    companion object {
        /** Creates an empty [rows] x [cols] board filled with [Cell.Empty]. */
        fun empty(rows: Int, cols: Int): Board =
            Board(rows = rows, cols = cols, cells = List(rows * cols) { Cell.Empty })
    }
}
