
@file:Suppress("ALL", "package.mismatch", "kt.unusedParameter", "kt.usePropertyAccess")

package com.KT_kt

import android.R
import android.annotation.SuppressLint
import android.app.*
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Resources
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape
import android.icu.util.Calendar
import android.net.Uri
import android.os.*
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.*
import android.widget.ListView
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStream
import java.lang.reflect.Modifier
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.lang.reflect.Method
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ExecutorService
import java.util.concurrent.atomic.AtomicBoolean
import org.json.JSONObject
// -------------------------
// DP, SP AND PX
// -------------------------

val Number.dp: Int
get() = (toFloat() * Resources.getSystem()
    .displayMetrics.density).toInt()

val Number.sp: Float
get() = toFloat() * Resources.getSystem()
.displayMetrics.scaledDensity

val Number.px: Int
get() = toInt()

//---
fun String.toUri(): Uri {
    return Uri.parse(this)
}

object KtContext {
    lateinit var context: Context
}

fun Uri.uriToFileName(): String? {
    KtContext.context.contentResolver.query(
        this,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (index != -1) return cursor.getString(index)
        }
    }

    return null
}

fun Uri.uriToFile(): File? {
    return try {
        val resolver = KtContext.context.contentResolver

        val name = uriToFileName() ?: "shared_file"

        val file = File(
            KtContext.context.cacheDir,
            name
        )

        resolver.openInputStream(this)?.use { input ->
            file.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null

        file
    } catch (_: Exception) {
        null
    }
}

fun Uri.uriToPath(): String? {
    if (scheme != "content") return path

    val projection = arrayOf(
        MediaStore.MediaColumns.DATA
    )

    return try {
        KtContext.context.contentResolver.query(
            this,
            projection,
            null,
            null,
            null
        )?.use { cursor ->

            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(
                    MediaStore.MediaColumns.DATA
                )

                if (index != -1) cursor.getString(index)
                else null
            } else null
        }
    } catch (_: Exception) {
        null
    }
}
// -------------------------
// ADD VIEWS
// -------------------------

fun ViewGroup.addViews(vararg views: View) {
    views.forEach { addView(it) }
}

//---

fun ListView.refresh(): ListView {
    (adapter as? BaseAdapter)?.notifyDataSetChanged()
    return this
}

fun Spinner.refresh(): Spinner {
    (adapter as? BaseAdapter)?.notifyDataSetChanged()
    return this
}
//---

fun ListView.setOnItemClickListener(
    action: (position: Int, id: Long) -> Unit
) {
    setOnItemClickListener { _, _, position, id ->
        action(position, id)
    }
}

fun ListView.setOnItemClickListener(
    action: (position: Int) -> Unit
) {
    setOnItemClickListener { _, _, position, id -> action(position)
    }
}

//---

fun Context.ktToast(
    message: CharSequence,
    duration: Int = Toast.LENGTH_SHORT
): Toast {
    return Toast.makeText(this, message, duration)
}

fun Context.ktDialog(
    block: Dialog.() -> Unit = {}
): Dialog {
    return Dialog(this).apply(block)
}

fun Context.ktDialog(
    title: String = "",
    message: String = "",
    cancelable: Boolean = true,
    block: AlertDialog.Builder.() -> Unit = {}
): AlertDialog {

    return AlertDialog.Builder(this).apply {
        if (title.isNotEmpty()) setTitle(title)
        if (message.isNotEmpty()) setMessage(message)

        setCancelable(cancelable)

        block()
    }.create()
}

fun Context.ktDateDialog(
    year: Int,
    month: Int,
    day: Int,
    block: DatePickerDialog.(
        Int, Int, Int
    ) -> Unit = { _, _, _ -> }
): DatePickerDialog {

    return DatePickerDialog(
        this,
        { _, y, m, d ->
            // Selection callback
        },
        year,
        month,
        day
    )
}

