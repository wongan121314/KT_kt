package com.KT_kt

import io.ktor.http.*
import io.ktor.http.parameters
import io.ktor.server.application.*
import io.ktor.server.cio.*
import io.ktor.server.engine.*
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.reflect.KClass
import kotlin.reflect.KFunction
import kotlin.reflect.KParameter
import kotlin.reflect.full.callSuspendBy
import kotlin.reflect.full.findAnnotation
import kotlin.reflect.full.findAnnotations
import kotlin.reflect.full.memberFunctions
import kotlin.reflect.jvm.isAccessible
import org.json.JSONArray
import org.json.JSONObject

/**
 * Annotation-driven HTTP server.
 *
 * Parameter binding:
 *  - @Http.Path("id") reads a named URL path parameter.
 *  - @Http.Query("name") reads a named URL query parameter.
 *  - @Http.Body("name") reads one named field from a JSON object.
 *  - @Http.Body with no name binds the complete body as String or JSONObject.
 *  - KtHttpRequest can be injected into any handler parameter.
 *
 * For backward compatibility, unannotated parameters are still resolved
 * by their Kotlin parameter name from path/query. On POST/PUT, the final
 * unannotated value parameter can still receive a non-empty String/JSONObject
 * body, as in the earlier version.
 *
 * Handler return values become HTTP responses:
 *  - String / primitive / other values -> text response
 *  - JSONObject / JSONArray -> JSON response
 *  - KtHttpResponse -> custom status, headers and content type
 *  - Unit / null -> 204 No Content
 */
object Http {
    @Target(AnnotationTarget.FUNCTION)
    @Retention(AnnotationRetention.RUNTIME)
    @Repeatable
    annotation class get(vararg val paths: String)

    @Target(AnnotationTarget.FUNCTION)
    @Retention(AnnotationRetention.RUNTIME)
    @Repeatable
    annotation class post(vararg val paths: String)

    @Target(AnnotationTarget.FUNCTION)
    @Retention(AnnotationRetention.RUNTIME)
    @Repeatable
    annotation class put(vararg val paths: String)

    @Target(AnnotationTarget.FUNCTION)
    @Retention(AnnotationRetention.RUNTIME)
    @Repeatable
    annotation class patch(vararg val paths: String)

    @Target(AnnotationTarget.FUNCTION)
    @Retention(AnnotationRetention.RUNTIME)
    @Repeatable
    annotation class delete(vararg val paths: String)

    @Target(AnnotationTarget.VALUE_PARAMETER)
    @Retention(AnnotationRetention.RUNTIME)
    annotation class Path(val name: String)

    @Target(AnnotationTarget.VALUE_PARAMETER)
    @Retention(AnnotationRetention.RUNTIME)
    annotation class Query(val name: String)

    /**
     * Use @Http.Body("name") for one JSON field.
     * Use @Http.Body for the complete request body.
     */
    @Target(AnnotationTarget.VALUE_PARAMETER)
    @Retention(AnnotationRetention.RUNTIME)
    annotation class Body(val name: String = "")
}

data class KtHttpRequest(
    val method: String,
    val path: String,
    val pathParams: Map<String, String>,
    val queryParams: Map<String, String>,
    val headers: Map<String, String>,
    val body: String
) {
    fun param(name: String): String? = pathParams[name]
    fun query(name: String): String? = queryParams[name]
    fun header(name: String): String? = headers[name]
    fun text(): String = body
    fun json(): JSONObject = JSONObject(body)
}

data class KtHttpResponse(
    val body: String,
    val status: Int = 200,
    val contentType: String = "text/plain; charset=utf-8",
    val headers: Map<String, String> = emptyMap()
)

data class KtHttpBinaryResponse(
    val bytes: ByteArray,
    val contentType: String,
    val fileName: String,
    val disposition: String = "inline",
    val status: Int = 200
)
class KtHttpServer {
    private data class RouteEntry(
        val method: HttpMethod,
        val path: String,
        val controller: Any,
        val function: KFunction<*>
    )

    private object Missing

    private val routes = mutableListOf<RouteEntry>()
    private val running = AtomicBoolean(false)
    private var engine: EmbeddedServer<*, *>? = null

