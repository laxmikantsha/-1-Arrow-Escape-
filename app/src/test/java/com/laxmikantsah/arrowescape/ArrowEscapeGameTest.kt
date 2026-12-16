package com.laxmikantsah.arrowescape

import com.laxmikantsah.arrowescape.game.Board
import com.laxmikantsah.arrowescape.game.Cell
import com.laxmikantsah.arrowescape.game.DifficultyTier
import com.laxmikantsah.arrowescape.game.Direction
import com.laxmikantsah.arrowescape.game.EngineEvent
import com.laxmikantsah.arrowescape.game.GameEngine
import com.laxmikantsah.arrowescape.game.GamePhase
import com.laxmikantsah.arrowescape.game.GameRules
import com.laxmikantsah.arrowescape.game.GeneratedLevel
import com.laxmikantsah.arrowescape.game.LevelConfigFactory
import com.laxmikantsah.arrowescape.game.LevelGenerator
import com.laxmikantsah.arrowescape.game.LossReason
import com.laxmikantsah.arrowescape.game.Solver
import com.laxmikantsah.arrowescape.game.TapOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArrowEscapeGameTest {

    @Test
    fun `generated levels across all 6 tiers are solvable and meet quality gates`() {
        val sampleLevels = listOf(1, 5, 11, 30, 51, 75, 101, 130, 151, 180, 201, 230, 250)
        for (levelNum in sampleLevels) {
            val config = LevelConfigFactory.campaign(levelNum)
            val generated = LevelGenerator.generate(config)
            val board = generated.board

            val freeAtStart = GameRules.freeArrowPositions(board)
            assertTrue("Level $levelNum should have >= 3 free arrows", freeAtStart.size >= 3)

            val fillRatio = board.arrowCellCount.toFloat() / (board.rows * board.cols).toFloat()
            assertTrue("Level $levelNum fill ratio $fillRatio should be >= 0.55", fillRatio >= 0.55f)

            val solution = Solver.solve(board)
            assertNotNull("Level $levelNum must be solvable", solution)
            assertEquals(generated.optimalTaps, solution!!.size)
        }
    }

    @Test
    fun `solver returns complete move list that clears the board via GameRules`() {
        val config = LevelConfigFactory.campaign(levelNumber = 125)
        val generated = LevelGenerator.generate(config)
        val solution = Solver.solve(generated.board)
        assertNotNull(solution)

        var current = generated.board
        for (move in solution!!) {
            val outcome = GameRules.tapCell(current, move.row, move.col)
            assertTrue("Move $move should be free and clear", outcome is TapOutcome.Cleared)
            current = (outcome as TapOutcome.Cleared).newBoard
        }
        assertTrue("Replaying full solver path must clear board", current.isCleared)
    }

    @Test
    fun `stacked layers resolve sequentially and undo restores exact layer`() {
        val stackedCell = Cell.Arrow(
            direction = Direction.UP,
            underlyingDirections = listOf(Direction.RIGHT, Direction.DOWN)
        )
        val board = Board(
            rows = 3,
            cols = 3,
            cells = listOf(
                Cell.Empty, Cell.Empty, Cell.Empty,
                Cell.Empty, stackedCell, Cell.Empty,
                Cell.Empty, Cell.Empty, Cell.Empty
            )
        )
        val config = LevelConfigFactory.campaign(levelNumber = 1)
        val engine = GameEngine(
            generatedLevel = com.laxmikantsah.arrowescape.game.GeneratedLevel(
                config = config,
                board = board,
                optimalTaps = 3,
                parTimeSeconds = 3
            ),
            strictEnabled = false,
            timedEnabled = false
        )

        // Tap 1: UP escapes -> reveals RIGHT (layer 2)
        engine.tap(1, 1, 100L)
        val afterFirst = engine.state.board[1, 1] as Cell.Arrow
        assertEquals(Direction.RIGHT, afterFirst.direction)
        assertEquals(2, afterFirst.layer)

        // Tap 2: RIGHT escapes -> reveals DOWN (layer 1)
        engine.tap(1, 1, 200L)
        val afterSecond = engine.state.board[1, 1] as Cell.Arrow
        assertEquals(Direction.DOWN, afterSecond.direction)
        assertEquals(1, afterSecond.layer)

        // Undo restores RIGHT (layer 2)
        engine.undo()
        val afterUndo = engine.state.board[1, 1] as Cell.Arrow
        assertEquals(Direction.RIGHT, afterUndo.direction)
        assertEquals(2, afterUndo.layer)

        // Complete remaining 2 taps -> win
        engine.tap(1, 1, 300L)
        engine.tap(1, 1, 400L)
        assertTrue(engine.state.board.isCleared)
        assertTrue(engine.state.phase is GamePhase.Won)
    }

    @Test
    fun `seeded generation is strictly deterministic`() {
        for (tier in DifficultyTier.entries) {
            val configA = LevelConfigFactory.campaign(tier.startLevelNumber)
            val configB = LevelConfigFactory.campaign(tier.startLevelNumber)
            val genA = LevelGenerator.generate(configA)
            val genB = LevelGenerator.generate(configB)
            assertEquals(genA.board, genB.board)
            assertEquals(genA.optimalTaps, genB.optimalTaps)
        }
    }

    @Test
    fun `solver returns null on unsolvable deadlock and diagonal rays work`() {
        // 2x2 cycle: each arrow points at the next arrow
        val deadlocked = Board(
            rows = 2,
            cols = 2,
            cells = listOf(
                Cell.Arrow(Direction.RIGHT), Cell.Arrow(Direction.DOWN),
                Cell.Arrow(Direction.UP), Cell.Arrow(Direction.LEFT)
            )
        )
        assertNull(Solver.solve(deadlocked))

        // Diagonal ray check: center arrow UP_LEFT blocked by (0,0) wall, clear when (0,0) empty
        val diagBlocked = Board(
            rows = 3,
            cols = 3,
            cells = listOf(
                Cell.Wall, Cell.Empty, Cell.Empty,
                Cell.Empty, Cell.Arrow(Direction.UP_LEFT), Cell.Empty,
                Cell.Empty, Cell.Empty, Cell.Empty
            )
        )
        assertFalse(GameRules.isArrowFree(diagBlocked, 1, 1))
        val diagClear = diagBlocked.withCell(0, 0, Cell.Empty)
        assertTrue(GameRules.isArrowFree(diagClear, 1, 1))
    }

    @Test
    fun `mini demo board and daily level are solvable`() {
        val demo = LevelGenerator.miniDemoBoard()
        val demoSolution = Solver.solve(demo)
        assertNotNull(demoSolution)

        val daily = LevelGenerator.generate(LevelConfigFactory.daily("20261212"))
        val dailySolution = Solver.solve(daily.board)
        assertNotNull(dailySolution)
        assertEquals(7, daily.board.rows)
        assertEquals(7, daily.board.cols)
    }

    @Test
    fun `challenging phase generates solvable 9x9 multi-layer boards`() {
        for (round in 0..2) {
            val config = LevelConfigFactory.challenging(roundIndex = round, epochSeed = 1_700_000_000L)
            val generated = LevelGenerator.generate(config)
            assertEquals(9, generated.board.rows)
            assertEquals(9, generated.board.cols)
            assertTrue(config.strictDefault)
            assertEquals(2, config.maxHearts)
            val solution = Solver.solve(generated.board)
            assertNotNull("Challenging round $round must be solvable", solution)
            assertEquals(generated.optimalTaps, solution!!.size)
        }
    }

    @Test
    fun `three to four wrong taps trigger game over and restart resets same level`() {
        // Rookie level (4 wrong taps allowed) and Normal level (3 wrong taps allowed)
        val cases = listOf(
            LevelConfigFactory.campaign(levelNumber = 1) to 4,
            LevelConfigFactory.campaign(levelNumber = 51) to 3,
            LevelConfigFactory.endless(roundIndex = 0, epochSeed = 12345L) to 4
        )

        val blockedBoard = Board(
            rows = 3,
            cols = 3,
            cells = listOf(
                Cell.Empty, Cell.Wall, Cell.Empty,
                Cell.Empty, Cell.Arrow(Direction.UP), Cell.Empty,
                Cell.Empty, Cell.Empty, Cell.Arrow(Direction.LEFT)
            )
        )

        for ((config, expectedHearts) in cases) {
            assertTrue("${config.tierLabel} should enforce strict mode by default", config.strictDefault)
            assertEquals(expectedHearts, config.maxHearts)

            val level = GeneratedLevel(
                config = config,
                board = blockedBoard,
                optimalTaps = 2,
                parTimeSeconds = 3
            )
            val engine = GameEngine(
                generatedLevel = level,
                strictEnabled = config.strictDefault,
                timedEnabled = false
            )

            assertEquals(expectedHearts, engine.state.heartsRemaining)

            // First (expectedHearts - 1) blocked taps decrement hearts without ending the game
            for (attempt in 1 until expectedHearts) {
                val event = engine.tap(1, 1, attempt * 100L)
                assertTrue(event is EngineEvent.ArrowBlocked)
                val blocked = event as EngineEvent.ArrowBlocked
                assertTrue(blocked.lostHeart)
                assertFalse(blocked.lostGame)
                assertEquals(GamePhase.Playing, engine.state.phase)
                assertEquals(expectedHearts - attempt, engine.state.heartsRemaining)
            }

            // Final blocked tap reaches 0 hearts and triggers Game Over
            val fatalEvent = engine.tap(1, 1, 900L)
            assertTrue(fatalEvent is EngineEvent.ArrowBlocked)
            assertTrue((fatalEvent as EngineEvent.ArrowBlocked).lostGame)
            assertEquals(0, engine.state.heartsRemaining)
            assertEquals(GamePhase.Lost(LossReason.OUT_OF_HEARTS), engine.state.phase)

            // Restarting resets the exact same level board, hearts, and Playing state
            engine.restart(strictEnabled = config.strictDefault, timedEnabled = false)
            assertEquals(GamePhase.Playing, engine.state.phase)
            assertEquals(blockedBoard, engine.state.board)
            assertEquals(expectedHearts, engine.state.heartsRemaining)
            assertEquals(0, engine.state.wrongTaps)
            assertEquals(config.mode, engine.state.config.mode)
        }
    }
}