@SuppressLint("NewApi")
fun Context.ktTimeDialog(
    hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
    minute: Int = Calendar.getInstance().get(Calendar.MINUTE),
    is24Hour: Boolean = true,
    block: (hour: Int, minute: Int) -> Unit
): TimePickerDialog {

    return TimePickerDialog(
        this,
        { _, h, m ->
            block(h, m)
        },
        hour,
        minute,
        is24Hour
    )
}

fun Context.ktProgressDialog(
    title: String = "Loading",
    message: String = "Please wait...",
    horizontal: Boolean = false,
    cancelable: Boolean = false,
    block: ProgressBar.() -> Unit = {}
): AlertDialog {

    val progress = ProgressBar(
        this,
        null,
        if (horizontal) {
            android.R.attr.progressBarStyleHorizontal
        } else {
            android.R.attr.progressBarStyle
        }
    ).apply {
        if (horizontal) {
            max = 100
        }
        block()
    }

    val content = ktColumnLayout {
        setPadding(32, 20, 32, 20)

        if (message.isNotEmpty()) {
            addView(ktTextView(message))
        }

        addView(progress)
    }

    return AlertDialog.Builder(this)
    .setTitle(title)
    .setView(content)
    .setCancelable(cancelable)
    .create()
}

//---
fun ktShapeDrawable(
    color: Int = Color.TRANSPARENT,
    style: Paint.Style = Paint.Style.FILL,
    strokeWidth: Float = 0f
): ShapeDrawable {

    return ShapeDrawable(RectShape()).apply {
        paint.color = color
        paint.style = style
        paint.strokeWidth = strokeWidth
    }
}

fun ktGradientDrawable(
    color: Int = Color.TRANSPARENT,
    radius: Float = 0f,
    strokeWidth: Int = 0,
    strokeColor: Int = Color.TRANSPARENT,
    shape: Int = GradientDrawable.RECTANGLE
): GradientDrawable {

    return GradientDrawable().apply {
        this.shape = shape
        setColor(color)

        cornerRadius = radius

        if (strokeWidth > 0) {
            setStroke(strokeWidth, strokeColor)
        }
    }
}

fun ktRippleDrawable(
    rippleColor: Int,
    content: Drawable? = null,
    mask: Drawable? = null
): RippleDrawable {

    return RippleDrawable(
        ColorStateList.valueOf(rippleColor),
        content,
        mask
    )
}

//---
fun Activity.ktNavBar(
    mode: String = "show",
    color: Int = Color.BLACK,
    icons: String = "light",
    transparent: Boolean = false
) {
    val window = window
    val decor = window.decorView

    var flags = decor.systemUiVisibility

    flags = when (mode.lowercase()) {
        "show" -> flags and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION.inv()
        "hide" -> flags or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        else -> throw IllegalArgumentException("mode must be 'show' or 'hide'")
    }

    flags = when (icons.lowercase()) {
        "dark" -> flags or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        "light" -> flags and View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR.inv()
        else -> throw IllegalArgumentException("icons must be 'dark' or 'light'")
    }

    decor.systemUiVisibility = flags

    if (transparent) {
        window.navigationBarColor = Color.TRANSPARENT
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    } else {
        window.navigationBarColor = color
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    }
}

fun Activity.KtStatusBar(
    mode: String = "show",
    color: Int = Color.BLACK,
    icons: String = "light",
    transparent: Boolean = false
) {
    val window = window
    val decor = window.decorView

    var flags = decor.systemUiVisibility

    flags = when (mode.lowercase()) {
        "show" -> flags and View.SYSTEM_UI_FLAG_FULLSCREEN.inv()
        "hide" -> flags or View.SYSTEM_UI_FLAG_FULLSCREEN
        else -> throw IllegalArgumentException("mode must be 'show' or 'hide'")
    }

    flags = when (icons.lowercase()) {
        "dark" -> flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
        "light" -> flags and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        else -> throw IllegalArgumentException("icons must be 'dark' or 'light'")
    }

    decor.systemUiVisibility = flags

    if (transparent) {
        window.statusBarColor = Color.TRANSPARENT
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    } else {
        window.statusBarColor = color
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
    }
}

fun Context.ktClipboard(): ClipboardManager {
    return getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
}

