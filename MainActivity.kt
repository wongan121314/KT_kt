package com.example.myapp

import android.R.color
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.Gravity
import android.widget.TextView
import com.KT_kt.*

class MainActivity : KtComponentActivity() {

    private var audioUri: Uri? = null

    private fun roundedBackground(
        color: Int,
        radius: Float
    ) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius
    }

    override suspend fun onCreateAsync() {

        val songTitle = ktTextView("No song selected").apply {
            id = stringId("audio_title_txt")
            textSize = 19f
            layWidth = FULL
            layHeight = AUTO
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(20, 28, 20, 28)
        }

        val songSubtitle = ktTextView("Choose an audio file to begin").apply {
            textSize = 13f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
            layWidth = FULL
            layHeight = AUTO
        }

        val selectButton = ktButton("＋   CHOOSE MUSIC").apply {
            id = stringId("select_btn")
            textSize = 14f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            background = roundedBackground(
                Color.rgb(48, 53, 68), 28f
            )
            setPadding(24, 18, 24, 18)

            setOnClickListener {
                ktIntent().apply {
                    pickFile("audio/*")

                    setOnResultListener { result ->
                        result.uri?.let { uri ->
                            audioUri = uri

                            songTitle.text =
                            uri.lastPathSegment ?: "Selected audio"

                            songSubtitle.text = "Ready to play"
                        }
                    }
                }.startForResult()
            }
        }

        val playButton = ktButton("▶   PLAY MUSIC").apply {
            id = stringId("play_btn")
            textSize = 15f
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
            background = roundedBackground(
                Color.rgb(103, 80, 220), 28f
            )
            setPadding(24, 20, 24, 20)

            setOnClickListener {
                val uri = audioUri ?: run {
                    ktToast("Choose an audio file first").show()
                    return@setOnClickListener
                }

                ktIntent(MusicService::class.java) {
                    action = "play"
                    putExtra("audio_uri", uri.toString())
                }.startForegroundService()
            }
        }

        setContentView(
            ktConstraintLayout().apply {
                setBackgroundColor(Color.rgb(17, 19, 28))
                setPadding(24, 40, 24, 24)

                addViews(

                    ktTextView("YOUR MUSIC").apply {
                        id = stringId("player_title")
                        textSize = 25f
                        setTextColor(Color.WHITE)
                        setTypeface(null, Typeface.BOLD)
                        gravity = Gravity.CENTER
                        startToStart = PARENT_ID
                        endToEnd = PARENT_ID
                        topToTop = PARENT_ID
                    },

                    ktTextView("A simple place for your favourite sounds").apply {
                        id = stringId("player_subtitle")
                        textSize = 13f
                        setTextColor(Color.LTGRAY)
                        gravity = Gravity.CENTER
                        startToStart = PARENT_ID
                        endToEnd = PARENT_ID
                        topToBottom = stringId("player_title")
                    },

                    ktConstraintLayout().apply {
                        id = stringId("song_card")

                        layWidth = FULL
                        layHeight = AUTO // This is the important change.

                        setBackground(
                            roundedBackground(
                                Color.rgb(30, 33, 46), 28f
                            )
                        )

                        setPadding(12, 24, 12, 24)

                        addViews(
                            songTitle.apply {
                                startToStart = PARENT_ID
                                endToEnd = PARENT_ID
                                topToTop = PARENT_ID
                            },
                            songSubtitle.apply {
                                id = stringId("song_subtitle")
                                startToStart = PARENT_ID
                                endToEnd = PARENT_ID
                                topToBottom = stringId("audio_title_txt")
                            }
                        )

                        startToStart = PARENT_ID
                        endToEnd = PARENT_ID
                        topToBottom = stringId("player_subtitle")
                    },

                    selectButton.apply {
                        startToStart = PARENT_ID
                        endToEnd = PARENT_ID
                        topToBottom = stringId("song_card")
                    },

                    playButton.apply {
                        startToStart = PARENT_ID
                        endToEnd = PARENT_ID
                        topToBottom = stringId("select_btn")
                    }
                )
            }
        )
    }
}
class MusicService : KtService() {

    private lateinit var mp: KtMediaPlayer
    private lateinit var nt: KtNotification

    override fun onCreate() {
        super.onCreate()

        nt = ktNotification()
        mp = ktMediaPlayer()

        val notificationView = ktColumnRemote().apply {
            setBackgroundColor(Color.BLACK)
            addView(
                ktTextViewRemote("NOW PLAYING").apply {
                    setTextColor(Color.GRAY)
                    setTextSize(11f)
                }
            )
            val notificationView = ktColumnRemote().apply {
                setBackgroundColor(Color.BLACK)

                addView(ktTextViewRemote("Music Player").apply {
                        setTextColor(Color.WHITE)
                        //setTextSize(18f)
                })

                addView(ktTextViewRemote("Your music is playing").apply {
                        setTextColor(Color.GREEN)
                        //setTextSize(13f)
                })

                addView(
                    ktButtonRemote("■  STOP").apply {
                        setTextColor(Color.WHITE)
                        setOnClickListener(
                            ktPendingIntent(
                                ktIntent(MusicService::class.java) {
                                    action = "stop"
                                }
                            )
                        )
                    }
                )
            }

            nt.setCustomView(notificationView)
        }
    }

    override fun onIntent(intent: Intent) {
        when (intent.action) {

            "play" -> {
                val uri = intent.getStringExtra("audio_uri")
                ?: return

                nt.showForeground()

                mp.setFile(Uri.parse(uri))
                mp.isLooping = true
                mp.play()
            }

            "stop" -> {
                try {
                    mp.stop()
                } catch (_: IllegalStateException) {
                    // Player was not ready or was already stopped.
                }

                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }
}
