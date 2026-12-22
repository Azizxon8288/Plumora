package uz.tayanch.candy.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Short, light vibrations; devices without a vibrator stay silent. */
class AndroidHaptics(context: Context) : Haptics {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }?.takeIf { it.hasVibrator() }

    override fun light() {
        vibrate(predefined = VibrationEffect.EFFECT_TICK, fallbackMillis = LIGHT_MILLIS, fallbackAmplitude = LIGHT_AMPLITUDE)
    }

    override fun success() {
        vibrate(predefined = VibrationEffect.EFFECT_DOUBLE_CLICK, fallbackMillis = SUCCESS_MILLIS, fallbackAmplitude = SUCCESS_AMPLITUDE)
    }

    private fun vibrate(predefined: Int, fallbackMillis: Long, fallbackAmplitude: Int) {
        val device = vibrator ?: return
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> device.vibrate(VibrationEffect.createPredefined(predefined))
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> device.vibrate(VibrationEffect.createOneShot(fallbackMillis, fallbackAmplitude))
            else -> vibrateLegacy(device, fallbackMillis)
        }
    }

    // Android 7 has no VibrationEffect; its plain duration call is the only one there.
    @Suppress("DEPRECATION")
    private fun vibrateLegacy(device: Vibrator, millis: Long) {
        device.vibrate(millis)
    }

    private companion object {
        const val LIGHT_MILLIS = 12L
        const val LIGHT_AMPLITUDE = 60
        const val SUCCESS_MILLIS = 40L
        const val SUCCESS_AMPLITUDE = 120
    }
}