    @Synchronized
    fun register(controller: Any): KtHttpServer {
        check(!running.get()) { "Stop the server before registering controllers." }

        controller::class.memberFunctions.forEach { function ->
            val registrations = buildList {
                function.findAnnotations<Http.get>().forEach { annotation ->
                    annotation.paths.forEach { add(HttpMethod.Get to normalizePath(it)) }
                }
                function.findAnnotations<Http.post>().forEach { annotation ->
                    annotation.paths.forEach { add(HttpMethod.Post to normalizePath(it)) }
                }
                function.findAnnotations<Http.put>().forEach { annotation ->
                    annotation.paths.forEach { add(HttpMethod.Put to normalizePath(it)) }
                }
                function.findAnnotations<Http.patch>().forEach { annotation ->
                    annotation.paths.forEach { add(HttpMethod.Patch to normalizePath(it)) }
                }
                function.findAnnotations<Http.delete>().forEach { annotation ->
                    annotation.paths.forEach { add(HttpMethod.Delete to normalizePath(it)) }
                }
            }

            if (registrations.isEmpty()) return@forEach
            function.isAccessible = true

            registrations.forEach { (method, path) ->
                require(routes.none { it.method == method && it.path == path }) {
                    "Duplicate route: ${method.value} $path"
                }
                routes += RouteEntry(method, path, controller, function)
            }
        }
        return this
    }

    @Synchronized
    fun start(port: Int = 8080, host: String = "0.0.0.0"): KtHttpServer {
        if (!running.compareAndSet(false, true)) return this

        try {
            val snapshot = routes.toList()
            val server = embeddedServer(CIO, host = host, port = port) {
                routing {
                    snapshot.forEach { entry ->
                        route(entry.path) {
                            method(entry.method) {
                                handle { execute(entry, call) }
                            }
                        }
                    }
                }
            }
            engine = server
            server.start(wait = false)
        } catch (error: Throwable) {
            running.set(false)
            engine = null
            throw error
        }
        return this
    }

