package io.bigmoeonedge.app.tools

import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.javascript.BaseFunction
import org.mozilla.javascript.Context as JsContext
import org.mozilla.javascript.ContextFactory
import org.mozilla.javascript.Function
import org.mozilla.javascript.NativeJSON
import org.mozilla.javascript.NativeObject
import org.mozilla.javascript.RhinoException
import org.mozilla.javascript.Scriptable
import org.mozilla.javascript.ScriptableObject
import org.mozilla.javascript.Undefined
import org.mozilla.javascript.json.JsonParser
import java.net.URL
import java.util.Locale

/**
 * DarkProof: a tool the model wrote (create_tool) or installed (install_tool): JavaScript that
 * defines `function run(args)`, the JSON Schema of its arguments, and the internet hosts it may
 * reach. Approved by the person before it is saved (CustomTools), then offered like any other.
 */
data class CustomTool(
    val name: String,
    val description: String,
    val parameters: JSONObject,
    val hosts: List<String>,
    val code: String,
    val version: Int = 1,
    val source: String = "",
    val enabled: Boolean = true,
    val added: Long = 0,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("name", name).put("description", description).put("parameters", parameters)
        .put("hosts", JSONArray(hosts)).put("code", code).put("version", version)
        .put("source", source).put("enabled", enabled).put("added", added)

    /** What tools/list says of it. */
    fun schema(): JSONObject = JSONObject().put("name", name).put("description", description).put("inputSchema", parameters)

    fun allows(host: String): Boolean {
        val h = host.lowercase(Locale.ROOT)
        return hosts.any { h == it || h.endsWith(".$it") }
    }

    companion object {
        private val NAME = Regex("^[a-z][a-z0-9_]{2,39}$")
        private val HOST = Regex("^(?=.{4,253}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,63}$")
        const val MAX_CODE = 20_000
        const val MAX_HOSTS = 10

        /** The names no custom tool may take: the app's own and the engine's built-in ones. */
        val RESERVED = setOf(
            "web_search", "web_fetch", "device_info", "get_location", "calendar_events", "read_clipboard",
            "tool_catalog", "create_tool", "install_tool",
            "read_file", "file_glob_search", "grep_search", "get_info", "write_file", "edit_file", "exec_shell_command", "use_skill",
        )

        /** Read and checked; an [IllegalArgumentException] says what is wrong, in words the model can act on. */
        fun parse(o: JSONObject, source: String): CustomTool {
            val name = o.optString("name").trim()
            require(NAME.matches(name)) { "name must be 3-40 characters: lowercase letters, digits and _, starting with a letter" }
            require(name !in RESERVED) { "$name is the name of a built-in tool: choose another" }
            val description = o.optString("description").trim()
            require(description.isNotEmpty()) { "description is empty" }
            require(description.length <= 600) { "description is longer than 600 characters" }
            val params = when (val p = o.opt("parameters")) {
                is JSONObject -> p
                is String -> if (p.isBlank()) JSONObject() else runCatching { JSONObject(p) }.getOrElse { throw IllegalArgumentException("parameters is not a JSON object") }
                null, JSONObject.NULL -> JSONObject()
                else -> throw IllegalArgumentException("parameters must be a JSON Schema object")
            }
            if (!params.has("type")) params.put("type", "object")
            require(params.optString("type") == "object") { "parameters must be a JSON Schema of type object" }
            if (!params.has("properties")) params.put("properties", JSONObject())
            val hosts = when (val h = o.opt("hosts")) {
                is JSONArray -> (0 until h.length()).map { h.optString(it) }
                is String -> h.split(',', ' ', '\n')
                null, JSONObject.NULL -> emptyList()
                else -> throw IllegalArgumentException("hosts must be a list of host names")
            }.map { it.trim().lowercase(Locale.ROOT).removePrefix("https://").removePrefix("http://").substringBefore('/') }
                .filter { it.isNotEmpty() }.distinct()
            require(hosts.size <= MAX_HOSTS) { "at most $MAX_HOSTS hosts" }
            hosts.forEach { require(HOST.matches(it)) { "\"$it\" is not a host name like api.example.com (no IP addresses, no wildcards)" } }
            val code = o.optString("code")
            require(code.isNotBlank()) { "code is empty" }
            require(code.length <= MAX_CODE) { "code is longer than $MAX_CODE characters" }
            return CustomTool(
                name, description, params, hosts, code,
                version = o.optInt("version", 1).coerceAtLeast(1),
                source = o.optString("source").ifEmpty { source },
                enabled = o.optBoolean("enabled", true),
                added = o.optLong("added", 0),
            )
        }
    }
}

