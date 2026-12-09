# KtHttpServer

[<-- Back](../home.md)

`KtHttpServer` is a lightweight, annotation-driven HTTP server built with Kotlin and Ktor.

It allows controller functions to be registered as HTTP endpoints using annotations. The server matches incoming requests to registered routes, resolves handler parameters, invokes the controller function, and converts its return value into an HTTP response.

It supports the following HTTP methods:

- GET
- POST
- PUT
- PATCH
- DELETE

## Main Features

- Annotation-based route registration.
- Multiple paths on one controller function.
- URL path parameter binding.
- Query parameter binding.
- JSON request body binding.
- Request object injection through `KtHttpRequest`.
- Automatic conversion of supported Kotlin primitive types.
- Regular and suspend controller functions.
- Automatic conversion of return values into HTTP responses.
- Custom response status codes, content types, and headers.

## Classes and Components

| Name | Description |
| --- | --- |
| `KtHttpServer` | Registers controller routes and starts or stops the HTTP server. |
| `Http` | Contains route and request-parameter annotations. |
| `KtHttpRequest` | Provides access to request method, path, parameters, headers, and body. |
| `KtHttpResponse` | Represents a custom HTTP response. |

## HTTP Route Annotations

The `Http` object provides annotations for registering controller functions.

| Annotation | HTTP method | Description |
| --- | --- | --- |
| `@Http.get` | GET | Retrieves a resource or information. |
| `@Http.post` | POST | Creates or submits a resource. |
| `@Http.put` | PUT | Replaces or updates a resource. |
| `@Http.patch` | PATCH | Partially updates a resource. |
| `@Http.delete` | DELETE | Deletes a resource. |

### GET

```kotlin
@Http.get("/")
fun home(): String {
    return "Welcome Home"
}
```

### POST

```kotlin
@Http.post("/users")
fun createUser(): String {
    return "User created"
}
```

### PUT

```kotlin
@Http.put("/users/{id}")
fun replaceUser(): String {
    return "User replaced"
}
```

### PATCH

`@Http.patch` registers a function as a PATCH endpoint. PATCH is intended for partial updates, where the client sends only the fields it wants to change.

```kotlin
@Http.patch("/users/{id}")
fun updateUser(
    @Http.Path("id") id: Int,
    @Http.Body("name") name: String
): JSONObject {
    return JSONObject()
        .put("id", id)
        .put("name", name)
        .put("message", "User partially updated")
}
```

Example request:

```http
PATCH /users/12
Content-Type: application/json

{
    "name": "James"
}
```

The body contains only the field being changed. The controller can then apply that change to the existing resource.

### DELETE

```kotlin
@Http.delete("/users/{id}")
fun deleteUser(): String {
    return "User deleted"
}
```

### Multiple Paths

You can place multiple route annotations on the same function.

```kotlin
@Http.get("/")
@Http.get("/home")
fun home(): String {
    return "Welcome Home"
}
```

Both paths execute the same function.

## Registering Controllers

Controller classes contain the functions that handle HTTP requests.

```kotlin
class UserRoutes {

    @Http.get("/")
    fun home(): String {
        return "Welcome Home"
    }

    @Http.get("/users/{id}")
    fun getUser(request: KtHttpRequest): String {
        return "User ID: ${request.param("id")}"
    }
}
```

Register a controller using `register()`:

```kotlin
val server = KtHttpServer()

server.register(UserRoutes())
```

Register controllers before starting the server.

## Starting the Server

Use `start()` to start the embedded Ktor server.

```kotlin
server.start()
```

The default configuration is:

- Port: `8080`
- Host: `0.0.0.0`

You can specify another host and port:

```kotlin
server.start(
    port = 9090,
    host = "127.0.0.1"
)
```

## Stopping the Server

Use `stop()` to stop the running server.

```kotlin
server.stop()
```

Use `isRunning()` to check whether the server is running.