    private suspend fun execute(entry: RouteEntry, call: ApplicationCall) {
        try {
            val pathNames = Regex("""\{([A-Za-z_][A-Za-z0-9_]*)\}""")
            .findAll(entry.path)
            .map { it.groupValues[1] }
            .toList()

            val pathParams = pathNames.associateWith { name ->
                call.parameters[name]
                ?: throw BadRequestException("Missing path parameter: $name")
            }

            val queryParams = call.request.queryParameters.names().associateWith { name ->
                call.request.queryParameters[name].orEmpty()
            }
            val headers = call.request.headers.entries().associate { header ->
                header.key.lowercase() to header.value.first()
            }
            val rawBody = call.receiveText()

            val request = KtHttpRequest(
                method = call.request.httpMethod.value,
                path = call.request.path(),
                pathParams = pathParams,
                queryParams = queryParams,
                headers = headers,
                body = rawBody
            )

            // Parse a JSON object only when a named/whole-object body binding is requested.
            val bodyJson by lazy {
                if (rawBody.isBlank()) {
                    throw BadRequestException("Request body is empty.")
                }
                try {
                    JSONObject(rawBody)
                } catch (_: Exception) {
                    throw BadRequestException("Request body is not a valid JSON object.")
                }
            }

            val args = mutableMapOf<KParameter, Any?>()
            val valueParameters = entry.function.parameters.filter {
                it.kind == KParameter.Kind.VALUE
            }

            val bodyIsSupportedMethod =
            entry.method == HttpMethod.Post ||
            entry.method == HttpMethod.Put ||
            entry.method == HttpMethod.Patch

            // Legacy convention: if no explicit @Http.Body is present, the last
            // POST/PUT value parameter receives the whole body.
            val hasExplicitBodyBinding = valueParameters.any {
                it.findAnnotation<Http.Body>() != null
            }
            val legacyBodyParameter = if (
                bodyIsSupportedMethod &&
                !hasExplicitBodyBinding &&
                rawBody.isNotBlank() &&
                valueParameters.isNotEmpty()
            ) valueParameters.last() else null

            entry.function.parameters.forEach { parameter ->
                when (parameter.kind) {
                    KParameter.Kind.INSTANCE -> args[parameter] = entry.controller

                    KParameter.Kind.VALUE -> {
                        val pathBinding = parameter.findAnnotation<Http.Path>()
                        val queryBinding = parameter.findAnnotation<Http.Query>()
                        val bodyBinding = parameter.findAnnotation<Http.Body>()

                        val bindingCount = listOf(pathBinding, queryBinding, bodyBinding)
                        .count { it != null }

                        if (bindingCount > 1) {
                            throw BadRequestException(
                                "Parameter has more than one binding annotation."
                            )
                        }

                        val value: Any? = when {
                            parameter.type.classifier == KtHttpRequest::class -> request

                            pathBinding != null -> {
                                val raw = request.param(pathBinding.name)
                                ?: throw BadRequestException(
                                    "Missing path parameter: ${pathBinding.name}"
                                )
                                convert(raw, parameter.type.classifier as? KClass<*>)
                            }

                            queryBinding != null -> {
                                val raw = request.query(queryBinding.name)
                                if (raw == null) Missing
                                else convert(raw, parameter.type.classifier as? KClass<*>)
                            }

                            bodyBinding != null -> {
                                if (bodyBinding.name.isBlank()) {
                                    parseBody(rawBody, parameter.type.classifier as? KClass<*>)
                                } else {
                                    val json = bodyJson
                                    if (!json.has(bodyBinding.name)) {
                                        Missing
                                    } else {
                                        val jsonValue = json.get(bodyBinding.name)
                                        convertJsonValue(
                                            jsonValue,
                                            parameter.type.classifier as? KClass<*>,
                                            parameter.type.isMarkedNullable,
                                            bodyBinding.name
                                        )
                                    }
                                }
                            }

                            parameter == legacyBodyParameter ->
                            parseBody(rawBody, parameter.type.classifier as? KClass<*>)

                            else -> resolveNamedParameter(parameter, request)
                        }

                        when {
                            value !== Missing -> args[parameter] = value
                            parameter.isOptional -> Unit
                            parameter.type.isMarkedNullable -> args[parameter] = null
                            else -> {
                                val sourceHint = when {
                                    pathBinding != null -> "URL path"
                                    queryBinding != null -> "query string"
                                    bodyBinding != null -> "JSON body"
                                    else -> "path/query, or add @Http.Path, @Http.Query, or @Http.Body"
                                }
                                throw BadRequestException(
                                    "Cannot resolve parameter '${parameter.name}'. " +
                                    "Expected a value from the $sourceHint."
                                )
                            }
                        }
                    }

                    else -> Unit
                }
            }

            val result = if (entry.function.isSuspend) {
                entry.function.callSuspendBy(args)
            } else {
                entry.function.callBy(args)
            }

            sendResult(call, result)
        } catch (error: BadRequestException) {
            if (!call.response.isCommitted) {
                call.respondText(
                    JSONObject().put("error", error.message ?: "Bad request").toString(),
                    ContentType.Application.Json,
                    HttpStatusCode.BadRequest
                )
            }
        } catch (error: Throwable) {
            if (!call.response.isCommitted) {
                val message = error.cause?.message ?: error.message ?: "Internal server error"
                call.respondText(
                    JSONObject().put("error", message).toString(),
                    ContentType.Application.Json,
                    HttpStatusCode.InternalServerError
                )
            }
        }
    }

    private fun resolveNamedParameter(
        parameter: KParameter,
        request: KtHttpRequest
    ): Any? {
        val name = parameter.name ?: return Missing
        val raw = request.param(name) ?: request.query(name) ?: return Missing
        val type = parameter.type.classifier as? KClass<*> ?: return Missing
        return convert(raw, type)
    }

    private fun parseBody(rawBody: String, type: KClass<*>?): Any {
        if (rawBody.isBlank()) throw BadRequestException("Request body is empty.")

        return when (type) {
            String::class -> rawBody
            JSONObject::class -> try {
                JSONObject(rawBody)
            } catch (_: Exception) {
                throw BadRequestException("Request body is not valid JSON.")
            }
            JSONArray::class -> try {
                JSONArray(rawBody)
            } catch (_: Exception) {
                throw BadRequestException("Request body is not a valid JSON array.")
            }
            else -> throw BadRequestException(
                "Unsupported body parameter type '${type?.qualifiedName}'. " +
                "Use String, JSONObject, or JSONArray."
            )
        }
    }

