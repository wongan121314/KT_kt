
@file:Suppress("ALL")

package com.KT_kt

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri

class KtClipboardManager internal constructor(context: Context) {

    private val manager =
    context.getSystemService(
        Context.CLIPBOARD_SERVICE
    ) as ClipboardManager

    // Native clipboard manager
    val clipboardManager: ClipboardManager
    get() = manager

    // -------------------------
    // Properties
    // -------------------------

    val text: String?
    get() = paste()

    val hasContent: Boolean
    get() = manager.hasPrimaryClip()

    val primaryClip: ClipData?
    get() = manager.primaryClip

    // -------------------------
    // Copy text
    // -------------------------

    fun copy(text: String) {
        manager.setPrimaryClip(
            ClipData.newPlainText("text", text)
        )
    }

    // -------------------------
    // Paste text
    // -------------------------

    fun paste(): String? {
        return try {
            manager.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(null)
            ?.toString()
        } catch (_: Exception) {
            null
        }
    }

    // -------------------------
    // Copy URI
    // -------------------------

    fun copyUri(uri: Uri) {
        manager.setPrimaryClip(
            ClipData.newUri(
                null,
                "uri",
                uri
            )
        )
    }

    // -------------------------
    // Copy HTML
    // -------------------------

    fun copyHtml(html: String) {
        manager.setPrimaryClip(
            ClipData.newHtmlText(
                "html",
                html,
                html
            )
        )
    }

    // -------------------------
    // Clear clipboard
    // -------------------------

    fun clear() {
        manager.clearPrimaryClip()
    }

    // -------------------------
    // Clipboard listeners
    // -------------------------

    private var clipboardListener:
    ClipboardManager.OnPrimaryClipChangedListener? = null

    fun addListener(block: () -> Unit) {
        removeListener()

        clipboardListener =
        ClipboardManager.OnPrimaryClipChangedListener {
            block()
        }

        manager.addPrimaryClipChangedListener(
            clipboardListener!!
        )
    }

    fun removeListener() {
        clipboardListener?.let {
            manager.removePrimaryClipChangedListener(it)
        }

        clipboardListener = null
    }
}

fun Context.ktClipboardManager(): KtClipboardManager =
KtClipboardManager(this)
