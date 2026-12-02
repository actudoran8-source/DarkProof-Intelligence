package io.bigmoeonedge.app.tools

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** DarkProof: the web tools' parsers and the tool server's protocol, without a network. */
class WebToolsTest {
    private val ddg = """
        <div class="result results_links results_links_deep web-result ">
          <h2 class="result__title">
            <a rel="nofollow" class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fwww.example.com%2Fa%2Db&amp;rut=abc">Fun <b>things</b> &amp; more</a>
          </h2>
          <a class="result__snippet" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fwww.example.com%2Fa%2Db&amp;rut=abc">Discover 25 <b>fun</b> things you&#x27;re able to do.</a>
        </div>
        <div class="result results_links result--ad">
          <a rel="nofollow" class="result__a" href="https://duckduckgo.com/y.js?ad_domain=x.com">Advert</a>
        </div>
        <div class="result">
          <a rel="nofollow" class="result__a" href="//duckduckgo.com/l/?uddg=https%3A%2F%2Fen.wikipedia.org%2Fwiki%2FPhone&amp;rut=d">Phone - Wikipedia</a>
        </div>
    """.trimIndent()

    @Test fun duckDuckGoResultsAreParsedWithoutAdverts() {
        val hits = Web.parseDuckDuckGo(ddg)
        assertEquals(2, hits.size)
        assertEquals("Fun things & more", hits[0].title)
        assertEquals("https://www.example.com/a-b", hits[0].url)
        assertEquals("Discover 25 fun things you're able to do.", hits[0].snippet)
        assertEquals("https://en.wikipedia.org/wiki/Phone", hits[1].url)
        assertEquals("", hits[1].snippet)
    }

    @Test fun pagesBecomeReadableText() {
        val html = """<html><head><title>A &amp; B</title><script>var x = "<p>no</p>";</script></head>
            <body><nav><a href="/">Home</a></nav><h1>Heading</h1><p>First&nbsp;para.</p><ul><li>one</li><li>two</li></ul>
            <footer>footer text</footer></body></html>"""
        val (title, text) = Web.htmlToText(html)
        assertEquals("A & B", title)
        assertTrue(text, text.contains("Heading"))
        assertTrue(text, text.contains("First para."))
        assertTrue(text, text.contains("- one") && text.contains("- two"))
        assertFalse(text, text.contains("no") && text.contains("var x"))
        assertFalse(text, text.contains("footer text"))
        assertFalse(text, text.contains("Home"))
    }

    @Test fun entitiesDecode() {
        assertEquals("it's — “quoted” & 😀", Web.decodeEntities("it&#39;s &mdash; &ldquo;quoted&rdquo; &amp; &#x1F600;"))
        assertEquals("&bogus;", Web.decodeEntities("&bogus;"))
    }

    @Test fun localAddressesAreNotRead() {
        assertFalse(Web.isPublicHost("localhost"))
        assertFalse(Web.isPublicHost("127.0.0.1"))
        assertFalse(Web.isPublicHost("192.168.1.13"))
        assertFalse(Web.isPublicHost("10.0.0.1"))
        assertFalse(Web.isPublicHost("169.254.1.1"))
        assertFalse(Web.isPublicHost("100.64.0.1"))
        assertFalse(Web.isPublicHost("::1"))
        assertTrue(Web.isPublicHost("93.184.215.14"))
    }

    @Test fun theToolServerSpeaksMcp() {
        val init = ToolServer.handle(null, JSONObject("""{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2024-11-05"}}"""))!!
        assertEquals("2024-11-05", init.getJSONObject("result").getString("protocolVersion"))
        assertNull(ToolServer.handle(null, JSONObject("""{"jsonrpc":"2.0","method":"notifications/initialized"}""")))
        val list = ToolServer.handle(null, JSONObject("""{"jsonrpc":"2.0","id":2,"method":"tools/list"}"""))!!
        val names = list.getJSONObject("result").getJSONArray("tools").let { a -> (0 until a.length()).map { a.getJSONObject(it).getString("name") } }
        assertEquals(listOf("web_search", "web_fetch", "device_info", "tool_catalog", "install_tool", "create_tool"), names)
        val bad = ToolServer.handle(null, JSONObject("""{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"web_fetch","arguments":{"url":"http://127.0.0.1:8765/"}}}"""))!!
        assertTrue(bad.getJSONObject("result").getBoolean("isError"))
        val unknown = ToolServer.handle(null, JSONObject("""{"jsonrpc":"2.0","id":4,"method":"nope"}"""))!!
        assertEquals(-32601, unknown.getJSONObject("error").getInt("code"))
    }
}
