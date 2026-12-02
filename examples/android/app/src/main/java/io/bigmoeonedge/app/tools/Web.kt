package io.bigmoeonedge.app.tools

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.Inet6Address
import java.net.InetAddress
import java.net.URL
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.Charset
import java.util.Locale

/**
 * DarkProof: the web tools, in plain Java networking so the parsers run in JVM unit tests too.
 * Search is DuckDuckGo's HTML page (no key, no account), with Wikipedia's search as the fallback
 * when it answers nothing; a page read follows redirects itself so that no hop reaches this phone
 * or its local network.
 */
object Web {
    private const val UA =
        "Mozilla/5.0 (Linux; Android 16; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36"
    private const val PAGE_LIMIT = 3_000_000
    private const val MAX_REDIRECTS = 5

    data class Hit(val title: String, val url: String, val snippet: String)

    class Page(val code: Int, val type: String, val body: String, val url: String)

    fun search(query: String, maxResults: Int): ToolResult {
        val q = query.trim()
        if (q.isEmpty()) return ToolResult(false, "Error: the query is empty.")
        val n = maxResults.coerceIn(1, 10)
        var hits = runCatching { duckDuckGo(q) }.getOrDefault(emptyList())
        var source = "DuckDuckGo"
        if (hits.isEmpty()) {
            hits = runCatching { wikipedia(q) }.getOrDefault(emptyList())
            source = "Wikipedia (the web search answered nothing)"
        }
        if (hits.isEmpty()) return ToolResult(false, "No results: the search could not be reached, or found nothing. Try other words.")
        return ToolResult(true, format(hits.take(n), source))
    }

    internal fun format(hits: List<Hit>, source: String): String = buildString {
        append("Results from ").append(source).append(":\n")
        hits.forEachIndexed { i, h ->
            append(i + 1).append(". ").append(h.title).append('\n')
            append("   ").append(h.url).append('\n')
            if (h.snippet.isNotEmpty()) append("   ").append(h.snippet).append('\n')
        }
    }.trimEnd()

    private fun duckDuckGo(q: String): List<Hit> =
        parseDuckDuckGo(get("https://html.duckduckgo.com/html/?q=" + enc(q), 1_000_000).body)

    private val ddgLink = Regex("""<a[^>]+class="result__a"[^>]+href="([^"]+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
    private val ddgSnippet = Regex("""class="result__snippet"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)

    internal fun parseDuckDuckGo(html: String): List<Hit> {
        val links = ddgLink.findAll(html).toList()
        val out = ArrayList<Hit>()
        for ((i, m) in links.withIndex()) {
            val end = if (i + 1 < links.size) links[i + 1].range.first else html.length
            val snippet = ddgSnippet.find(html.substring(m.range.last + 1, end))?.groupValues?.get(1)?.let(::inline).orEmpty()
            val url = ddgTarget(decodeEntities(m.groupValues[1])) ?: continue
            if (url.contains("duckduckgo.com/y.js")) continue // an advert
            if (out.any { it.url == url }) continue
            out += Hit(inline(m.groupValues[2]), url, snippet)
        }
        return out
    }

    /** The result's own URL, out of DuckDuckGo's redirect (`//duckduckgo.com/l/?uddg=<url>&...`). */
    private fun ddgTarget(href: String): String? {
        val h = if (href.startsWith("//")) "https:$href" else href
        val q = h.substringAfter('?', "")
        for (pair in q.split('&')) {
            if (pair.startsWith("uddg=")) return URLDecoder.decode(pair.substring(5), "UTF-8").takeIf { it.startsWith("http") }
        }
        return h.takeIf { it.startsWith("http") && !it.contains("duckduckgo.com/l/") }
    }

    private fun wikipedia(q: String): List<Hit> {
        val lang = Locale.getDefault().language.takeIf { it.length == 2 } ?: "en"
        val hits = wikipediaIn("en", q)
        return if (hits.isEmpty() && lang != "en") wikipediaIn(lang, q) else hits
    }