fun ClipboardManager.copy(text: String) {
    setPrimaryClip(
        ClipData.newPlainText("text", text)
    )
}

fun ClipboardManager.paste(): CharSequence? {
    return primaryClip?.getItemAt(0)?.text
}

fun ClipboardManager.clear() {
    //noinspection NewApi
    clearPrimaryClip()
}

private val pool = Executors.newFixedThreadPool(4)
private val mainHandler = Handler(Looper.getMainLooper())

fun <T> ktThread(
    work: () -> T,
    onDone: (Result<T>) -> Unit
): Future<*> {
    return pool.submit(Runnable {
            val result = runCatching {
                work()
            }

            mainHandler.post {
                onDone(result)
            }
    })
}

//---

/**
* val txt = mainLay.getViewByid<TextView>(100)
*/

@Deprecated("use getViewByid")
inline fun <reified T : View> ViewGroup.getId(id: Int): T? {
    return findViewById(id)
}

/**
* val txt = mainLay.getViewbyTag<TextView>("message")
*/
@Deprecated("use getViewbyTag")
inline fun <reified T : View> ViewGroup.findViewByTag(name: String): T? {
    return findViewWithTag(name)
}

/**
 * use any declared view from any scope using tag:String
 */
inline fun <reified T : View> Activity.getViewByTag(name: String): T? {
    val root = findViewById<View>(android.R.id.content)
    return root.findViewWithTag(name)
}

/**
 * Use any declared view from any scope using its string ID.
 */
inline fun <reified T : View> Activity.getViewById(
    name: String
): T? {
    return findViewById(stringId(name))
}

/**
 * Use any declared view from any scope using its integer ID.
 */
inline fun <reified T : View> Activity.getViewById(
    id: Int
): T? {
    return findViewById(id)
}
//---

fun Context.ktUriTOFileName(uri: Uri): String? {

    contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->

        if (cursor.moveToFirst()) {
            val index = cursor.getColumnIndex(
                OpenableColumns.DISPLAY_NAME
            )

            if (index != -1) {
                return cursor.getString(index)
            }
        }
    }

    return null
}

class UseState<T>(initial: T) {

    private val listeners = mutableListOf<(T) -> Unit>()

    private fun notifyListeners() {
        listeners.toList().forEach { listener ->
            listener(value)
        }
    }

    private fun observe(value: T): T {
        return when (value) {
            is MutableList<*> -> {
                ObservableList(value, ::notifyListeners) as T
            }
            else -> value
        }
    }

    var value: T = observe(initial)
    set(newValue) {
        field = observe(newValue)
        notifyListeners()
    }

    fun onChange(listener: (T) -> Unit) {
        listener(value)
        listeners.add(listener)
    }

    fun setOnValueChange(listener: (T) -> Unit) = onChange(listener)

    operator fun component1(): UseState<T> = this

    operator fun component2(): ((T) -> Unit) -> Unit = ::onChange

    private class ObservableList<T>(
        source: MutableList<T>,
        private val onChanged: () -> Unit
    ) : AbstractMutableList<T>() {

        private val items = source.toMutableList()

        override val size: Int
        get() = items.size

        override fun get(index: Int): T = items[index]

        override fun add(index: Int, element: T) {
            items.add(index, element)
            onChanged()
        }

        override fun set(index: Int, element: T): T {
            val old = items.set(index, element)
            onChanged()
            return old
        }

        override fun removeAt(index: Int): T {
            val removed = items.removeAt(index)
            onChanged()
            return removed
        }

        override fun clear() {
            if (items.isNotEmpty()) {
                items.clear()
                onChanged()
            }
        }
    }
}

/**useState
* usage  val (variable,onMethod) = useState<optionalType>(initialValue)
* use variable.value = value // to change it
* use onMethos{it}  //will run eachtime the variable value changes
* ** see the [docs](../docs/files/home.md)
* use it inside a function
*/
fun <T> useState(initial: T): UseState<T> {
    return UseState(initial)
}

