
@file:Suppress("ALL")

package com.KT_kt

import android.app.ActivityManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Debug
import android.os.Process

class KtActivityManager internal constructor(context: Context) {

    private val appContext = context.applicationContext

    private val manager =
    appContext.getSystemService(
        Context.ACTIVITY_SERVICE
    ) as ActivityManager

    // Native manager
    val activityManager: ActivityManager
    get() = manager

    // -------------------------
    // Memory properties
    // -------------------------

    private fun readMemoryInfo(): ActivityManager.MemoryInfo {
        return ActivityManager.MemoryInfo().also {
            manager.getMemoryInfo(it)
        }
    }

    val isLowMemory: Boolean
    get() = readMemoryInfo().lowMemory

    // Available system memory in bytes
    val availableMemory: Long
    get() = readMemoryInfo().availMem

    // Total system memory in bytes
    val totalMemory: Long
    get() = readMemoryInfo().totalMem

    // Memory threshold in bytes
    val threshold: Long
    get() = readMemoryInfo().threshold

    // Whether the application requested android:largeHeap="true"
    val isLargeMemoryClass: Boolean
    get() {
        return try {
            val info = appContext.packageManager.getApplicationInfo(
                appContext.packageName,
                0
            )

            info.flags and ApplicationInfo.FLAG_LARGE_HEAP != 0
        } catch (_: Exception) {
            false
        }
    }

    // -------------------------
    // Memory information
    // -------------------------

    fun getMemoryInfo(): ActivityManager.MemoryInfo {
        return readMemoryInfo()
    }

    // -------------------------
    // Running processes
    // -------------------------

    fun getRunningProcesses():
    List<ActivityManager.RunningAppProcessInfo> {

        return try {
            manager.runningAppProcesses ?: emptyList()
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    // -------------------------
    // Application memory
    // -------------------------

    fun getAppMemoryInfo(): Debug.MemoryInfo? {
        return try {
            manager.getProcessMemoryInfo(
                intArrayOf(Process.myPid())
            ).firstOrNull()
        } catch (_: Exception) {
            null
        }
    }

    // -------------------------
    // Memory classes
    // -------------------------

    fun getMemoryClass(): Int {
        return manager.memoryClass
    }

    fun getLargeMemoryClass(): Int {
        return manager.largeMemoryClass
    }
}

fun Context.ktActivityManager(): KtActivityManager =
KtActivityManager(this)