```kotlin
if (server.isRunning()) {
    println("Server is running")
}
```

## Accessing Request Information

`KtHttpRequest` is injected into controller functions when declared as a parameter.

| Name | Description |
| --- | --- |
| `method` | HTTP method used by the request. |
| `path` | Requested URL path. |
| `pathParams` | Map of URL path parameters. |
| `queryParams` | Map of URL query parameters. |
| `headers` | Map of request headers. |
| `body` | Raw request body as a String. |
| `param(name)` | Gets a path parameter. |
| `query(name)` | Gets a query parameter. |
| `header(name)` | Gets a request header. |
| `text()` | Returns the raw request body. |
| `json()` | Parses the body as a `JSONObject`. |

### Path Parameters

```kotlin
@Http.get("/users/{id}")
fun getUser(request: KtHttpRequest): String {
    val id = request.param("id")
    return "User ID: $id"
}
```

For `/users/15`, the `id` path parameter is `15`.

### Query Parameters

```kotlin
@Http.get("/search")
fun search(request: KtHttpRequest): String {
    val name = request.query("name")
    return "Searching for: $name"
}
```

Example URL:

```text
/search?name=James
```

### Request Headers

```kotlin
@Http.get("/headers")
fun headers(request: KtHttpRequest): String {
    val agent = request.header("user-agent")
    return "User Agent: $agent"
}
```

### Request Body

Use `text()` to read the raw body:

```kotlin
@Http.post("/data")
fun receiveData(request: KtHttpRequest): String {
    return request.text()
}
```

Use `json()` to parse a JSON object:

```kotlin
@Http.post("/users")
fun createUser(request: KtHttpRequest): String {
    val body = request.json()
    val name = body.getString("name")
    return "Created user: $name"
}
```

## Automatic Parameter Binding

The server supports explicit annotations for resolving controller parameters. These annotations avoid relying on reflection parameter names.

### `@Http.Path`

Reads a value from the URL path.

```kotlin
@Http.get("/users/{id}")
fun getUser(
    @Http.Path("id") id: Int
): String {
    return "User ID: $id"
}
```

### `@Http.Query`

Reads a value from the URL query string.

```kotlin
@Http.get("/search")
fun search(
    @Http.Query("name") name: String
): String {
    return "Searching for $name"
}
```

### `@Http.Body`

Reads a value from the request body.

Use a field name to bind one property from a JSON object:

```kotlin
@Http.post("/users")
fun createUser(
    @Http.Body("name") name: String,
    @Http.Body("age") age: Int
): JSONObject {
    return JSONObject()
        .put("name", name)
        .put("age", age)
}
```

Example JSON body:

```json
{
    "name": "James",
    "age": 20
}
```

Use `@Http.Body` without a field name to bind the complete body:

```kotlin
@Http.post("/data")
fun receiveData(
    @Http.Body body: JSONObject
): JSONObject {
    return body
}
```

Whole-body binding supports `String`, `JSONObject`, and `JSONArray`.

### Supported Parameter Types

Automatic conversion supports:

- `String`
- `Int`
- `Long`
- `Double`
- `Float`
- `Boolean`
- `Short`
- `Byte`

Named JSON fields can also be bound as `JSONObject` or `JSONArray` when the JSON field has the matching structure.

### Optional and Nullable Parameters

Missing query or named-body values can use Kotlin default values or nullable types.

```kotlin
@Http.get("/search")
fun search(
    @Http.Query("page") page: Int = 1,
    @Http.Query("term") term: String? = null
): String {
    return "Page: $page, Term: $term"
}
```

A missing parameter with a default value uses that default. A missing nullable parameter receives `null`. A missing required parameter results in a bad request.

## Combining Request Injection and Annotations

A controller function can receive the request object and explicitly bound parameters together.

```kotlin
@Http.post("/users")
fun createUser(
    request: KtHttpRequest,
    @Http.Body("name") name: String,
    @Http.Body("age") age: Int
): JSONObject {
    return JSONObject()
        .put("name", name)
        .put("age", age)
        .put("method", request.method)
}
```

