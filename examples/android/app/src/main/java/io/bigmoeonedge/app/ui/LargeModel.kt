package io.bigmoeonedge.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * DarkProof: a model so much larger than the phone's memory that every word is read from storage.
 * DeepSeek-V4.1-Flash (233 GB) on a 15 GB phone writes about one word a second, keeps the storage and
 * the processor busy for minutes, and a phone used meanwhile stalls. Said before the wait, not after.
 */
data class LargeModel(val gb: Long, val times: Int) {
    companion object {
        /** Read from storage for most of every word past this many times the memory. */
        const val TIMES = 4
        private val SHARD = Regex("-(\\d{5})-of-(\\d{5})\\.gguf$")

        /** The model at [path] (all its shards) against [ramMib]; null when it is not that large. */
        fun of(path: String, ramMib: Long): LargeModel? {
            if (ramMib <= 0 || path.isEmpty()) return null
            val bytes = runCatching { modelBytes(File(path)) }.getOrDefault(0L)
            val times = (bytes / (ramMib * 1024 * 1024)).toInt()
            return if (times >= TIMES) LargeModel(bytes / 1_000_000_000, times) else null
        }

        /** One file, or every shard of a split model (`-00001-of-00005.gguf`). */
        fun modelBytes(f: File): Long {
            val m = SHARD.find(f.name) ?: return f.length()
            val stem = f.name.substring(0, m.range.first)
            val n = m.groupValues[2]
            val dir = f.parentFile ?: return f.length()
            return dir.listFiles { x -> x.name.startsWith("$stem-") && x.name.endsWith("-of-$n.gguf") }
                ?.sumOf { it.length() } ?: f.length()
        }
    }
}

@Composable
fun LargeModelNote(m: LargeModel) {
    BmoeCard(padding = 12.dp) {
        Column(Modifier.fillMaxWidth()) {
            Text("Very large model: please wait", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(
                "This model is ${m.gb} GB, about ${m.times} times this phone's memory, so it is read from storage " +
                    "for every word: expect around one word a second. Leave the phone alone while it answers; " +
                    "using other apps now slows it further and can make the phone stall. " +
                    "Web tools add minutes: every page it reads is read word by word too.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
