
@file:Suppress("ALL")

package com.KT_kt

import android.content.Context
import android.media.AudioManager

class KtAudioManager internal constructor(context: Context) {

    private val manager =
    context.applicationContext.getSystemService(
        Context.AUDIO_SERVICE
    ) as AudioManager

    val audioManager: AudioManager
    get() = manager

    // -------------------------
    // Generic stream operations
    // -------------------------

    fun getVolume(stream: Int): Int {
        return manager.getStreamVolume(stream)
    }

    fun getMaxVolume(stream: Int): Int {
        return manager.getStreamMaxVolume(stream)
    }

    fun setVolume(stream: Int, value: Int) {
        manager.setStreamVolume(
            stream,
            value.coerceIn(0, getMaxVolume(stream)),
            0
        )
    }

    fun muteStream(stream: Int) {
        manager.adjustStreamVolume(
            stream,
            AudioManager.ADJUST_MUTE,
            0
        )
    }

    fun unmuteStream(stream: Int) {
        manager.adjustStreamVolume(
            stream,
            AudioManager.ADJUST_UNMUTE,
            0
        )
    }

    fun increaseVolume(stream: Int) {
        manager.adjustStreamVolume(
            stream,
            AudioManager.ADJUST_RAISE,
            0
        )
    }

    fun decreaseVolume(stream: Int) {
        manager.adjustStreamVolume(
            stream,
            AudioManager.ADJUST_LOWER,
            0
        )
    }

    // -------------------------
    // Voice call
    // -------------------------

    fun getVoiceCallVolume() =
    getVolume(AudioManager.STREAM_VOICE_CALL)

    fun setVoiceCallVolume(value: Int) =
    setVolume(AudioManager.STREAM_VOICE_CALL, value)

    fun muteVoiceCall() =
    muteStream(AudioManager.STREAM_VOICE_CALL)

    // -------------------------
    // System
    // -------------------------

    fun getSystemVolume() =
    getVolume(AudioManager.STREAM_SYSTEM)

    fun setSystemVolume(value: Int) =
    setVolume(AudioManager.STREAM_SYSTEM, value)

    fun muteSystem() =
    muteStream(AudioManager.STREAM_SYSTEM)

    // -------------------------
    // Ring
    // -------------------------

    fun getRingVolume() =
    getVolume(AudioManager.STREAM_RING)

    fun setRingVolume(value: Int) =
    setVolume(AudioManager.STREAM_RING, value)

    fun muteRing() =
    muteStream(AudioManager.STREAM_RING)

    // -------------------------
    // Music
    // -------------------------

    fun getMusicVolume() =
    getVolume(AudioManager.STREAM_MUSIC)

    fun setMusicVolume(value: Int) =
    setVolume(AudioManager.STREAM_MUSIC, value)

    fun muteMusic() =
    muteStream(AudioManager.STREAM_MUSIC)

    // -------------------------
    // Alarm
    // -------------------------

    fun getAlarmVolume() =
    getVolume(AudioManager.STREAM_ALARM)

    fun setAlarmVolume(value: Int) =
    setVolume(AudioManager.STREAM_ALARM, value)

    fun muteAlarm() =
    muteStream(AudioManager.STREAM_ALARM)

    // -------------------------
    // Notification
    // -------------------------

    fun getNotificationVolume() =
    getVolume(AudioManager.STREAM_NOTIFICATION)

    fun setNotificationVolume(value: Int) =
    setVolume(AudioManager.STREAM_NOTIFICATION, value)

    fun muteNotification() =
    muteStream(AudioManager.STREAM_NOTIFICATION)

    // -------------------------
    // DTMF
    // -------------------------

    fun getDtmfVolume() =
    getVolume(AudioManager.STREAM_DTMF)

    fun setDtmfVolume(value: Int) =
    setVolume(AudioManager.STREAM_DTMF, value)

    fun muteDtmf() =
    muteStream(AudioManager.STREAM_DTMF)

    // -------------------------
    // Audio state
    // -------------------------

    val isMusicActive: Boolean
    get() = manager.isMusicActive

    val ringerMode: Int
    get() = manager.ringerMode

    val audioMode: Int
    get() = manager.mode

    val isSpeakerphoneOn: Boolean
    get() = manager.isSpeakerphoneOn

    fun setRingerMode(mode: Int) {
        manager.ringerMode = mode
    }

    fun setAudioMode(mode: Int) {
        manager.mode = mode
    }

    companion object {
        const val STREAM_VOICE_CALL = AudioManager.STREAM_VOICE_CALL
        const val STREAM_SYSTEM = AudioManager.STREAM_SYSTEM
        const val STREAM_RING = AudioManager.STREAM_RING
        const val STREAM_MUSIC = AudioManager.STREAM_MUSIC
        const val STREAM_ALARM = AudioManager.STREAM_ALARM
        const val STREAM_NOTIFICATION = AudioManager.STREAM_NOTIFICATION
        const val STREAM_DTMF = AudioManager.STREAM_DTMF

        const val RINGER_NORMAL = AudioManager.RINGER_MODE_NORMAL
        const val RINGER_SILENT = AudioManager.RINGER_MODE_SILENT
        const val RINGER_VIBRATE = AudioManager.RINGER_MODE_VIBRATE

        const val VOLUME_UP = AudioManager.ADJUST_RAISE
        const val VOLUME_DOWN = AudioManager.ADJUST_LOWER
    }
}

fun Context.ktAudioManager(): KtAudioManager =
KtAudioManager(this)
