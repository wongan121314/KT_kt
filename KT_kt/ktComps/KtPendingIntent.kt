
// package com.KT_kt

// import android.app.PendingIntent
// import android.content.Context
// import android.os.Build

// class KtPendingIntent(
//     private val context: Context
// ) {
//     var requestCode: Int = 0

//     var flags: Int =
//     PendingIntent.FLAG_IMMUTABLE or
//     PendingIntent.FLAG_UPDATE_CURRENT

//     fun activity(intent: KtIntent): PendingIntent {
//         return PendingIntent.getActivity(
//             context,
//             requestCode,
//             intent,
//             flags
//         )
//     }

//     fun service(intent: KtIntent): PendingIntent {
//         return PendingIntent.getService(
//             context,
//             requestCode,
//             intent,
//             flags
//         )
//     }

//     fun broadcast(intent: KtIntent): PendingIntent {
//         return PendingIntent.getBroadcast(
//             context,
//             requestCode,
//             intent,
//             flags
//         )
//     }

//     fun foregroundService(intent: KtIntent): PendingIntent {
//         return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
//             PendingIntent.getForegroundService(
//                 context,
//                 requestCode,
//                 intent,
//                 flags
//             )
//         } else {
//             PendingIntent.getService(
//                 context,
//                 requestCode,
//                 intent,
//                 flags
//             )
//         }
//     }
// }

// fun Context.ktPendingIntent() = KtPendingIntent(this)

package com.KT_kt

import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager

fun Context.ktPendingIntent(
    intent: KtIntent,
    requestCode: Int = 0,
    flags: Int =
    PendingIntent.FLAG_IMMUTABLE or
    PendingIntent.FLAG_UPDATE_CURRENT
): PendingIntent {

    val component = intent.component
    ?: error("An explicit Intent target is required")

    val pm = packageManager

    return try {
        pm.getActivityInfo(component, 0)

        PendingIntent.getActivity(this, requestCode, intent, flags)

    } catch (_: PackageManager.NameNotFoundException) {
        try {
            pm.getServiceInfo(component, 0)

            PendingIntent.getService(this, requestCode, intent, flags)

        } catch (_: PackageManager.NameNotFoundException) {
            try {
                pm.getReceiverInfo(component, 0)

                PendingIntent.getBroadcast(this, requestCode, intent, flags)

            } catch (_: PackageManager.NameNotFoundException) {
                error("Target is not a registered Activity, Service or Receiver")
            }
        }
    }
}
