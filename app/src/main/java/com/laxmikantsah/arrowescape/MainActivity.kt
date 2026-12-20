package com.laxmikantsah.arrowescape

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ViewModelProvider
import com.laxmikantsah.arrowescape.navigation.AppNav
import com.laxmikantsah.arrowescape.navigation.ArrowEscapeViewModel
import com.laxmikantsah.arrowescape.util.AdMobManager

/**
 * Single Activity hosting Arrow Escape edge-to-edge Jetpack Compose UI,
 * Jetpack SplashScreen integration, predictive back support, and WindowSizeClass calculation.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: ArrowEscapeViewModel by lazy {
        ViewModelProvider(this)[ArrowEscapeViewModel::class.java]
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        AdMobManager.initialize(applicationContext)

        splashScreen.setKeepOnScreenCondition { !viewModel.isReady.value }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashViewProvider ->
                splashViewProvider.view.animate()
                    .alpha(0f)
                    .setDuration(180L)
                    .withEndAction { splashViewProvider.remove() }
                    .start()
            }
        }

        enableEdgeToEdge()
        setContent {
            val windowSizeClass = calculateWindowSizeClass(this)
            AppNav(
                viewModel = viewModel,
                windowSizeClass = windowSizeClass
            )
        }
    }
}
