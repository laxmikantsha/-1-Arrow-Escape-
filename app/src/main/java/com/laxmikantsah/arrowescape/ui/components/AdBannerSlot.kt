package com.laxmikantsah.arrowescape.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme

/**
 * Feature flag gating the reserved ad banner container.
 * When false, [AdBannerSlot] occupies zero layout space.
 */
const val SHOW_AD_PLACEHOLDER = false

/**
 * Inert 50dp banner reservation slot for Home, Level Select, and Settings screens.
 * Never rendered on the Game screen.
 */
@Composable
fun AdBannerSlot(modifier: Modifier = Modifier) {
    if (!SHOW_AD_PLACEHOLDER) return

    val colors = ArrowEscapeTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .height(50.dp),
        shape = RoundedCornerShape(12.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.tileBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            /*
             * Future AdMob Integration Point:
             * AndroidView(
             *     factory = { context ->
             *         AdView(context).apply {
             *             setAdSize(AdSize.BANNER)
             *             adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID
             *             loadAd(AdRequest.Builder().build())
             *         }
             *     }
             * )
             */
            Text(
                text = stringResource(R.string.ad_placeholder_label),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
}
