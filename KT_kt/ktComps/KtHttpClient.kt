package com.KT_kt

import io.ktor.client.HttpClient
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header as appendHeader
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.server.routing.method
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.*
import org.json.JSONObject

/**
 * A small asynchronous HTTP client.
 *
 * Example:
 *
 * val request = client.get(
 *     uri = "https://example.com/users",
 *     header = JSONObject().put("Accept", "application/json")
 * )
 *
 * request.setOnResult { result ->
 *     if (result.isSuccessful) {
 *         println(result.body)
 *     } else {
 *         println(result.error?.message ?: result.body)
 *     }
 * }
 */
class KtHttpClient(
    timeout: Long = 30_000L
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val closed = AtomicBoolean(false)

    private val httpClient = HttpClient(CIO) {
        expectSuccess = false

        install(HttpTimeout) {
            requestTimeoutMillis = timeout
            connectTimeoutMillis = timeout
            socketTimeoutMillis = timeout
        }
    }

    /**
     * Sends a GET request.
     * A GET request normally does not need a body, so body defaults to null.
     */
    fun get(
        uri: String,
        header: JSONObject = JSONObject(),
        body: JSONObject? = null
    ): KtHttpCall = send(HttpMethod.Get, uri, header, body)

    fun post(
        uri: String,
        header: JSONObject = JSONObject(),
        body: JSONObject? = null
    ): KtHttpCall = send(HttpMethod.Post, uri, header, body)

    fun put(
        uri: String,
        header: JSONObject = JSONObject(),
        body: JSONObject? = null
    ): KtHttpCall = send(HttpMethod.Put, uri, header, body)

    fun patch(
        uri: String,
        header: JSONObject = JSONObject(),
        body: JSONObject? = null
    ): KtHttpCall = send(HttpMethod.Patch, uri, header, body)

    fun delete(
        uri: String,
        header: JSONObject = JSONObject(),
        body: JSONObject? = null
    ): KtHttpCall = send(HttpMethod.Delete, uri, header, body)

    private fun send(
        method: HttpMethod,
        uri: String,
        header: JSONObject,
        body: JSONObject?
    ): KtHttpCall {
        val call = KtHttpCall()

        if (closed.get()) {
            call.complete(
                KtHttpClientResult(
                    code = 0,
                    body = "",
                    error = KtHttpClientError("KtHttpClient is already closed.")
                )
            )
            return call
        }

        scope.launch {
            val result = try {
                require(uri.isNotBlank()) { "Request URI cannot be empty." }

                val response = httpClient.request(uri) {
                    this.method = method

                    var hasContentType = false

                    header.keys().forEach { name ->
                        val value = header.opt(name)
                        if (value != null && value != JSONObject.NULL) {
                            appendHeader(name, value.toString())
                        }
                        if (name.equals(HttpHeaders.ContentType, ignoreCase = true)) {
                            hasContentType = true
                        }
                    }

                    if (body != null) {
                        if (!hasContentType) {
                            contentType(ContentType.Application.Json)
                        }
                        setBody(body.toString())
                    }
                }

                val responseBody = response.bodyAsText()
                val successful = response.status.value in 200..299

                KtHttpClientResult(
                    code = response.status.value,
                    body = responseBody,
                    error = if (successful) null else KtHttpClientError(
                        message = "HTTP ${response.status.value}: ${response.status.description}"
                    )
                )
            } catch (error: Throwable) {
                KtHttpClientResult(
                    code = 0,
                    body = "",
                    error = KtHttpClientError(
                        error.message ?: error::class.java.simpleName
                    )
                )
            }

            call.complete(result)
        }

        return call
    }

    /**
     * Closes the underlying HTTP client and cancels pending requests.
     * Create a new KtHttpClient if you need to send requests afterwards.
     */
    fun close() {
        if (closed.compareAndSet(false, true)) {
            httpClient.close()
            scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        }
    }
}

/**
 * Holds one asynchronous request. Register a result callback with setOnResult.
 */
class KtHttpCall internal constructor() {
    private val lock = Any()
    private var result: KtHttpClientResult? = null
    private val listeners = mutableListOf<(KtHttpClientResult) -> Unit>()

    /**
     * The callback is always invoked on Android's main/UI thread.
     * If the request has already completed, the callback is still delivered.
     */
    fun setOnResult(listener: (KtHttpClientResult) -> Unit): KtHttpCall {
        val completedResult: KtHttpClientResult?

        synchronized(lock) {
            completedResult = result
            if (completedResult == null) {
                listeners += listener
            }
        }

        if (completedResult != null) {
            deliver(listener, completedResult)
        }

        return this
    }

    internal fun complete(value: KtHttpClientResult) {
        val callbacks: List<(KtHttpClientResult) -> Unit>

        synchronized(lock) {
            if (result != null) return
            result = value
            callbacks = listeners.toList()
            listeners.clear()
        }

        callbacks.forEach { deliver(it, value) }
    }

    private fun deliver(
        listener: (KtHttpClientResult) -> Unit,
        value: KtHttpClientResult
    ) {
        CoroutineScope(SupervisorJob()).launch {
            withContext(Dispatchers.Main) {
                listener(value)
            }
        }
    }
}

/**
 * Result of an HTTP request.
 *
 * code is 0 when the request could not reach an HTTP response
 * (for example, a network or timeout error).
 */
data class KtHttpClientResult(
    val code: Int,
    val body: String,
    val error: KtHttpClientError? = null
) {
    val isSuccessful: Boolean
    get() = code in 200..299 && error == null

    /** Parses the response body as a JSON object. */
    fun json(): JSONObject = JSONObject(body)
}

data class KtHttpClientError(
    val message: String
)
