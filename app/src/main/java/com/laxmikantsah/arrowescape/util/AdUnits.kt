package com.laxmikantsah.arrowescape.util

import com.example.BuildConfig

/**
 * Centralized Google AdMob identifiers and frequency/cooldown rules.
 * Automatically switches to Google's official test ad unit IDs in debug builds
 * so development and QA never generate invalid ad traffic.
 */
object AdUnits {
    const val APP_ID = "ca-app-pub-3143650357589372~7046938154"

    // Production ad unit IDs
    const val BANNER_HOME_AD_UNIT_ID = "ca-app-pub-3143650357589372/9403482069"
    const val INTERSTITIAL_LEVEL_COMPLETE_AD_UNIT_ID = "ca-app-pub-3143650357589372/6095305790"
    const val REWARDED_FREE_HINT_AD_UNIT_ID = "ca-app-pub-3143650357589372/3127874444"

    // Official Google AdMob test ad unit IDs (used automatically in debug builds)
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"

    /** Show an interstitial at most once every 3 completed levels. */
    const val INTERSTITIAL_MIN_LEVEL_INTERVAL = 3

    /** Allow rewarded free hint ads at most once every 10 minutes. */
    const val REWARDED_HINT_COOLDOWN_MS = 10L * 60L * 1000L

    val bannerAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_BANNER_AD_UNIT_ID else BANNER_HOME_AD_UNIT_ID

    val interstitialAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_INTERSTITIAL_AD_UNIT_ID else INTERSTITIAL_LEVEL_COMPLETE_AD_UNIT_ID

    val rewardedAdUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_REWARDED_AD_UNIT_ID else REWARDED_FREE_HINT_AD_UNIT_ID
}
