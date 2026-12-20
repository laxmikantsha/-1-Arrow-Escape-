package com.laxmikantsah.arrowescape

import com.laxmikantsah.arrowescape.game.DifficultyTier
import com.laxmikantsah.arrowescape.game.GameEngine
import com.laxmikantsah.arrowescape.game.LevelConfigFactory
import com.laxmikantsah.arrowescape.game.LevelGenerator
import com.laxmikantsah.arrowescape.util.AdUnits
import com.laxmikantsah.arrowescape.util.InterstitialFrequencyGate
import com.laxmikantsah.arrowescape.util.RewardedHintCooldown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying Google AdMob production IDs, interstitial frequency capping,
 * rewarded hint 10-minute cooldown, and single-hint reward grant behavior.
 */
class AdFrequencyAndUnitsTest {

    @Test
    fun `interstitial never shows on launch or before 3 completed levels`() {
        val gate = InterstitialFrequencyGate(minLevelsBetweenShows = AdUnits.INTERSTITIAL_MIN_LEVEL_INTERVAL)

        assertFalse(gate.canShow())

        gate.recordLevelCompleted()
        assertFalse(gate.canShow())

        gate.recordLevelCompleted()
        assertFalse(gate.canShow())

        gate.recordLevelCompleted()
        assertTrue(gate.canShow())

        gate.markShown()
        assertEquals(0, gate.currentCount())
        assertFalse(gate.canShow())

        gate.recordLevelCompleted()
        gate.recordLevelCompleted()
        assertFalse(gate.canShow())

        gate.recordLevelCompleted()
        assertTrue(gate.canShow())
    }

    @Test
    fun `rewarded hint enforces 10 minute cooldown after reward is earned`() {
        var fakeNow = 1_000_000L
        val cooldown = RewardedHintCooldown(
            cooldownMs = AdUnits.REWARDED_HINT_COOLDOWN_MS,
            nowMs = { fakeNow }
        )

        assertTrue(cooldown.canOffer())

        cooldown.markRewarded()
        assertFalse(cooldown.canOffer())

        // 9 minutes 59 seconds later: still blocked
        fakeNow += (10L * 60L * 1000L) - 1_000L
        assertFalse(cooldown.canOffer())

        // Exactly 10 minutes later: allowed again
        fakeNow += 1_000L
        assertTrue(cooldown.canOffer())
    }

    @Test
    fun `grantExtraHint adds exactly one hint`() {
        val generated = LevelGenerator.generate(LevelConfigFactory.campaign(1))
        val engine = GameEngine(
            generatedLevel = generated,
            strictEnabled = false,
            timedEnabled = false,
            previousBestTimeSeconds = null
        )
        val initialHints = engine.state.hintsRemaining
        engine.grantExtraHint(1)
        assertEquals(initialHints + 1, engine.state.hintsRemaining)
        assertEquals(DifficultyTier.ROOKIE.hintBudget + 1, engine.state.hintsRemaining)
    }

    @Test
    fun `configured adMob production IDs match specification`() {
        assertEquals("ca-app-pub-3143650357589372~7046938154", AdUnits.APP_ID)
        assertEquals("ca-app-pub-3143650357589372/9403482069", AdUnits.BANNER_HOME_AD_UNIT_ID)
        assertEquals("ca-app-pub-3143650357589372/6095305790", AdUnits.INTERSTITIAL_LEVEL_COMPLETE_AD_UNIT_ID)
        assertEquals("ca-app-pub-3143650357589372/3127874444", AdUnits.REWARDED_FREE_HINT_AD_UNIT_ID)
        assertEquals(3, AdUnits.INTERSTITIAL_MIN_LEVEL_INTERVAL)
        assertEquals(10L * 60L * 1000L, AdUnits.REWARDED_HINT_COOLDOWN_MS)
    }
}
