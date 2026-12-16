package com.laxmikantsah.arrowescape

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.laxmikantsah.arrowescape.game.LevelConfigFactory
import com.laxmikantsah.arrowescape.game.LevelGenerator
import com.laxmikantsah.arrowescape.game.Solver
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end Robolectric smoke test launching [MainActivity], playing campaign Level 1
 * to completion using the deterministic [Solver] move list, and asserting the Win overlay.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivitySmokeRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchMainActivity_playLevelOne_reachesWinOverlay() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_play_button").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val levelOne = LevelGenerator.generate(LevelConfigFactory.campaign(levelNumber = 1))
        val solution = Solver.solve(levelOne.board)
        assertNotNull("Campaign level 1 must be solvable", solution)

        for (move in solution!!) {
            composeRule.onNodeWithTag("arrow_cell_${move.row}_${move.col}").performClick()
            composeRule.waitForIdle()
        }

        composeRule.onNodeWithTag("win_primary_button").assertIsDisplayed()
    }
}
