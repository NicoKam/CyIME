package com.kingzcheung.xime.service

import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.annotation.RequiresApi
import com.kingzcheung.xime.platform.AndroidPlatform

/** Loaded only on API26+: keeps VibrationEffect out of FeedbackManager's method signatures. */
@RequiresApi(26)
internal object HapticEffects {
    fun oneShot(vibrator: Vibrator, duration: Long, amplitude: Int, touch: Boolean) =
        vibrate(vibrator, VibrationEffect.createOneShot(duration, amplitude), touch)

    @RequiresApi(30)
    fun primitive(vibrator: Vibrator, primitive: Int, scale: Float, touch: Boolean) =
        vibrate(vibrator, VibrationEffect.startComposition().addPrimitive(primitive, scale).compose(), touch)

    @RequiresApi(29)
    fun predefined(vibrator: Vibrator, effect: Int, touch: Boolean) =
        vibrate(vibrator, VibrationEffect.createPredefined(effect), touch)

    private fun vibrate(vibrator: Vibrator, effect: VibrationEffect, touch: Boolean) {
        if (touch && AndroidPlatform.touchVibrationUsage) {
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else vibrator.vibrate(effect)
    }
}
