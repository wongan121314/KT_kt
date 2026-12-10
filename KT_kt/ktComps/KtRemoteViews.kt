
package com.KT_kt

import android.R
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.RemoteViews
import androidx.annotation.RequiresApi

class KtRemoteView internal constructor(
    private val remote: RemoteViews,
    private val containerId: Int? = null,
    private val textViewId: Int? = null,
    private val imageViewId: Int? = null,
    private val progressBarId: Int? = null
) {
    private fun requireViewId(): Int =
    containerId
    ?: textViewId
    ?: imageViewId
    ?: progressBarId
    ?: error("This RemoteView has no target view")

    // Add another remote view
    fun addView(view: KtRemoteView) = apply {
        val id = containerId
        ?: error("This RemoteView cannot contain children")

        remote.addView(id, view.remote)
    }

    // Remove all child views
    fun removeAllViews() = apply {
        val id = containerId
        ?: error("This RemoteView cannot contain children")

        remote.removeAllViews(id)
    }

    // Change text
    fun setText(value: String) = apply {
        val id = textViewId
        ?: error("This RemoteView does not contain a text widget")

        remote.setTextViewText(id, value)
    }

    // Change text color
    fun setTextColor(color: Int) = apply {
        val id = textViewId
        ?: error("This RemoteView does not contain a text widget")

        remote.setTextColor(id, color)
    }

    // Change text size
    fun setTextSize(size: Float) = apply {
        val id = textViewId
        ?: error("This RemoteView does not contain a text widget")

        remote.setTextViewTextSize(
            id,
            android.util.TypedValue.COMPLEX_UNIT_SP,
            size
        )
    }

    fun setBackgroundResource(resourceId: Int) = apply {
        val id = containerId
        ?: error("This RemoteView cannot contain children")

        remote.setInt(id, "setBackgroundResource", resourceId)
    }

    fun setPadding(
        left: Int,
        top: Int,
        right: Int,
        bottom: Int
    ) = apply {
        val id = containerId
        ?: error("This RemoteView cannot contain children")

        remote.setViewPadding(id, left, top, right, bottom)
    }

    @RequiresApi(31)
    fun setMargin(
        left: Int = 0,
        top: Int = 0,
        right: Int = 0,
        bottom: Int = 0
    ) = apply {
        val id = containerId
        ?: textViewId
        ?: imageViewId
        ?: progressBarId
        ?: error("No target view")

        remote.setViewLayoutMargin(
            id,
            RemoteViews.MARGIN_LEFT,
            left.toFloat(),
            android.util.TypedValue.COMPLEX_UNIT_DIP
        )
        remote.setViewLayoutMargin(
            id,
            RemoteViews.MARGIN_TOP,
            top.toFloat(),
            android.util.TypedValue.COMPLEX_UNIT_DIP
        )
        remote.setViewLayoutMargin(
            id,
            RemoteViews.MARGIN_RIGHT,
            right.toFloat(),
            android.util.TypedValue.COMPLEX_UNIT_DIP
        )
        remote.setViewLayoutMargin(
            id,
            RemoteViews.MARGIN_BOTTOM,
            bottom.toFloat(),
            android.util.TypedValue.COMPLEX_UNIT_DIP
        )
    }
    // Change background color
    fun setBackgroundColor(color: Int) = apply {
        val id = containerId
        ?: textViewId
        ?: imageViewId
        ?: progressBarId
        ?: error("This RemoteView has no target view")

        remote.setInt(id, "setBackgroundColor", color)
    }

    @RequiresApi(31)
    fun setWidth(width: Int) = apply {
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "setWidth() requires Android 12 or later"
        }

        val unit = if (
            width == ViewGroup.LayoutParams.MATCH_PARENT ||
            width == ViewGroup.LayoutParams.WRAP_CONTENT
        ) TypedValue.COMPLEX_UNIT_PX
        else TypedValue.COMPLEX_UNIT_DIP

        remote.setViewLayoutWidth(
            requireViewId(),
            width.toFloat(),
            unit
        )
    }

    // -------------------------------
    // HEIGHT (Android 12+)
    // -------------------------------

    @RequiresApi(31)
    fun setHeight(height: Int) = apply {
        check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            "setHeight() requires Android 12 or later"
        }

        val unit = if (
            height == ViewGroup.LayoutParams.MATCH_PARENT ||
            height == ViewGroup.LayoutParams.WRAP_CONTENT
        ) TypedValue.COMPLEX_UNIT_PX
        else TypedValue.COMPLEX_UNIT_DIP

        remote.setViewLayoutHeight(
            requireViewId(),
            height.toFloat(),
            unit
        )
    }

    // -------------------------------
    // VISIBILITY
    // -------------------------------

    fun setVisibility(visibility: Int) = apply {
        remote.setViewVisibility(requireViewId(), visibility)
    }

    fun show() = setVisibility(View.VISIBLE)

    fun hide() = setVisibility(View.GONE)

    fun invisible() = setVisibility(View.INVISIBLE)

    //Handle clicks
    fun setOnClickListener(pendingIntent: PendingIntent) = apply {
        val id = textViewId ?: imageViewId
        ?: error("This RemoteView has no clickable widget")

        remote.setOnClickPendingIntent(id, pendingIntent)
    }

    // fun KtRemoteView.setOnClickListener(
    //     pendingIntent: PendingIntent
    // ) = apply {
    //     val id = textViewId
    //     ?: imageViewId
    //     ?: error("No clickable view found")

    //     remote.setOnClickPendingIntent(id, pendingIntent)
    // }
    // Set image using a drawable resource
    fun setImageResource(resourceId: Int) = apply {
        val id = imageViewId
        ?: error("This RemoteView does not contain an ImageView")

        remote.setImageViewResource(id, resourceId)
    }

    // Set image using a URI
    fun setImageUri(uri: Uri) = apply {
        val id = imageViewId
        ?: error("This RemoteView does not contain an ImageView")

        remote.setImageViewUri(id, uri)
    }

    // Set image using a Bitmap
    fun setImageBitmap(bitmap: Bitmap) = apply {
        val id = imageViewId
        ?: error("This RemoteView does not contain an ImageView")

        remote.setImageViewBitmap(id, bitmap)
    }

    // Set progress
    fun setProgress(
        max: Int,
        progress: Int,
        indeterminate: Boolean = false
    ) = apply {
        val id = progressBarId
        ?: error("This RemoteView does not contain a ProgressBar")

        remote.setProgressBar(
            id,
            max,
            progress,
            indeterminate
        )
    }

    // Get native RemoteViews
    fun build(): RemoteViews = remote
}

