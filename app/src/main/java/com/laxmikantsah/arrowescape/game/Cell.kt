package com.laxmikantsah.arrowescape.game

/**
 * Represents the state of a single cell on the game board.
 */
sealed interface Cell {
    /** An unoccupied cell that rays can pass through freely. */
    data object Empty : Cell

    /** A permanent obstacle cell that blocks all rays and cannot be removed. */
    data object Wall : Cell

    /**
     * An arrow cell with a visible top [direction] and 0 to 2 hidden underlying layers.
     *
     * @property direction The currently visible arrow direction.
     * @property underlyingDirections Hidden arrow directions revealed one-by-one when the top arrow escapes.
     */
    data class Arrow(
        val direction: Direction,
        val underlyingDirections: List<Direction> = emptyList()
    ) : Cell {
        /** Current stack depth (1 = single arrow, 2 or 3 = stacked arrows). */
        val layer: Int get() = 1 + underlyingDirections.size

        /**
         * Returns the resulting [Cell] after the top arrow escapes:
         * either the next stacked [Arrow] or [Empty] if [layer] was 1.
         */
        fun popped(): Cell =
            if (underlyingDirections.isEmpty()) {
                Empty
            } else {
                Arrow(
                    direction = underlyingDirections.first(),
                    underlyingDirections = underlyingDirections.drop(1)
                )
            }

        /**
         * Returns a new [Arrow] with [newTopDirection] stacked on top of the current arrow.
         */
        fun pushed(newTopDirection: Direction): Arrow =
            Arrow(
                direction = newTopDirection,
                underlyingDirections = listOf(direction) + underlyingDirections
            )
    }
}
