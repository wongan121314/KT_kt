
package com.example.myapp

import android.graphics.Color
import android.net.Uri
import com.KT_kt.*

private val files = mutableListOf<Uri>()

class MainActivity : KtComponentActivity() {

    override suspend fun onCreateAsync() {

        val server = KtHttpServer()
        server.register(Server())

        ktToast("app started").show()
        setContentView(
            ktConstraintLayout {
                layHeight = FULL
                layWidth = FULL

                addViews(
                    ktTextView("""
                    **Features and concepts used**

                    - `KtComponentActivity`
                    - `suspend onCreateAsync()`
                    - `ktTextView` and `ktButton`
                    - `.uriToFile()`
                    - `ktIntent` and `filePicker`
                    - `KtHttpServer`
                    - `@Http.get` route annotations
                    - `KtHttpResponse` and `KtHttpBinaryResponse`

                    **What the app demonstrates:**
                    - Building an Android UI using your custom Kotlin framework.
                    - Selecting files using the file picker.
                    - Converting Android content URIs into local files.
                    - Creating HTTP endpoints.
                    - Serving selected files through an HTTP server for browser access.
                    """).apply {
                        id = stringId("txt")
                        topToTop = PARENT_ID
                        startToStart = PARENT_ID
                        endToEnd = PARENT_ID

                        setTextColor(Color.CYAN)
                    },
                    ktButton("select audio file and start a local server").apply {
                        id = stringId("btn")
                        topToBottom = stringId("txt")
                        startToStart = PARENT_ID
                        endToEnd = PARENT_ID
                        bottomToBottom = PARENT_ID

                        setOnClickListener {
                            ktIntent {
                                pickFile("audio/*")

                                setOnResultListener { result ->
                                    ktToast(result.uris.count().toString()).show()
                                    files.addAll(result.uris)
                                }
                            }.startForResult()
                            server.start(8000)
                        }
                    }
                )
            }
        )

    }
}

class Server {

    @Http.get("/")
    fun main(): KtHttpResponse {
        return KtHttpResponse(
            body = """
                <h1 style="color:red">Audio Player</h1>
                <hr/>
                <u>Hello again</u>
                <br/><br/>
                    
                <audio controls>
                    <source src="/audio" type="audio/mpeg">
                    Your browser does not support audio.
                </audio>
                <br/>
                <a href="/audio" target="_blank" download>Open audio</a>
            """.trimIndent(),
            contentType = "text/html; charset=utf-8"
        )
    }

    @Http.get("/audio")
    fun audio(): KtHttpBinaryResponse {
        val file = files[0].uriToFile()!!

        return KtHttpBinaryResponse(
            bytes = file.readBytes(),
            contentType = "audio/mpeg",
            fileName = file.name,
            disposition = "inline"
        )
    }
}
