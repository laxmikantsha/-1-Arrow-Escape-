package com.laxmikantsah.arrowescape.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.laxmikantsah.arrowescape.ui.theme.ArrowEscapeTheme
import kotlinx.coroutines.delay

/**
 * Displays 3 stars with optional 120ms staggered pop-in animation for win overlays.
 */
@Composable
fun StarRow(
    stars: Int,
    starSize: Dp = 36.dp,
    animated: Boolean = false,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = ArrowEscapeTheme.colors
    val filledCd = stringResource(R.string.cd_star_filled)
    val emptyCd = stringResource(R.string.cd_star_empty)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 1..3) {
            val earned = index <= stars
            val scale = remember(stars, animated) {
                Animatable(if (animated && earned && !reduceMotion) 0f else 1f)
            }
            LaunchedEffect(stars, animated, reduceMotion) {
                if (animated && earned && !reduceMotion) {
                    delay((index - 1) * 120L)
                    scale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                } else {
                    scale.snapTo(1f)
                }
            }

            Icon(
                imageVector = if (earned) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = if (earned) filledCd else emptyCd,
                tint = if (earned) colors.success else colors.textSecondary.copy(alpha = 0.45f),
                modifier = Modifier
                    .size(starSize)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            )
        }
    }
}