    private fun wikipediaIn(lang: String, q: String): List<Hit> {
        val p = get("https://$lang.wikipedia.org/w/api.php?action=query&list=search&format=json&srlimit=8&srsearch=" + enc(q), 500_000)
        val arr = JSONObject(p.body).optJSONObject("query")?.optJSONArray("search") ?: return emptyList()
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val title = o.optString("title")
            Hit("$title - Wikipedia", "https://$lang.wikipedia.org/wiki/" + enc(title.replace(' ', '_')), inline(o.optString("snippet")))
        }
    }

    fun fetch(url: String, maxChars: Int): ToolResult {
        val u = runCatching { URL(url.trim()) }.getOrNull() ?: return ToolResult(false, "Error: not a URL: $url")
        if (u.protocol != "http" && u.protocol != "https") return ToolResult(false, "Error: only http and https pages are read.")
        val p = get(u.toString(), PAGE_LIMIT)
        if (p.code >= 400) return ToolResult(false, "Error: HTTP ${p.code} from ${p.url}")
        val type = p.type.lowercase(Locale.ROOT)
        val (title, text) = when {
            type.contains("html") || (type.isEmpty() && p.body.trimStart().startsWith("<")) -> htmlToText(p.body)
            type.startsWith("text/") || type.contains("json") || type.contains("xml") -> "" to p.body.trim()
            else -> return ToolResult(false, "Error: ${p.url} is ${type.ifEmpty { "not text" }}, which web_fetch does not read.")
        }
        val n = maxChars.coerceIn(500, 10_000)
        val cut = if (text.length > n) text.take(n) + "\n[... cut at $n of ${text.length} characters]" else text
        return ToolResult(true, buildString {
            if (title.isNotEmpty()) append("Title: ").append(title).append('\n')
            append("URL: ").append(p.url).append("\n\n").append(cut.ifEmpty { "(the page has no text)" })
        })
    }

    /** A GET that follows redirects itself, refusing any hop to this device or its network. */
    fun get(start: String, limit: Int): Page {
        var url = URL(start)
        for (hop in 0..MAX_REDIRECTS) {
            if (!isPublicHost(url.host)) throw IOException("${url.host} is on this device or the local network, which is not read")
            val c = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("User-Agent", UA)
                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/json;q=0.9,text/plain;q=0.8,*/*;q=0.5")
                setRequestProperty("Accept-Language", Locale.getDefault().toLanguageTag() + ",en;q=0.8")
            }
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location") ?: throw IOException("HTTP $code without a Location")
                    url = URL(url, loc)
                    continue
                }
                val type = c.contentType.orEmpty()
                val stream = (if (code >= 400) c.errorStream else c.inputStream) ?: return Page(code, type, "", url.toString())
                val bytes = stream.use { readCapped(it, limit) }
                return Page(code, type, String(bytes, charsetOf(type, bytes)), url.toString())
            } finally {
                c.disconnect()
            }
        }
        throw IOException("more than $MAX_REDIRECTS redirects")
    }

    internal fun isPublicHost(host: String): Boolean {
        if (host.isEmpty() || host.equals("localhost", ignoreCase = true)) return false
        val addrs = runCatching { InetAddress.getAllByName(host) }.getOrElse { return true } // the connect will say it
        return addrs.none { a ->
            a.isLoopbackAddress || a.isAnyLocalAddress || a.isLinkLocalAddress || a.isSiteLocalAddress || a.isMulticastAddress ||
                (a is Inet6Address && (a.address[0].toInt() and 0xfe) == 0xfc) || // fc00::/7, unique local
                (a.address.size == 4 && (a.address[0].toInt() and 0xff) == 100 && (a.address[1].toInt() and 0xc0) == 64) // 100.64/10
        }
    }

    private fun readCapped(input: InputStream, limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(16_384)
        while (out.size() < limit) {
            val n = input.read(buf, 0, minOf(buf.size, limit - out.size()))
            if (n < 0) break
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun charsetOf(type: String, bytes: ByteArray): Charset {
        val named = Regex("charset=([\\w.:-]+)", RegexOption.IGNORE_CASE).find(type)?.groupValues?.get(1)
            ?: Regex("<meta[^>]+charset=[\"']?([\\w.:-]+)", RegexOption.IGNORE_CASE)
                .find(String(bytes, 0, minOf(bytes.size, 4096), Charsets.ISO_8859_1))?.groupValues?.get(1)
        return named?.let { runCatching { Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8
    }

    private val ic = setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    private val titleRe = Regex("<title[^>]*>(.*?)</title>", ic)
    private val mainRe = Regex("<(main|article)\\b[^>]*>(.*?)</\\1\\s*>", ic)
    private val commentRe = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
    private val dropRe = Regex(
        "<(script|style|noscript|svg|template|iframe|head|nav|footer|aside|form|button|select|canvas)\\b[^>]*>.*?</\\1\\s*>", ic,
    )
    private val breakRe = Regex(
        "<(br|hr|/p|/div|/li|/h[1-6]|/tr|/section|/article|/header|/blockquote|/pre|/table|/ul|/ol|/dd|/dt)\\b[^>]*>",
        RegexOption.IGNORE_CASE,
    )
    private val itemRe = Regex("<li\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val headRe = Regex("<h[1-6]\\b[^>]*>", RegexOption.IGNORE_CASE)
    private val cellRe = Regex("</t[dh]\\s*>", RegexOption.IGNORE_CASE)
    private val tagRe = Regex("<[^>]+>")
    private val spaceRe = Regex("[ \\t\\u00A0\\u200B]+")

    /** A page's title and its readable text: the main part when it marks one, without scripts, menus and footers. */
    internal fun htmlToText(html: String): Pair<String, String> {
        val title = titleRe.find(html)?.groupValues?.get(1)?.let(::inline).orEmpty()
        var s = commentRe.replace(html, " ")
        mainRe.find(s)?.groupValues?.get(2)?.let { if (it.length > 500) s = it }
        s = dropRe.replace(s, " ")
        s = breakRe.replace(s, "\n")
        s = itemRe.replace(s, "\n- ")
        s = headRe.replace(s, "\n\n")
        s = cellRe.replace(s, " | ")
        s = tagRe.replace(s, " ")
        s = decodeEntities(s)
        val lines = s.lines().map { spaceRe.replace(it, " ").trim() }
        val out = StringBuilder()
        var blank = 0
        for (l in lines) {
            if (l.isEmpty() || l == "-" || l == "|") {
                blank++
                continue
            }
            if (out.isNotEmpty()) out.append(if (blank > 1) "\n\n" else "\n")
            out.append(l)
            blank = 0
        }
        return title to out.toString()
    }

    /** A fragment of HTML (a title, a snippet) as one line of text. */
    internal fun inline(html: String): String = spaceRe.replace(decodeEntities(tagRe.replace(html, "")).replace('\n', ' '), " ").trim()

    private val entityRe = Regex("&(#[0-9]{1,7}|#[xX][0-9a-fA-F]{1,6}|[a-zA-Z]{2,8});")
    private val named = mapOf(
        "amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ", "ndash" to "–", "mdash" to "—",
        "hellip" to "…", "lsquo" to "‘", "rsquo" to "’", "ldquo" to "“", "rdquo" to "”", "laquo" to "«", "raquo" to "»",
        "copy" to "©", "reg" to "®", "trade" to "™", "deg" to "°", "middot" to "·", "bull" to "•", "euro" to "€", "pound" to "£",
        "times" to "×", "eacute" to "é", "egrave" to "è", "aacute" to "á", "oacute" to "ó", "uuml" to "ü", "ouml" to "ö", "auml" to "ä",
    )

    internal fun decodeEntities(s: String): String = entityRe.replace(s) { m ->
        val e = m.groupValues[1]
        when {
            e.startsWith("#x") || e.startsWith("#X") -> e.substring(2).toIntOrNull(16)?.let(::codePoint)
            e.startsWith("#") -> e.substring(1).toIntOrNull()?.let(::codePoint)
            else -> named[e]
        } ?: m.value
    }

    private fun codePoint(c: Int): String? = if (Character.isValidCodePoint(c) && c != 0) String(Character.toChars(c)) else null

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
}