fun Context.ktTextViewRemote(
    text: String = ""
): KtRemoteView {

    val remote = RemoteViews(
        packageName,
        com.example.myapp.R.layout.kt_remote_text
    )

    remote.setTextViewText(
        com.example.myapp.R.id.kt_remote_text,
        text
    )

    return KtRemoteView(
        remote,
        textViewId = com.example.myapp.R.id.kt_remote_text
    )
}

fun Context.ktButtonRemote(
    text: String = "Button"
): KtRemoteView {

    val remote = RemoteViews(
        packageName,
        com.example.myapp.R.layout.kt_remote_button
    )

    remote.setTextViewText(
        com.example.myapp.R.id.kt_remote_button_text,
        text
    )

    return KtRemoteView(
        remote,
        textViewId = com.example.myapp.R.id.kt_remote_button_text
    )
}

fun Context.ktColumnRemote(): KtRemoteView {

    val remote = RemoteViews(
        packageName,
        com.example.myapp.R.layout.kt_remote_column
    )

    return KtRemoteView(
        remote,
        containerId = com.example.myapp.R.id.kt_remote_container
    )
}

fun Context.ktRowRemote(): KtRemoteView {

    val remote = RemoteViews(
        packageName,
        com.example.myapp.R.layout.kt_remote_row
    )

    return KtRemoteView(
        remote,
        containerId = com.example.myapp.R.id.kt_remote_container
    )
}

// Generic layout: defaults to a column
fun Context.ktLayoutRemote(): KtRemoteView {
    return ktColumnRemote()
}

fun Context.ktImageViewRemote(
    imageResource: Int? = null
): KtRemoteView {

    val remote = RemoteViews(
        packageName,
        com.example.myapp.R.layout.kt_remote_image
    )

    imageResource?.let {
        remote.setImageViewResource(
            com.example.myapp.R.id.kt_remote_image,
            it
        )
    }

    return KtRemoteView(
        remote,
        imageViewId = com.example.myapp.R.id.kt_remote_image
    )
}

fun Context.ktProgressBarRemote(): KtRemoteView {

    val remote = RemoteViews(
        packageName,
        com.example.myapp.R.layout.kt_remote_progress
    )

    return KtRemoteView(
        remote,
        progressBarId = com.example.myapp.R.id.kt_remote_progress
    )
}

fun Context.ktImageButtonRemote(
    imageResource: Int? = null
): KtRemoteView {

    val remote = RemoteViews(
        packageName,
        com.example.myapp.R.layout.kt_remote_image_button
    )

    imageResource?.let {
        remote.setImageViewResource(
            com.example.myapp.R.id.kt_remote_image_button,
            it
        )
    }

    return KtRemoteView(
        remote,
        imageViewId = com.example.myapp.R.id.kt_remote_image_button
    )
}