/**
 * Observes changes to a [UseState] object and executes the provided effect
 * whenever its value changes.
 *
 * The effect is also executed immediately with the current state value
 * when the observer is registered.
 *
 * @param state The [UseState] object to observe.
 * @param effect The callback executed with the current value whenever
 * the state changes.
 *
 * @see UseState
 */
fun <T> useEffect(
    state: UseState<T>,
    effect: (T) -> Unit
) {
    state.onChange(effect)
}

/**
 * Makes this view visible.
 *
 * Sets the visibility of this view to [View.VISIBLE] and returns
 * the view instance to allow method chaining.
 *
 * @return This view instance.
 */
fun View.show(): View {
    visibility = View.VISIBLE
    return this
}

/**
 * Hides this view while preserving its space in the layout.
 *
 * Sets the visibility of this view to [View.INVISIBLE] and returns
 * the view instance to allow method chaining.
 *
 * @return This view instance.
 */
fun View.hide(): View {
    visibility = View.INVISIBLE
    return this
}

/**
 * Removes this view from the layout.
 *
 * Sets the visibility of this view to [View.GONE], meaning the view
 * is neither visible nor does it occupy space in the layout.
 *
 * @return This view instance.
 */
fun View.gone(): View {
    visibility = View.GONE
    return this
}

// 1 argument: all sides
fun View.setPadding(all: Int): View {
    setPadding(all, all, all, all)
    return this
}

// 2 arguments: horizontal, vertical
fun View.setPadding(horizontal: Int, vertical: Int): View {
    setPadding(horizontal, vertical, horizontal, vertical)
    return this
}

private fun View.applyMargins(
    left: Int,
    top: Int,
    right: Int,
    bottom: Int
): View {
    val params = layoutParams as? ViewGroup.MarginLayoutParams
    ?: return this

    params.setMargins(left, top, right, bottom)
    layoutParams = params
    return this
}

fun View.setMargin(all: Int): View {
    return applyMargins(all, all, all, all)
}

fun View.setMargin(horizontal: Int, vertical: Int): View {
    return applyMargins(horizontal, vertical, horizontal, vertical)
}

fun View.setMargin(
    left: Int,
    top: Int,
    right: Int,
    bottom: Int
): View {
    return applyMargins(left, top, right, bottom)
}

private fun View.applyCornerRadius(
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float
): View {

    val density = resources.displayMetrics.density

    background = GradientDrawable().apply {
        setColor(Color.TRANSPARENT)

        cornerRadii = floatArrayOf(
            topLeft * density, topLeft * density,
            topRight * density, topRight * density,
            bottomRight * density, bottomRight * density,
            bottomLeft * density, bottomLeft * density
        )
    }

    return this
}

fun View.setCornerRadius(all: Float): View {
    return applyCornerRadius(all, all, all, all)
}

fun View.setCornerRadius(top: Float, bottom: Float): View {
    return applyCornerRadius(top, top, bottom, bottom)
}

fun View.setCornerRadius(
    topLeft: Float,
    topRight: Float,
    bottomRight: Float,
    bottomLeft: Float
): View {
    return applyCornerRadius(topLeft, topRight, bottomRight, bottomLeft)
}

fun View.setPosition(all: Int): View {
    return applyMargins(all, all, all, all)
}

fun View.setPosition(horizontal: Int, vertical: Int): View {
    return applyMargins(horizontal, vertical, horizontal, vertical)
}

fun View.setPosition(
    left: Int,
    top: Int,
    right: Int,
    bottom: Int
): View {
    return applyMargins(left, top, right, bottom)
}

/**
 * Closes the current activity.
 *
 * Finishes the current activity and removes it from the activity stack.
 */
fun Activity.ktAppExit() {
    finish()
}

/**
 * Terminates the application process.
 *
 * Immediately kills the current application process.
 * Use with caution because this does not perform normal activity
 * lifecycle cleanup.
 */
fun Activity.ktAppKill() {
    Process.killProcess(Process.myPid())
}

/**
 * Closes the application.
 *
 * Finishes all activities in the current task.
 */
fun Activity.ktAppQuit() {
    finishAffinity()
}

