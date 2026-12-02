package io.bigmoeonedge.app.tools

import android.content.Context
import android.system.Os
import android.util.Log
import io.bigmoeonedge.app.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.Executors
import kotlin.concurrent.thread

/**
 * DarkProof: the app's own tools (web search, a page read, the device), served to the engine as an
 * MCP server over HTTP on loopback (server/mcp_http.h). The engine may not start programs on a
 * phone, so the tools that need the network or Android's APIs live here, in the app's process, and
 * the engine calls them like any MCP server, named in its `mcp.json` as trusted (they only read:
 * no approval card) and unprefixed (`web_search`, not `phone_web_search`).
 *
 * Every request must carry the key written into that file: loopback is reachable by every app on
 * the phone, and the file is the app's own (0600), like the engine's API key.
 */
object ToolServer {
    private const val TAG = "dp-tools"
    private const val SERVER_NAME = "phone"
    private const val MAX_BODY = 1_000_000
    private const val MODE_OWNER_RW = 0x180 // 0600

    @Volatile private var socket: ServerSocket? = null
    @Volatile private var key: String = ""
    private val pool = Executors.newCachedThreadPool { r -> Thread(r, "dp-tool").apply { isDaemon = true } }

    /**
     * Listening, once per app process, and named in [dataDir]`/mcp.json` for the engine to read at
     * its start. When it cannot listen the file is removed, so the engine starts without tools
     * rather than with a dead server.
     */
    @Synchronized
    fun ensure(ctx: Context, dataDir: File) {
        val config = File(dataDir, "mcp.json")
        try {
            var s = socket
            if (s == null || s.isClosed) {
                s = ServerSocket(0, 16, InetAddress.getByName("127.0.0.1"))
                key = randomKey()
                socket = s
                val app = ctx.applicationContext
                val listening = s
                thread(name = "dp-tools-accept", isDaemon = true) {
                    while (!listening.isClosed) {
                        val c = try { listening.accept() } catch (_: Throwable) { break }
                        pool.execute { serve(app, c) }
                    }
                }
            }
            val cfg = JSONObject().put(
                "mcpServers", JSONObject().put(
                    SERVER_NAME, JSONObject()
                        .put("url", "http://127.0.0.1:${s.localPort}/mcp")
                        .put("headers", JSONObject().put("Authorization", "Bearer $key"))
                        .put("trust", "read")
                        .put("prefix", false)
                        // A call may wait for the person to approve a new tool (ToolApprovals).
                        .put("timeout_ms", 300_000),
                ),
            )
            config.delete()
            config.createNewFile()
            Os.chmod(config.absolutePath, MODE_OWNER_RW)
            config.writeText(cfg.toString(2))
        } catch (t: Throwable) {
            Log.e(TAG, "the tool server could not start; the engine runs without tools", t)
            config.delete()
        }
    }

    private fun randomKey(): String {
        val b = ByteArray(24).also { SecureRandom().nextBytes(it) }
        return b.joinToString("") { "%02x".format(it) }
    }

    private fun serve(ctx: Context, sock: Socket) {
        try {
            sock.use { s ->
                s.soTimeout = 30_000
                val input = BufferedInputStream(s.getInputStream())
                val out = s.getOutputStream()
                val request = readLine(input) ?: return
                val headers = HashMap<String, String>()
                while (true) {
                    val l = readLine(input) ?: return
                    if (l.isEmpty()) break
                    val i = l.indexOf(':')
                    if (i > 0) headers[l.substring(0, i).trim().lowercase()] = l.substring(i + 1).trim()
                }
                val parts = request.split(' ')
                if (parts.size < 2 || parts[0] != "POST" || !parts[1].startsWith("/mcp")) return respond(out, 404, "")
                if (headers["authorization"] != "Bearer $key") return respond(out, 401, "")
                val len = headers["content-length"]?.toIntOrNull() ?: return respond(out, 411, "")
                if (len !in 0..MAX_BODY) return respond(out, 413, "")
                if (headers["expect"].equals("100-continue", ignoreCase = true)) {
                    out.write("HTTP/1.1 100 Continue\r\n\r\n".toByteArray(Charsets.ISO_8859_1))
                    out.flush()
                }
                val body = ByteArray(len)
                var read = 0
                while (read < len) {
                    val n = input.read(body, read, len - read)
                    if (n < 0) break
                    read += n
                }
                val msg = runCatching { JSONObject(String(body, 0, read, Charsets.UTF_8)) }.getOrNull()
                    ?: return respond(out, 400, "")
                val reply = handle(ctx, msg) ?: return respond(out, 202, "")
                respond(out, 200, reply.toString())
            }
        } catch (t: Throwable) {
            Log.w(TAG, "a tool request failed", t)
        }
    }

    /** One JSON-RPC message; null for a notification, which is answered with 202 and no body. */
    internal fun handle(ctx: Context?, m: JSONObject): JSONObject? {
        if (!m.has("id") || m.isNull("id")) return null
        val method = m.optString("method")
        val reply = JSONObject().put("jsonrpc", "2.0").put("id", m.get("id"))
        val params = m.optJSONObject("params") ?: JSONObject()
        return when (method) {
            "initialize" -> reply.put(
                "result", JSONObject()
                    .put("protocolVersion", params.optString("protocolVersion").ifEmpty { "2024-11-05" })
                    .put("capabilities", JSONObject().put("tools", JSONObject()))
                    .put("serverInfo", JSONObject().put("name", "darkproof-phone").put("version", BuildConfig.VERSION_NAME)),
            )
            "ping" -> reply.put("result", JSONObject())
            "tools/list" -> reply.put("result", JSONObject().put("tools", Tools.list(ctx)))
            "tools/call" -> {
                val r = Tools.call(ctx, params.optString("name"), params.optJSONObject("arguments") ?: JSONObject())
                reply.put(
                    "result", JSONObject()
                        .put("content", JSONArray().put(JSONObject().put("type", "text").put("text", r.text)))
                        .put("isError", !r.ok),
                )
            }
            else -> reply.put("error", JSONObject().put("code", -32601).put("message", "method not found: $method"))
        }
    }

    private fun readLine(input: InputStream): String? {
        val b = StringBuilder()
        while (true) {
            val c = input.read()
            if (c < 0) return if (b.isEmpty()) null else b.toString()
            if (c == '\n'.code) break
            if (c != '\r'.code) b.append(c.toChar())
            if (b.length > 16_384) return null
        }
        return b.toString()
    }

    private fun respond(out: OutputStream, code: Int, body: String) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val reason = when (code) {
            200 -> "OK"; 202 -> "Accepted"; 400 -> "Bad Request"; 401 -> "Unauthorized"; 404 -> "Not Found"
            411 -> "Length Required"; 413 -> "Payload Too Large"; else -> "Error"
        }
        val head = "HTTP/1.1 $code $reason\r\nContent-Type: application/json\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n"
        out.write(head.toByteArray(Charsets.ISO_8859_1))
        out.write(bytes)
        out.flush()
    }
}