/**
 * DarkProof: runs a [CustomTool] in Rhino, a JavaScript interpreter inside the app: no Java classes
 * are visible to the script (a class shutter, safe standard objects only), so it reaches nothing of
 * the phone. Its one way out is `http`, limited to the hosts the person approved, public addresses
 * only (Web.request), a few requests per run; the run has a time limit.
 */
object ScriptRunner {
    const val TIME_LIMIT_MS = 25_000L
    const val MAX_REQUESTS = 8
    const val MAX_RESULT = 12_000
    private const val MAX_BODY = 1_000_000

    /** The network as a script sees it; a test passes a fake. */
    fun interface Net {
        fun send(r: Web.Request): Web.Page
    }

    private class TimeUp : Error("the tool ran out of time")

    private class Sandbox(private val deadline: Long) : ContextFactory() {
        override fun makeContext(): JsContext = super.makeContext().apply {
            optimizationLevel = -1 // interpreted: Android cannot load generated classes, and it is observed
            languageVersion = JsContext.VERSION_ES6
            instructionObserverThreshold = 5_000
            setClassShutter { false }
            maximumInterpreterStackDepth = 2_000
        }

        override fun observeInstructionCount(cx: JsContext, instructionCount: Int) {
            if (System.nanoTime() > deadline) throw TimeUp()
        }
    }

    /** Null when [code] parses and defines run(args); else why not. */
    fun check(code: String): String? {
        val cx = Sandbox(System.nanoTime() + 5_000_000_000L).enterContext()
        return try {
            val scope = cx.initSafeStandardObjects()
            cx.evaluateString(scope, code, "tool", 1, null)
            if (ScriptableObject.getProperty(scope, "run") is Function) null else "the code must define function run(args)"
        } catch (e: RhinoException) {
            "the code does not run: ${e.details()} (line ${e.lineNumber()})"
        } catch (t: Throwable) {
            "the code does not run: ${t.message ?: t.javaClass.simpleName}"
        } finally {
            JsContext.exit()
        }
    }

