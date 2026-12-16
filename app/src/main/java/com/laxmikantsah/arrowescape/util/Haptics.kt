package com.laxmikantsah.arrowescape.util

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType

/**
 * Helper dispatching Compose and Android View haptic feedback while honoring user settings
 * and system haptic availability.
 */
object Haptics {

    fun performTap(enabled: Boolean, view: View, hapticFeedback: HapticFeedback) {
        if (!enabled || !view.isHapticFeedbackEnabled) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun performError(enabled: Boolean, view: View, hapticFeedback: HapticFeedback) {
        if (!enabled || !view.isHapticFeedbackEnabled) return
        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun performWin(enabled: Boolean, view: View) {
        if (!enabled || !view.isHapticFeedbackEnabled) return
        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
    }
}
