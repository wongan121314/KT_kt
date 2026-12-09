# KtHttpClient

[<-- Back](../home.md)

`KtHttpClient` is a small asynchronous HTTP client for Android/Kotlin applications. It sends HTTP requests in the background and delivers the result callback on the Android main/UI thread.

## Supported methods

- `get`
- `post`
- `put`
- `patch`
- `delete`

## Basic example

```kotlin
val client = KtHttpClient()

val res = client.get(
    uri = "https://example.com/users",
    header = JSONObject()
        .put("Accept", "application/json")
)

res.setOnResult { result ->
    if (result.isSuccessful) {
        println("Got: ${result.body}")
    } else {
        println(
            "Failed (${result.code}): " +
            (result.error?.message ?: result.body)
        )
    }
}
```

Import JSON:

```kotlin
import org.json.JSONObject
```

## Sending a JSON body

```kotlin
val res = client.post(
    uri = "https://example.com/users",
    header = JSONObject()
        .put("Accept", "application/json"),
    body = JSONObject()
        .put("name", "Alex")
        .put("age", 20)
)

res.setOnResult { result ->
    if (result.isSuccessful) {
        println(result.body)
    } else {
        println(result.error?.message ?: result.body)
    }
}
```

The client automatically sets `Content-Type: application/json` when a JSON body is supplied, unless you provide your own Content-Type header.

## Other request methods

```kotlin
client.get(uri, header)
client.post(uri, header, body)
client.put(uri, header, body)
client.patch(uri, header, body)
client.delete(uri, header, body)
```

`header` defaults to an empty `JSONObject`. `body` is optional and defaults to `null`. GET requests normally do not need a body.

## Reading the result

`setOnResult` receives a `KtHttpClientResult`.

| Property / function | Description |
| --- | --- |
| `isSuccessful` | `true` when the HTTP status is in the 200–299 range |
| `code` | HTTP status code; `0` means no HTTP response was received |
| `body` | Response body as a String |
| `error` | Error information, or `null` on success |
| `json()` | Parses the response body as a `JSONObject` |

Example:

```kotlin
res.setOnResult { result ->
    if (result.isSuccessful) {
        val json = result.json()
        println(json.optString("name"))
    } else {
        println(result.error?.message)
    }
}
```

Only call `json()` when the response body contains a JSON object.

## Main-thread callback

Network requests execute in the background. The callback registered with `setOnResult` is delivered on Android's main/UI thread, so it can update Android views.

## Closing the client

Close the client when it is no longer needed:

```kotlin
client.close()
```

Closing the client cancels pending requests. Do not use that client again after closing it; create a new `KtHttpClient` instead.

## Gradle dependencies

Use the same Ktor version already used by `KtHttpServer` so the Ktor modules remain compatible.

In the app/module-level `build.gradle.kts`, add the client modules:

```kotlin
dependencies {
    implementation("io.ktor:ktor-client-core:<same-ktor-version>")
    implementation("io.ktor:ktor-client-cio:<same-ktor-version>")

    // Required for Dispatchers.Main on Android.
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:<same-coroutines-version>")
}
```

Replace the placeholders with the exact versions used by your project. Do not put these dependencies inside the `plugins {}` block.

If the project already includes `kotlinx-coroutines-android`, do not add it a second time.

## Android internet permission

Make sure the app has this permission in `AndroidManifest.xml`, outside the `<application>` element:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

## Notes

- This implementation uses Ktor's CIO client engine, matching the engine family used by `KtHttpServer`.
- HTTP error responses (such as 404 or 500) are returned through the callback. They do not throw just because the status is not successful.
- Network failures and timeouts return `code = 0` with an error message.
- The response body is returned as text. Use `result.json()` to parse a JSON object.