private val stringIds = mutableMapOf<String, Int>()

/**
 * ```kotlin
        ktTextView() {
            id = stringId("btn1")
        }
        ktTextView() {
            id = stringId("btn2")
        }

        //---
        val btn1 = getViewById("btn1")
 */
fun stringId(name: String): Int {
    return stringIds.getOrPut(name) {
        View.generateViewId()
    }
}

//--

/**  call a class dynamically
val person = dynClass("com.example.Person")()

person["greet"]("Wongan")

val age = person["age"]()

println(age)

---

val x = dynClass("com.example.MyUtils")

x["hello"]()

val result = x["add"](10, 20)

println(result)

*
* ---
package com.example

class Person {

fun greet(name: String) {
println("Hello $name")
}

fun age(): Int {
return 25
}
}
*/
fun ktDynClass(className: String) = DynClass(
    Class.forName(className)
)

// Represents a dynamically discovered class
class DynClass internal constructor(
    private val clazz: Class<*>
) {

    // x["hello"]
    operator fun get(methodName: String): DynMethod {
        return DynMethod(clazz, null, methodName)
    }

    // x()
    // Creates an instance of the class
    operator fun invoke(vararg args: Any?): DynObject {
        val constructor = clazz.constructors.firstOrNull {
            it.parameterTypes.matchesArgs(args)
        } ?: error("No matching constructor found in ${clazz.name}")

        return DynObject(constructor.newInstance(*args))
    }
}

// Represents a dynamically discovered object
class DynObject internal constructor(
    private val instance: Any
) {

    // person["hello"]
    operator fun get(methodName: String): DynMethod {
        return DynMethod(instance.javaClass, instance, methodName)
    }
}

// Represents a dynamically discovered method
class DynMethod internal constructor(
    private val clazz: Class<*>,
    private val target: Any?,
    private val methodName: String
) {

    // x["hello"]()
    // x["add"](10, 20)
    operator fun invoke(vararg args: Any?): Any? {

        val method = clazz.methods.firstOrNull {
            it.name == methodName &&
            it.parameterTypes.matchesArgs(args)
        } ?: error("Method '$methodName' not found in ${clazz.name}")

        if (!Modifier.isStatic(method.modifiers) && target == null) {
            error("Method '$methodName' requires an object instance")
        }

        return method.invoke(target, *args)
    }
}

// Checks whether argument types match method parameter types
private fun Array<Class<*>>.matchesArgs(args: Array<out Any?>): Boolean {

    if (size != args.size) return false

    return indices.all { index ->
        val parameter = this[index].boxed()
        val argument = args[index]

        argument == null || parameter.isAssignableFrom(argument.javaClass)
    }
}

// Converts primitive types into their wrapper classes
private fun Class<*>.boxed(): Class<*> = when (this) {
    Int::class.javaPrimitiveType -> java.lang.Integer::class.java
    Boolean::class.javaPrimitiveType -> java.lang.Boolean::class.java
    Long::class.javaPrimitiveType -> java.lang.Long::class.java
    Double::class.javaPrimitiveType -> java.lang.Double::class.java
    Float::class.javaPrimitiveType -> java.lang.Float::class.java
    Short::class.javaPrimitiveType -> java.lang.Short::class.java
    Byte::class.javaPrimitiveType -> java.lang.Byte::class.java
    Char::class.javaPrimitiveType -> java.lang.Character::class.java
    else -> this
}

/**
val add = dynFunc("com.example.UtilsKt", "add")

val result = add(10, 20)
*/
fun ktDynFunc(
    className: String,
    functionName: String
): DynFunction {

    val clazz = Class.forName(className)

    return DynFunction(clazz, functionName)
}

class DynFunction internal constructor(
    private val clazz: Class<*>,
    private val functionName: String
) {

    operator fun invoke(vararg args: Any?): Any? {

        val method = clazz.methods.firstOrNull {
            it.name == functionName &&
            it.parameterTypes.matchesArgs(args)
        } ?: error("Function '$functionName' not found")

        return method.invoke(null, *args)
    }
}

