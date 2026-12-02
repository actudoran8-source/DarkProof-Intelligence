package io.bigmoeonedge.app.tools

import android.Manifest
import android.content.ClipboardManager
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * DarkProof: the phone tools that read personal data: the location, the calendar (read-only) and
 * the clipboard. Each is off until the person switches it on in Settings > Tools, which also asks
 * Android for its permission; what they read goes only to the model on this phone.
 */
object PhoneTools {
    fun hasLocation(ctx: Context) = granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) || granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
    fun hasCalendar(ctx: Context) = granted(ctx, Manifest.permission.READ_CALENDAR)

    private fun granted(ctx: Context, p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED

    @Suppress("MissingPermission")
    fun location(ctx: Context): ToolResult {
        if (!hasLocation(ctx)) return ToolResult(false, "Error: location permission is not granted. The person can allow it in Settings > Tools.")
        val lm = ctx.getSystemService(LocationManager::class.java)
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= 31 && lm.hasProvider(LocationManager.FUSED_PROVIDER)) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION)) add(LocationManager.GPS_PROVIDER)
        }.filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) return ToolResult(false, "Error: location is switched off on this phone.")
        var loc: Location? = null
        if (Build.VERSION.SDK_INT >= 30) {
            val exec = Executors.newSingleThreadExecutor()
            try {
                for (p in providers) {
                    val latch = CountDownLatch(1)
                    val cancel = CancellationSignal()
                    runCatching { lm.getCurrentLocation(p, cancel, exec) { l -> loc = l; latch.countDown() } }.onFailure { latch.countDown() }
                    if (!latch.await(12, TimeUnit.SECONDS)) cancel.cancel()
                    if (loc != null) break
                }
            } finally {
                exec.shutdown()
            }
        }
        if (loc == null) {
            loc = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        }
        val l = loc ?: return ToolResult(false, "Error: the phone could not tell its location just now.")
        val age = (System.currentTimeMillis() - l.time) / 60_000
        val sb = StringBuilder()
        sb.append("Latitude %.4f, longitude %.4f".format(Locale.ROOT, l.latitude, l.longitude))
        if (l.hasAccuracy()) sb.append(" (within about ${l.accuracy.toInt()} m)")
        sb.append(", ").append(if (age <= 1) "just now" else "$age minutes ago").append('.')
        if (Geocoder.isPresent()) {
            runCatching {
                @Suppress("DEPRECATION")
                Geocoder(ctx, Locale.getDefault()).getFromLocation(l.latitude, l.longitude, 1)?.firstOrNull()
            }.getOrNull()?.let { a ->
                val parts = listOfNotNull(a.subLocality, a.locality ?: a.subAdminArea, a.adminArea, a.countryName).distinct()
                if (parts.isNotEmpty()) sb.append("\nPlace: ").append(parts.joinToString(", "))
            }
        }
        return ToolResult(true, sb.toString())
    }

    fun calendar(ctx: Context, daysAhead: Int, daysBack: Int, query: String): ToolResult {
        if (!hasCalendar(ctx)) return ToolResult(false, "Error: calendar permission is not granted. The person can allow it in Settings > Tools.")
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val begin = now - daysBack.coerceIn(0, 365) * day
        val end = now + daysAhead.coerceIn(0, 365) * day
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            ContentUris.appendId(it, begin)
            ContentUris.appendId(it, end)
        }.build()
        val cols = arrayOf(
            CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.EVENT_LOCATION, CalendarContract.Instances.CALENDAR_DISPLAY_NAME,
        )
        val zone = ZoneId.systemDefault()
        val dayFmt = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH)
        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
        val q = query.trim().lowercase(Locale.ROOT)
        val lines = ArrayList<String>()
        var total = 0
        ctx.contentResolver.query(uri, cols, null, null, CalendarContract.Instances.BEGIN + " ASC")?.use { c ->
            while (c.moveToNext()) {
                val title = c.getString(0).orEmpty().ifEmpty { "(no title)" }
                val where = c.getString(4).orEmpty()
                if (q.isNotEmpty() && !title.lowercase(Locale.ROOT).contains(q) && !where.lowercase(Locale.ROOT).contains(q)) continue
                total++
                if (lines.size >= 60) continue
                val allDay = c.getInt(3) == 1
                // An all-day event's times are midnights in UTC: its date is read there.
                val b = Instant.ofEpochMilli(c.getLong(1)).atZone(if (allDay) ZoneOffset.UTC else zone)
                val e = Instant.ofEpochMilli(c.getLong(2)).atZone(if (allDay) ZoneOffset.UTC else zone)
                val whenText = if (allDay) "${b.format(dayFmt)} (all day)" else "${b.format(dayFmt)} ${b.format(timeFmt)}-${e.format(timeFmt)}"
                lines += buildString {
                    append("- ").append(whenText).append(": ").append(title)
                    if (where.isNotEmpty()) append(" @ ").append(where)
                    c.getString(5)?.takeIf { it.isNotEmpty() }?.let { append(" [").append(it).append(']') }
                }
            }
        } ?: return ToolResult(false, "Error: the calendar could not be read.")
        val span = "from ${Instant.ofEpochMilli(begin).atZone(zone).format(dayFmt)} to ${Instant.ofEpochMilli(end).atZone(zone).format(dayFmt)}"
        if (lines.isEmpty()) return ToolResult(true, "No events $span" + if (q.isNotEmpty()) " matching \"$query\"." else ".")
        val more = if (total > lines.size) "\n(${total - lines.size} more not shown: narrow the days or the query)" else ""
        return ToolResult(true, "Events $span (${ZoneId.systemDefault()}):\n" + lines.joinToString("\n") + more)
    }

    /** Android lets the app on screen read the clipboard: asked on the main thread, which it is when a chat is open. */
    fun clipboard(ctx: Context): ToolResult {
        var text: String? = null
        val latch = CountDownLatch(1)
        Handler(Looper.getMainLooper()).post {
            try {
                val cm = ctx.getSystemService(ClipboardManager::class.java)
                text = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
            } catch (_: Throwable) {
            } finally {
                latch.countDown()
            }
        }
        latch.await(3, TimeUnit.SECONDS)
        val t = text?.takeIf { it.isNotBlank() }
            ?: return ToolResult(false, "The clipboard is empty, or Android did not let the app read it (the app must be open on screen).")
        return ToolResult(true, if (t.length > 8000) t.take(8000) + "\n[... cut at 8000 of ${t.length} characters]" else t)
    }
}
