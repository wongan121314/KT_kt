package com.example.myapp

import com.KT_kt.*
import com.ktcamera.ktCamera

class MainActivity : KtComponentActivity() {

    override suspend fun onCreateAsync() {

        setContentView(ktColumnLayout().apply {
                addView(
                    ktButton("turn on torch").apply {
                        setOnClickListener {
                            ktTorch().turnOn()

                        }
                    }
                )
        })

    }

    override fun onDestroy() {

        super.onDestroy()
    }
}
