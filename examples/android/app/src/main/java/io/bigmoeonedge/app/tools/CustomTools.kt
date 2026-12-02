package io.bigmoeonedge.app.tools

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

/**
 * DarkProof: the person's yes or no to a tool the model wants to add. The tool server's thread
 * waits here while the app shows the request (MainActivity: ToolApprovalDialog); no answer within
 * [TIMEOUT_MS] is a no.
 */
object ToolApprovals {
    const val TIMEOUT_MS = 240_000L

    data class Ask(val id: Long, val tool: CustomTool, val replaces: CustomTool?, val origin: String)

    private val ids = AtomicLong()
    private val answers = ConcurrentHashMap<Long, Pair<CountDownLatch, BooleanArray>>()
    private val _queue = MutableStateFlow<List<Ask>>(emptyList())
    val queue: StateFlow<List<Ask>> = _queue

    /** True for yes, false for no, null when nobody answered in time. Blocks: never on the main thread. */
    fun ask(tool: CustomTool, replaces: CustomTool?, origin: String): Boolean? {
        val a = Ask(ids.incrementAndGet(), tool, replaces, origin)
        val latch = CountDownLatch(1)
        val box = BooleanArray(1)
        answers[a.id] = latch to box
        synchronized(this) { _queue.value = _queue.value + a }
        return try {
            if (latch.await(TIMEOUT_MS, TimeUnit.MILLISECONDS)) box[0] else null
        } finally {
            answers.remove(a.id)
            synchronized(this) { _queue.value = _queue.value.filter { it.id != a.id } }
        }
    }

    fun answer(id: Long, yes: Boolean) {
        val (latch, box) = answers[id] ?: return
        box[0] = yes
        latch.countDown()
    }
}

/**
 * DarkProof: the tools the model made or installed, one JSON file each in the app's private
 * storage; and the three tools that add them (create_tool, install_tool) or find them (tool_catalog).
 */
object CustomTools {
    /** The project's catalog of installable tools (darkproof/tools/ in the repository). */
    const val CATALOG_URL = "https://raw.githubusercontent.com/actudoran8-source/DarkProof-Intelligence/refs/heads/darkproof/main/darkproof/tools/index.json"
    private const val MAX_TOOLS = 50

    private val _changes = MutableStateFlow(0)
    val changes: StateFlow<Int> = _changes

    private fun dir(ctx: Context) = File(ctx.filesDir, "darkproof/tools").apply { mkdirs() }

    fun all(ctx: Context): List<CustomTool> = dir(ctx).listFiles { f -> f.name.endsWith(".json") }.orEmpty()
        .mapNotNull { f -> runCatching { CustomTool.parse(JSONObject(f.readText()), "") }.getOrNull() }
        .sortedBy { it.name }

    fun get(ctx: Context, name: String): CustomTool? = all(ctx).firstOrNull { it.name == name }

    @Synchronized
    fun save(ctx: Context, t: CustomTool) {
        val f = File(dir(ctx), "${t.name}.json")
        val tmp = File(dir(ctx), "${t.name}.json.tmp")
        tmp.writeText(t.toJson().toString(2))
        if (!tmp.renameTo(f)) {
            f.delete()
            tmp.renameTo(f)
        }
        _changes.value++
    }

    @Synchronized
    fun delete(ctx: Context, name: String) {
        File(dir(ctx), "$name.json").delete()
        _changes.value++
    }

    fun setEnabled(ctx: Context, name: String, on: Boolean) {
        get(ctx, name)?.let { save(ctx, it.copy(enabled = on)) }
    }

    /** create_tool: the model's own code, checked, shown to the person, saved on a yes. */
    fun create(ctx: Context, args: JSONObject): ToolResult = add(ctx, args, "written by the model in a chat")

    /** install_tool: a tool definition (JSON) from a URL, shown to the person with where it came from. */
    fun install(ctx: Context, url: String): ToolResult {
        val u = url.trim()
        if (!u.startsWith("https://") && !u.startsWith("http://")) return ToolResult(false, "Error: the url must be an http(s) link to a tool's JSON.")
        val page = try {
            Web.get(u, 200_000)
        } catch (t: Throwable) {
            return ToolResult(false, "Error: could not download $u: ${t.message}")
        }
        if (page.code >= 400) return ToolResult(false, "Error: HTTP ${page.code} from $u")
        val o = runCatching { JSONObject(page.body) }.getOrElse { return ToolResult(false, "Error: $u is not a tool's JSON definition.") }
        o.remove("enabled")
        o.remove("added")
        o.put("source", u)
        return add(ctx, o, u)
    }

    private fun add(ctx: Context, o: JSONObject, origin: String): ToolResult {
        val t = try {
            CustomTool.parse(o, origin)
        } catch (e: IllegalArgumentException) {
            return ToolResult(false, "Error: ${e.message}. Fix it and try again.")
        }
        ScriptRunner.check(t.code)?.let { return ToolResult(false, "Error: $it. Fix it and try again.") }
        val old = get(ctx, t.name)
        if (old == null && all(ctx).size >= MAX_TOOLS) {
            return ToolResult(false, "Error: there are already $MAX_TOOLS tools. The person can delete some in Settings > Tools.")
        }
        return when (ToolApprovals.ask(t, old, origin)) {
            true -> {
                save(ctx, t.copy(version = (old?.version ?: 0) + 1, enabled = true, added = System.currentTimeMillis(), source = origin))
                ToolResult(true, "The person approved it: the tool ${t.name} is ready. Call it by that name.")
            }
            false -> ToolResult(false, "The person declined the tool ${t.name}. Do not add it again; answer without it.")
            null -> ToolResult(false, "The person did not answer in time, so the tool ${t.name} was not added.")
        }
    }

    /** tool_catalog: the installable tools the project lists, filtered by [query]. */
    fun catalog(query: String): ToolResult {
        val page = try {
            Web.get(CATALOG_URL, 300_000)
        } catch (t: Throwable) {
            return ToolResult(false, "Error: the catalog could not be read: ${t.message}")
        }
        if (page.code >= 400) return ToolResult(false, "Error: the catalog answered HTTP ${page.code}.")
        val arr = runCatching { JSONObject(page.body).getJSONArray("tools") }.getOrElse { return ToolResult(false, "Error: the catalog does not parse.") }
        val words = query.lowercase().split(' ', ',').filter { it.length > 1 }
        val lines = (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }.filter { o ->
            words.isEmpty() || words.any { w -> o.optString("name").lowercase().contains(w) || o.optString("description").lowercase().contains(w) }
        }.map { o -> "- ${o.optString("name")}: ${o.optString("description")}\n  install_tool url: ${o.optString("url")}" }
        if (lines.isEmpty()) return ToolResult(true, "No tool in the catalog matches \"$query\". You can write one with create_tool.")
        return ToolResult(true, "Installable tools:\n" + lines.joinToString("\n"))
    }
}
