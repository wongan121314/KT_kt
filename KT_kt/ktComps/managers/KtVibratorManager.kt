
@file:Suppress("ALL")

package com.KT_kt

import android.content.Context
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager

class KtVibratorManager internal constructor(context: Context) {

    private val appContext = context.applicationContext

    // Native manager (Android 12+)
    private val manager: VibratorManager?
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        appContext.getSystemService(
            Context.VIBRATOR_MANAGER_SERVICE
        ) as? VibratorManager
    } else null

    // Legacy vibrator (older Android versions)
    private val legacyVibrator: Vibrator?
    get() = appContext.getSystemService(
        Context.VIBRATOR_SERVICE
    ) as? Vibrator

    // -------------------------
    // Properties
    // -------------------------

    val vibrator: Vibrator?
    get() = manager?.defaultVibrator ?: legacyVibrator

    val vibrators: Array<Vibrator>
    get() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val currentManager = manager ?: return emptyArray()
            val result = mutableListOf<Vibrator>()

            for (id in currentManager.vibratorIds) {
                result.add(currentManager.getVibrator(id))
            }

            return result.toTypedArray()
        }

        return listOfNotNull(legacyVibrator).toTypedArray()
    }

    val vibratorIds: IntArray
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        manager?.vibratorIds ?: intArrayOf()
    } else {
        if (hasVibrator) intArrayOf(0) else intArrayOf()
    }

    val hasVibrator: Boolean
    get() = vibrator?.hasVibrator() == true

    val hasAmplitudeControl: Boolean
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator?.hasAmplitudeControl() == true
    } else false

    // -------------------------
    // Methods
    // -------------------------

    // Cancel vibration on the default vibrator
    fun cancel() {
        vibrator?.cancel()
    }

    // Cancel vibration on all managed vibrators
    fun cancelAll() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            manager?.cancel()
        } else {
            legacyVibrator?.cancel()
        }
    }
}

// -------------------------
// Factory
// -------------------------

fun Context.ktVibratorManager(): KtVibratorManager =
KtVibratorManager(this)