//---
fun <T> Spinner.setItems(items: List<T>) {
    adapter = context.ktAdapter(items) {
        getView { item, position ->
            context.ktTextView(
                text = item.toString(),
                color = Color.BLACK,
                width = MATCH_PARENT
            )
        }

        getDropDownView { item, position ->
            context.ktTextView(
                text = item.toString(),
                color = Color.BLACK,
                width = MATCH_PARENT
            )
        }
    }
}

//---

// class KtHttpServer {

//     data class Request(
//         val method: String,
//         val path: String,
//         val pathParams: Map<String, String>,
//         val queryParams: Map<String, String>,
//         val headers: Map<String, String>,
//         val body: String
//     ) {
//         fun param(name: String): String? = pathParams[name]
//         fun query(name: String): String? = queryParams[name]
//         fun json(): JSONObject = JSONObject(body)
//     }

//     data class Response(
//         val statusCode: Int = 200,
//         val statusText: String = "OK",
//         val contentType: String = "application/json; charset=utf-8",
//         val body: String = ""
//     )

//     private data class RouteEntry(
//         val method: String,
//         val paramNames: List<String>,
//         val regex: Regex,
//         val handler: (Request) -> Any
//     )

//     private val routes = mutableListOf<RouteEntry>()
//     private val running = AtomicBoolean(false)
//     private var serverSocket: ServerSocket? = null
//     private var pool: ExecutorService? = null

//     fun get(vararg paths: String, handler: (Request) -> Any = { "" }): KtHttpServer {
//         register("GET", paths, handler)
//         return this
//     }

//     fun post(vararg paths: String, handler: (Request) -> Any = { "" }): KtHttpServer {
//         register("POST", paths, handler)
//         return this
//     }

//     fun put(vararg paths: String, handler: (Request) -> Any = { "" }): KtHttpServer {
//         register("PUT", paths, handler)
//         return this
//     }

//     fun delete(vararg paths: String, handler: (Request) -> Any = { "" }): KtHttpServer {
//         register("DELETE", paths, handler)
//         return this
//     }

//     private fun register(method: String, paths: Array<out String>, handler: (Request) -> Any) {
//         for (raw in paths) {
//             val normalized = if (raw.startsWith("/")) raw else "/$raw"
//             val (names, regex) = compileBraceTemplate(normalized)
//             routes.add(RouteEntry(method, names, regex, handler))
//         }
//     }

//     fun start(port: Int = 8080): KtHttpServer {
//         if (running.getAndSet(true)) return this

//         val socket = ServerSocket(port)
//         serverSocket = socket
//         val executor = Executors.newCachedThreadPool()
//         pool = executor

//         executor.execute {
//             while (running.get()) {
//                 try {
//                     val client = socket.accept()
//                     executor.execute { handleClient(client) }
//                 } catch (_: Exception) {
//                     if (!running.get()) break
//                 }
//             }
//         }
//         return this
//     }

//     fun stop() {
//         running.set(false)
//         try {
//             serverSocket?.close()
//         } catch (_: Exception) {
//         }
//         serverSocket = null
//         pool?.shutdownNow()
//         pool = null
//     }

//     private fun handleClient(client: Socket) {
//         client.use { sock ->
//             val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
//             val out = sock.getOutputStream()

//             val requestLine = reader.readLine() ?: return
//             val parts = requestLine.split(" ")
//             if (parts.size < 2) return

//             val method = parts[0].uppercase()
//             val fullTarget = parts[1]
//             val pathOnly = fullTarget.substringBefore("?")
//             val queryString = if ("?" in fullTarget) fullTarget.substringAfter("?") else ""

//             val headers = mutableMapOf<String, String>()
//             while (true) {
//                 val line = reader.readLine() ?: break
//                 if (line.isEmpty()) break
//                 val colon = line.indexOf(":")
//                 if (colon > 0) {
//                     val key = line.substring(0, colon).trim().lowercase()
//                     val value = line.substring(colon + 1).trim()
//                     headers[key] = value
//                 }
//             }