    fun run(tool: CustomTool, args: JSONObject, net: Net = Net { Web.request(it) }, timeLimitMs: Long = TIME_LIMIT_MS): ToolResult {
        val deadline = System.nanoTime() + timeLimitMs * 1_000_000
        val log = StringBuilder()
        var requests = 0
        val cx = Sandbox(deadline).enterContext()
        try {
            val scope = cx.initSafeStandardObjects()
            // Refusals reach the script as plain JavaScript errors (no Java object it could inspect).
            fun refuse(msg: String): Nothing = throw JsContext.reportRuntimeError(msg)
            fun send(method: String, a: Array<out Any?>): Any {
                val url = JsContext.toString(a.getOrNull(0))
                if (++requests > MAX_REQUESTS) refuse("more than $MAX_REQUESTS requests in one run")
                if (System.nanoTime() > deadline) throw TimeUp()
                val u = runCatching { URL(url) }.getOrNull() ?: refuse("not a URL: $url")
                if (u.protocol != "https" && u.protocol != "http") refuse("only http and https: $url")
                if (!tool.allows(u.host)) {
                    refuse("${u.host} is not one of this tool's approved hosts (${tool.hosts.joinToString()})")
                }
                val body = if (method == "POST") a.getOrNull(1)?.let { if (it is Scriptable) NativeJSON.stringify(cx, scope, it, null, null).toString() else JsContext.toString(it) } ?: "" else null
                val type = if (method == "POST") a.getOrNull(2)?.takeUnless { it is Undefined || it == null }?.let { JsContext.toString(it) } ?: "application/json" else "application/json"
                val headers = headersOf(a.getOrNull(if (method == "POST") 3 else 1))
                val page = try {
                    net.send(Web.Request(url, method = method, body = body, contentType = type, headers = headers, limit = MAX_BODY, hostAllowed = tool::allows))
                } catch (e: java.io.IOException) {
                    refuse("request to ${u.host} failed: ${e.message ?: e.javaClass.simpleName}")
                }
                // Every redirect hop is checked too: a host the person approved must not lead elsewhere.
                runCatching { URL(page.url).host }.getOrNull()?.let { h ->
                    if (!tool.allows(h)) refuse("$url redirected to $h, which is not an approved host")
                }
                val o = cx.newObject(scope)
                ScriptableObject.putProperty(o, "status", page.code)
                ScriptableObject.putProperty(o, "ok", page.code in 200..299)
                ScriptableObject.putProperty(o, "body", page.body)
                ScriptableObject.putProperty(o, "url", page.url)
                return o
            }
            val http = cx.newObject(scope)
            ScriptableObject.putProperty(http, "get", fn { _, a -> send("GET", a) })
            ScriptableObject.putProperty(http, "post", fn { _, a -> send("POST", a) })
            ScriptableObject.putProperty(scope, "http", http)
            ScriptableObject.putProperty(scope, "log", fn { _, a ->
                if (log.length < 2_000) log.append(a.joinToString(" ") { JsContext.toString(it) }).append('\n')
                Undefined.instance
            })

            cx.evaluateString(scope, tool.code, tool.name, 1, null)
            val run = ScriptableObject.getProperty(scope, "run") as? Function
                ?: return ToolResult(false, "Error: the tool's code defines no function run(args).")
            val jsArgs = JsonParser(cx, scope).parseValue(args.toString())
            val r = run.call(cx, scope, scope, arrayOf(jsArgs))
            val text = when {
                r == null || r is Undefined -> "(the tool returned nothing)"
                r is Scriptable -> NativeJSON.stringify(cx, scope, r, null, null).let { if (it is Undefined) "(no result)" else it.toString() }
                else -> JsContext.toString(r)
            }
            return ToolResult(true, cap(text))
        } catch (e: TimeUp) {
            return ToolResult(false, "Error: ${e.message}.")
        } catch (e: RhinoException) {
            val inner = (e as? org.mozilla.javascript.WrappedException)?.wrappedException
            val why = inner?.message ?: e.details()
            return ToolResult(false, cap("Error in ${tool.name} (line ${e.lineNumber()}): $why" + if (log.isNotEmpty()) "\nLog:\n$log" else ""))
        } catch (e: OutOfMemoryError) {
            return ToolResult(false, "Error: the tool used too much memory.")
        } catch (t: Throwable) {
            return ToolResult(false, cap("Error in ${tool.name}: ${t.message ?: t.javaClass.simpleName}"))
        } finally {
            JsContext.exit()
        }
    }

    private fun cap(s: String) = if (s.length > MAX_RESULT) s.take(MAX_RESULT) + "\n[... cut at $MAX_RESULT characters]" else s

    private fun headersOf(v: Any?): Map<String, String> {
        if (v !is NativeObject) return emptyMap()
        val out = LinkedHashMap<String, String>()
        for (id in v.ids) {
            val k = id.toString()
            if (k.equals("host", true) || k.equals("content-length", true)) continue
            out[k] = JsContext.toString(v.get(k, v))
        }
        return out
    }

    private fun fn(body: (JsContext, Array<out Any?>) -> Any?): BaseFunction = object : BaseFunction() {
        override fun call(cx: JsContext, scope: Scriptable, thisObj: Scriptable?, args: Array<out Any?>): Any? = body(cx, args)
    }
}