    private fun convertJsonValue(
        value: Any,
        type: KClass<*>?,
        nullable: Boolean,
        fieldName: String
    ): Any? {
        if (value == JSONObject.NULL) {
            if (nullable) return null
            throw BadRequestException("JSON field '$fieldName' cannot be null.")
        }

        return when (type) {
            String::class -> when (value) {
                is String -> value
                is Number, is Boolean -> value.toString()
                else -> throw BadRequestException(
                    "JSON field '$fieldName' must be a string."
                )
            }

            Int::class -> (value as? Number)?.toInt()
            ?: value.toString().toIntOrNull()
            ?: throw BadRequestException("JSON field '$fieldName' must be an Int.")

            Long::class -> (value as? Number)?.toLong()
            ?: value.toString().toLongOrNull()
            ?: throw BadRequestException("JSON field '$fieldName' must be a Long.")

            Double::class -> (value as? Number)?.toDouble()
            ?: value.toString().toDoubleOrNull()
            ?: throw BadRequestException("JSON field '$fieldName' must be a Double.")

            Float::class -> (value as? Number)?.toFloat()
            ?: value.toString().toFloatOrNull()
            ?: throw BadRequestException("JSON field '$fieldName' must be a Float.")

            Boolean::class -> when (value) {
                is Boolean -> value
                is String -> value.toBooleanStrictOrNull()
                else -> null
            } ?: throw BadRequestException("JSON field '$fieldName' must be a Boolean.")

            Short::class -> (value as? Number)?.toShort()
            ?: value.toString().toShortOrNull()
            ?: throw BadRequestException("JSON field '$fieldName' must be a Short.")

            Byte::class -> (value as? Number)?.toByte()
            ?: value.toString().toByteOrNull()
            ?: throw BadRequestException("JSON field '$fieldName' must be a Byte.")

            JSONObject::class -> value as? JSONObject
            ?: throw BadRequestException("JSON field '$fieldName' must be an object.")

            JSONArray::class -> value as? JSONArray
            ?: throw BadRequestException("JSON field '$fieldName' must be an array.")

            else -> throw BadRequestException(
                "Unsupported parameter type '${type?.qualifiedName}' for JSON field '$fieldName'."
            )
        }
    }

    private fun convert(raw: String, type: KClass<*>?): Any {
        return when (type) {
            String::class -> raw
            Int::class -> raw.toIntOrNull()
            ?: throw BadRequestException("'$raw' is not a valid Int.")
            Long::class -> raw.toLongOrNull()
            ?: throw BadRequestException("'$raw' is not a valid Long.")
            Double::class -> raw.toDoubleOrNull()
            ?: throw BadRequestException("'$raw' is not a valid Double.")
            Float::class -> raw.toFloatOrNull()
            ?: throw BadRequestException("'$raw' is not a valid Float.")
            Boolean::class -> raw.toBooleanStrictOrNull()
            ?: throw BadRequestException("'$raw' is not a valid Boolean.")
            Short::class -> raw.toShortOrNull()
            ?: throw BadRequestException("'$raw' is not a valid Short.")
            Byte::class -> raw.toByteOrNull()
            ?: throw BadRequestException("'$raw' is not a valid Byte.")
            else -> throw BadRequestException(
                "Unsupported parameter type '${type?.qualifiedName}'."
            )
        }
    }

    private suspend fun sendResult(call: ApplicationCall, result: Any?) {
        when (result) {
            null, Unit -> call.respond(HttpStatusCode.NoContent)
            is KtHttpBinaryResponse -> {
                call.response.status(
                    io.ktor.http.HttpStatusCode.fromValue(result.status)
                )

                call.response.header(
                    io.ktor.http.HttpHeaders.ContentDisposition,
                    "${result.disposition}; filename=\"${result.fileName}\""
                )

                call.respondBytes(
                    bytes = result.bytes,
                    contentType = io.ktor.http.ContentType.parse(result.contentType)
                )
            }
            is KtHttpResponse -> {
                result.headers.forEach { (name, value) ->
                    call.response.headers.append(name, value)
                }
                call.respondText(
                    text = result.body,
                    contentType = ContentType.parse(result.contentType),
                    status = HttpStatusCode.fromValue(result.status)
                )
            }

            is JSONObject -> call.respondText(
                text = result.toString(),
                contentType = ContentType.Application.Json
            )

            is JSONArray -> call.respondText(
                text = result.toString(),
                contentType = ContentType.Application.Json
            )

            else -> call.respondText(
                text = result.toString(),
                contentType = ContentType.Text.Plain.withCharset(Charsets.UTF_8)
            )
        }
    }

    @Synchronized
    fun stop() {
        if (!running.compareAndSet(true, false)) return
        engine?.stop(gracePeriodMillis = 500, timeoutMillis = 1_000)
        engine = null
    }

    fun isRunning(): Boolean = running.get()

    private fun normalizePath(path: String): String =
    if (path.startsWith("/")) path else "/$path"
}
