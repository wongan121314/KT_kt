@file:Suppress("ALL")

package com.KT_kt

import android.app.Activity
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.launch

private var onIntentListener: ((Intent) -> Unit)? = null
private var onNewIntentListener: ((Intent) -> Unit)? = null

open class KtActivity : Activity() {

    final override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        KtContext.context = applicationContext

        KtThemeManager.attach(this)

        onIntentListener?.invoke(intent)
        onCreate()
    }
    open fun onCreate() {

        // Override this in subclasses.
    }
    override fun onDestroy() {
        KtThemeManager.detach(this)
        super.onDestroy()
    }
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        KtActivityResultManager.onActivityResult(
            this,
            requestCode,
            resultCode,
            data
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        onIntent(intent)
        onNewIntentListener?.invoke(intent)
    }
    open fun onIntent(intent: Intent) {}

}

open class KtComponentActivity : ComponentActivity() {

    final override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        KtContext.context = applicationContext
        KtThemeManager.attach(this)
        onIntentListener?.invoke(intent)
        onCreate()
        onIntent(intent)

        lifecycleScope.launch {
            onCreateAsync()
        }
    }

    open fun onCreate() {}

    open suspend fun onCreateAsync() {}

    // Called for the initial Intent
    open fun onIntent(intent: Intent) {}

    // Called when an existing Activity receives a new Intent

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        onNewIntent(intent)
    }

    override fun onDestroy() {
        KtThemeManager.detach(this)
        super.onDestroy()
    }

    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        KtActivityResultManager.onActivityResult(
            this,
            requestCode,
            resultCode,
            data
        )
    }
}
/*
* service,start a background or foreground service, and call using intents
*/

open class KtService : Service() {

    open fun onIntent(intent: Intent) {}

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        intent?.let { onIntent(it) }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent): IBinder {
        TODO("Not yet implemented")
    }
}

// open class KtService : Service() {

//     override fun onBind(intent: Intent?): IBinder? = null

//     override fun onStartCommand(
//         intent: Intent?,
//         flags: Int,
//         startId: Int
//     ): Int {

//         return onStartCommand(intent)
//     }

//     open fun onStartCommand(intent: Intent?): Int {
//         return START_NOT_STICKY
//     }

//     override fun onNewIntent(intent: Intent) {
//         super.onNewIntent(intent)
//         onIntent(intent)
//     }
//     open fun onIntent(intent: Intent) {}

// }

//--

object KtActivityResultManager {

    private val callbacks =
    WeakHashMap<Activity, MutableMap<Int, (KtActivityResult) -> Unit>>()

    private val counter = AtomicInteger(1000)

    fun launch(
        activity: Activity,
        intent: Intent,
        callback: (KtActivityResult) -> Unit
    ) {
        val requestCode = counter.getAndIncrement()

        callbacks.getOrPut(activity) { mutableMapOf() }[requestCode] = callback

        try {
            activity.startActivityForResult(intent, requestCode)
        } catch (e: Exception) {

            callbacks[activity]?.remove(requestCode)

            callback(
                KtActivityResult(
                    Activity.RESULT_CANCELED,
                    null
                )
            )
        }
    }

    fun onActivityResult(
        activity: Activity,
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        val callback = callbacks[activity]?.remove(requestCode)
        ?: return

        callback(KtActivityResult(resultCode, data))
    }
}

data class KtActivityResult(
    val resultCode: Int,
    val data: Intent?
) {

    val isSuccess: Boolean
    get() = resultCode == Activity.RESULT_OK

    val isCancelled: Boolean
    get() = resultCode == Activity.RESULT_CANCELED

    val uri: Uri?
    get() = data?.data

    val uris: List<Uri>
    get() {
        val result = mutableListOf<Uri>()

        data?.clipData?.let { clip ->
            for (i in 0 until clip.itemCount) {
                result.add(clip.getItemAt(i).uri)
            }
        }

        if (result.isEmpty()) {
            data?.data?.let { result.add(it) }
        }

        return result
    }

    val intent: Intent?
    get() = data
}

abstract class KtBroadcastReceiver : BroadcastReceiver() {

    final override fun onReceive(
        context: Context,
        intent: Intent
    ) {
        onIntent(context, intent)
    }

    open fun onIntent(context: Context, intent: Intent) {}
}

//---
//-------testing

fun setOnIntentListener(
    listener: (Intent) -> Unit
) {
    onIntentListener = listener
}

fun setOnNewIntentListener(
    listener: (Intent) -> Unit
) {
    onNewIntentListener = listener
}