## Returning HTTP Responses

The server converts the controller function's return value into an HTTP response.

| Return value | Response behaviour |
| --- | --- |
| `String` | Plain-text response. |
| Primitive values | Converted to text. |
| Other ordinary values | Converted using `toString()`. |
| `JSONObject` | JSON response. |
| `JSONArray` | JSON response. |
| `KtHttpResponse` | Custom response. |
| `Unit` or `null` | HTTP 204 No Content. |

### Returning JSON

```kotlin
@Http.get("/users")
fun users(): JSONObject {
    return JSONObject()
        .put("id", 1)
        .put("name", "James")
}
```

### Custom Responses

`KtHttpResponse` allows a controller to specify the response body, status code, content type, and headers.

```kotlin
@Http.get("/created")
fun created(): KtHttpResponse {
    return KtHttpResponse(
        body = "Resource created",
        status = 201,
        contentType = "text/plain; charset=utf-8",
        headers = mapOf("X-App" to "KtHttpServer")
    )
}
```

## Suspend Controller Functions

Regular and suspend controller functions are supported.

```kotlin
@Http.get("/message")
suspend fun message(): String {
    return "Hello from a suspend function"
}
```

## Error Handling

The server returns JSON error responses for request-binding errors and unexpected execution errors.

- HTTP `400 Bad Request` is used for missing required values, invalid conversions, invalid JSON, empty required bodies, and unsupported binding types.
- HTTP `500 Internal Server Error` is used for unexpected exceptions during handler execution.

Example error response:

```json
{
    "error": "Bad request"
}
```

The actual error message depends on the error encountered.

## Important Notes

- Register controllers before starting the server.
- Stop the server before registering additional controllers.
- Duplicate HTTP method and route combinations are rejected.
- Route paths are normalized to begin with `/`.
- Multiple route annotations can be placed on one controller function.
- Explicit `@Http.Path`, `@Http.Query`, and `@Http.Body` annotations are recommended for reliable parameter binding.
- Unannotated parameters use their Kotlin parameter names to look up path or query values. This requires parameter names to be available through reflection.
- The legacy body convention applies to the final unannotated value parameter on POST, PUT, and PATCH routes when the body is non-empty and no explicit `@Http.Body` parameter is present.
- Whole-body binding supports `String`, `JSONObject`, and `JSONArray`.
- `KtHttpRequest.json()` expects a valid JSON object.
- PATCH routes are registered using Ktor's `HttpMethod.Patch`.
- The server uses Ktor's CIO engine.
- The default port is `8080` and the default host is `0.0.0.0`.

## Complete Example

```kotlin
class UserRoutes {

    @Http.get("/")
    @Http.get("/home")
    fun home(): String {
        return "Welcome Home"
    }

    @Http.get("/users/{id}")
    fun getUser(
        @Http.Path("id") id: Int
    ): JSONObject {
        return JSONObject()
            .put("id", id)
            .put("message", "User found")
    }

    @Http.post("/users")
    fun createUser(
        @Http.Body("name") name: String,
        @Http.Body("age") age: Int
    ): JSONObject {
        return JSONObject()
            .put("name", name)
            .put("age", age)
            .put("message", "User created")
    }

    @Http.patch("/users/{id}")
    fun updateUser(
        @Http.Path("id") id: Int,
        @Http.Body("name") name: String
    ): JSONObject {
        return JSONObject()
            .put("id", id)
            .put("name", name)
            .put("message", "User partially updated")
    }

    @Http.delete("/users/{id}")
    fun deleteUser(
        @Http.Path("id") id: Int
    ): String {
        return "User $id deleted"
    }
}

fun main() {
    val server = KtHttpServer()

    server.register(UserRoutes())

    server.start(
        port = 8080,
        host = "0.0.0.0"
    )
}
```
