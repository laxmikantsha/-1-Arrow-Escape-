package com.laxmikantsah.arrowescape.ui.components

import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme
import com.laxmikantsah.arrowescape.util.AdMobManager
import com.laxmikantsah.arrowescape.util.AdUnits

private const val TAG = "AdBannerSlot"

/**
 * Reserved 50dp Google AdMob banner slot (AdSize.BANNER) shown at the bottom of
 * Home, Level Select, and Settings screens only. Never rendered on the Game screen.
 * Keeps a fixed 50dp height so layout never jumps; hides ad silently on no-fill/no-network.
 */
@Composable
fun AdBannerSlot(modifier: Modifier = Modifier) {
    val colors = ArrowEscapeTheme.colors
    val isPreviewMode = LocalInspectionMode.current

    if (isPreviewMode) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp)
                .height(50.dp)
                .testTag("ad_banner_slot"),
            shape = RoundedCornerShape(12.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.tileBorder)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.ad_placeholder_label),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
        return
    }

    val context = LocalContext.current
    val isSdkInitialized by AdMobManager.isInitialized.collectAsStateWithLifecycle()
    val adView = remember(context) {
        AdView(context).apply { visibility = View.INVISIBLE }
    }
    var adLoaded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        AdMobManager.initialize(context)
    }

    LaunchedEffect(isSdkInitialized) {
        if (!isSdkInitialized) return@LaunchedEffect
        val adRequest = BannerAdRequest.Builder(
            AdUnits.bannerAdUnitId,
            AdSize.BANNER
        ).build()
        runCatching {
            adView.loadAd(
                adRequest,
                object : AdLoadCallback<BannerAd> {
                    override fun onAdLoaded(ad: BannerAd) {
                        adView.post {
                            adLoaded = true
                            adView.visibility = View.VISIBLE
                        }
                        ad.adEventCallback = object : BannerAdEventCallback {
                            override fun onAdImpression() {
                                Log.d(TAG, "Banner ad recorded an impression.")
                            }

                            override fun onAdClicked() {
                                Log.d(TAG, "Banner ad clicked.")
                            }
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        adView.post {
                            adLoaded = false
                            adView.visibility = View.INVISIBLE
                        }
                        Log.w(TAG, "Banner ad failed to load: $adError")
                    }
                }
            )
        }.onFailure { error ->
            adView.post {
                adLoaded = false
                adView.visibility = View.INVISIBLE
            }
            Log.w(TAG, "Banner ad load threw", error)
        }
    }

    DisposableEffect(adView) {
        onDispose {
            val parentView = adView.parent
            if (parentView is ViewGroup) {
                parentView.removeView(adView)
            }
            runCatching { adView.destroy() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .height(50.dp)
            .testTag("ad_banner_slot"),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { adView },
            update = { view ->
                view.visibility = if (adLoaded) View.VISIBLE else View.INVISIBLE
            },
            modifier = Modifier
                .width(AdSize.BANNER.width.dp)
                .height(AdSize.BANNER.height.dp)
        )
    }
}
