package io.bigmoeonedge.app.tools

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** DarkProof: what a tool call gives the model: its text, and whether it is an error. */
data class ToolResult(val ok: Boolean, val text: String)

/**
 * DarkProof: the tools the app serves to the engine (ToolServer). Their names and descriptions are
 * prefilled on every new conversation, so they are short; what a call returns says the rest.
 */
object Tools {
    fun list(): JSONArray = JSONArray()
        .put(
            tool(
                "web_search",
                "Search the web. Returns the top results, each with title, URL and snippet. Read one in full with web_fetch.",
                JSONObject()
                    .put("query", prop("string", "What to search for"))
                    .put("max_results", prop("integer", "How many results, 1 to 10 (default 6)")),
                "query",
            ),
        )
        .put(
            tool(
                "web_fetch",
                "Read a web page as plain text.",
                JSONObject()
                    .put("url", prop("string", "The page's http or https URL"))
                    .put("max_chars", prop("integer", "Most characters to return, 500 to 10000 (default 6000)")),
                "url",
            ),
        )
        .put(
            tool(
                "device_info",
                "This phone: model, chip, Android version, memory, storage, battery, network, local date and time.",
                JSONObject(),
            ),
        )

    fun call(ctx: Context?, name: String, args: JSONObject): ToolResult = try {
        when (name) {
            "web_search" -> Web.search(args.optString("query"), args.optInt("max_results", 6))
            "web_fetch" -> Web.fetch(args.optString("url"), args.optInt("max_chars", 6000))
            "device_info" -> if (ctx == null) ToolResult(false, "Error: no device here") else DeviceInfo.read(ctx)
            else -> ToolResult(false, "Error: there is no tool $name")
        }
    } catch (t: Throwable) {
        ToolResult(false, "Error: ${t.message ?: t.javaClass.simpleName}")
    }

    private fun prop(type: String, description: String) = JSONObject().put("type", type).put("description", description)

    private fun tool(name: String, description: String, props: JSONObject, vararg required: String) = JSONObject()
        .put("name", name)
        .put("description", description)
        .put(
            "inputSchema", JSONObject()
                .put("type", "object")
                .put("properties", props)
                .put("required", JSONArray(required.toList())),
        )
}