//             val contentLength = headers["content-length"]?.toIntOrNull() ?: 0
//             val body = if (contentLength > 0) {
//                 val chars = CharArray(contentLength)
//                 var readTotal = 0
//                 while (readTotal < contentLength) {
//                     val n = reader.read(chars, readTotal, contentLength - readTotal)
//                     if (n < 0) break
//                     readTotal += n
//                 }
//                 String(chars, 0, readTotal)
//             } else {
//                 ""
//             }

//             val matched = routes.firstOrNull { it.method == method && it.regex.matches(pathOnly) }
//             val response = if (matched != null) {
//                 val values = matched.regex.matchEntire(pathOnly)!!.groupValues.drop(1)
//                 val pathParams = matched.paramNames.zip(values).toMap()
//                 val req = Request(
//                     method = method,
//                     path = pathOnly,
//                     pathParams = pathParams,
//                     queryParams = parseQuery(queryString),
//                     headers = headers,
//                     body = body
//                 )
//                 try {
//                     toResponse(matched.handler(req))
//                 } catch (e: Exception) {
//                     Response(
//                         statusCode = 500,
//                         statusText = "Internal Server Error",
//                         body = JSONObject().put("error", e.message ?: "Server error").toString()
//                     )
//                 }
//             } else {
//                 Response(
//                     statusCode = 404,
//                     statusText = "Not Found",
//                     body = JSONObject().put("error", "Not found: $method $pathOnly").toString()
//                 )
//             }

//             writeHttpResponse(out, response)
//         }
//     }

//     private fun toResponse(result: Any): Response = when (result) {
//         is Response -> result
//         is JSONObject -> Response(body = result.toString())
//         else -> Response(
//             contentType = "text/plain; charset=utf-8",
//             body = result.toString()
//         )
//     }

//     private fun writeHttpResponse(out: OutputStream, res: Response) {
//         val bytes = res.body.toByteArray(Charsets.UTF_8)
//         val rawHeaders = buildString {
//             append("HTTP/1.1 ${res.statusCode} ${res.statusText}\r\n")
//             append("Content-Type: ${res.contentType}\r\n")
//             append("Content-Length: ${bytes.size}\r\n")
//             append("Connection: close\r\n")
//             append("\r\n")
//         }
//         out.write(rawHeaders.toByteArray(Charsets.ISO_8859_1))
//         out.write(bytes)
//         out.flush()
//     }

//     private fun parseQuery(query: String): Map<String, String> {
//         if (query.isEmpty()) return emptyMap()
//         return query.split("&")
//         .mapNotNull { pair ->
//             val idx = pair.indexOf("=")
//             if (idx <= 0) null
//             else pair.substring(0, idx) to pair.substring(idx + 1)
//         }
//         .toMap()
//     }

//     private fun compileBraceTemplate(template: String): Pair<List<String>, Regex> {
//         val paramNames = mutableListOf<String>()
//         val tokenRegex = Regex("\\{([a-zA-Z_][a-zA-Z0-9_]*)\\}")
//         val builder = StringBuilder("^")
//         var lastIndex = 0

//         for (match in tokenRegex.findAll(template)) {
//             builder.append(Regex.escape(template.substring(lastIndex, match.range.first)))
//             paramNames.add(match.groupValues[1])
//             builder.append("([^/]+)")
//             lastIndex = match.range.last + 1
//         }
//         builder.append(Regex.escape(template.substring(lastIndex)))
//         builder.append("$")

//         return paramNames to Regex(builder.toString())
//     }

//     override fun equals(other: Any?): Boolean {
//         if (this === other) return true
//         if (other !is KtHttpServer) return false
//         if (routes != other.routes) return false
//         if (running != other.running) return false
//         if (serverSocket != other.serverSocket) return false
//         if (pool != other.pool) return false
//         return true
//     }

//     override fun hashCode(): Int {
//         var result = (routes?.hashCode() ?: 0)
//         result = 31 * result + (running?.hashCode() ?: 0)
//         result = 31 * result + (serverSocket?.hashCode() ?: 0)
//         result = 31 * result + (pool?.hashCode() ?: 0)
//         return result
//     }
// }
