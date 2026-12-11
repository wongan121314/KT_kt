
package com.KT_kt

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.os.Build
import android.widget.RemoteViews

@Suppress("DEPRECATION")
class KtNotification(
    private val context: Context
) {

    private var channelId = "kt_general"
    private var channelName = "General Notifications"
    private var channelImportance = NotificationManager.IMPORTANCE_DEFAULT
    private var contentIntent: PendingIntent? = null
    private var title = "Notification"
    private var message = ""

    private var smallIcon = android.R.drawable.ic_dialog_info

    private var notificationId = 100
    private var autoCancel = true
    private var ongoing = false

    private var progressMax = 0
    private var progressValue = 0
    private var indeterminate = false

    private var bigText: String? = null

    private var customView: RemoteViews? = null
    private var extraCustomView: RemoteViews? = null

    var isHeadsUp: Boolean = false
    var isForeground: Boolean = false

    fun setOnClickListener(intent: PendingIntent) {
        contentIntent = intent
    }
    // ---------------------------------
    // CUSTOM VIEWS
    // ---------------------------------

    fun setCustomView(view: KtRemoteView) = apply {
        customView = view.build()
    }

    fun setCustomView(view: RemoteViews) = apply {
        customView = view
    }

    fun setExtraCustomView(view: KtRemoteView) = apply {
        extraCustomView = view.build()
    }

    fun setExtraCustomView(view: RemoteViews) = apply {
        extraCustomView = view
    }

    // ---------------------------------
    // PROPERTIES
    // ---------------------------------

    fun setHeadsUp(value: Boolean) = apply {
        isHeadsUp = value
    }

    fun setForeground(value: Boolean) = apply {
        isForeground = value
    }

    fun setTitle(value: String) = apply {
        title = value
    }

    fun setMessage(value: String) = apply {
        message = value
    }

    fun setIcon(value: Int) = apply {
        smallIcon = value
    }

    fun setId(value: Int) = apply {
        notificationId = value
    }

    fun setChannel(
        id: String,
        name: String,
        importance: Int = NotificationManager.IMPORTANCE_DEFAULT
    ) = apply {
        channelId = id
        channelName = name
        channelImportance = importance
    }

    fun setAutoCancel(value: Boolean) = apply {
        autoCancel = value
    }

    fun setOngoing(value: Boolean) = apply {
        ongoing = value
    }

    fun setBigText(value: String) = apply {
        bigText = value
    }

    fun setProgress(
        max: Int,
        progress: Int,
        indeterminate: Boolean = false
    ) = apply {
        progressMax = max
        progressValue = progress
        this.indeterminate = indeterminate
    }

    // ---------------------------------
    // BUILD NOTIFICATION
    // ---------------------------------

    fun build(): Notification {

        createChannel()

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, channelId)
        } else {
            Notification.Builder(context)
        }

        // Heads-up priority for Android versions below O
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            builder.setPriority(
                if (isHeadsUp) Notification.PRIORITY_HIGH
                else Notification.PRIORITY_DEFAULT
            )
        }

        builder
        .setContentTitle(title)
        .setContentText(message)
        .setSmallIcon(smallIcon)
        .setAutoCancel(if (isForeground) false else autoCancel)
        .setOngoing(if (isForeground) true else ongoing)

        // Notification category
        if (isForeground) {
            builder.setCategory(Notification.CATEGORY_SERVICE)
        }

        // Progress
        if (progressMax > 0 || indeterminate) {
            builder.setProgress(
                progressMax,
                progressValue,
                indeterminate
            )
        }

        // Custom views
        if (customView != null) {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                builder.setCustomContentView(customView)
            } else {
                builder.setContent(customView)
            }

            // Expanded custom layout
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                extraCustomView?.let {
                    builder.setCustomBigContentView(it)
                }
            }

        } else {

            // Default Android notification layout
            bigText?.let {
                builder.setStyle(
                    Notification.BigTextStyle().bigText(it)
                )
            }
        }
        contentIntent?.let {
            builder.setContentIntent(it)
        }
        return builder.build()
    }

    // ---------------------------------
    // CHANNEL
    // ---------------------------------

    private fun createChannel() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val importance = if (isHeadsUp) {
                NotificationManager.IMPORTANCE_HIGH
            } else {
                channelImportance
            }

            val channel = NotificationChannel(
                channelId,
                channelName,
                importance
            )

            val manager = context.getSystemService(
                NotificationManager::class.java
            )

            manager.createNotificationChannel(channel)
        }
    }

    // ---------------------------------
    // SHOW
    // ---------------------------------

    fun show(): KtNotification {

        val notification = build()

        if (isForeground) {

            val service = context as? Service
            ?: throw IllegalStateException(
                "isForeground = true must be used with a Service context"
            )

            service.startForeground(
                notificationId,
                notification
            )

        } else {

            val manager = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as NotificationManager

            manager.notify(
                notificationId,
                notification
            )
        }

        return this
    }

    // ---------------------------------
    // CANCEL
    // ---------------------------------

    fun cancel(): KtNotification {

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        manager.cancel(notificationId)

        return this
    }
}

// ---------------------------------
// CONTEXT EXTENSION
// ---------------------------------

fun Context.ktNotificationManager(
    block: KtNotification.() -> Unit = {}
): KtNotification {
    return KtNotification(this).apply(block)
}
