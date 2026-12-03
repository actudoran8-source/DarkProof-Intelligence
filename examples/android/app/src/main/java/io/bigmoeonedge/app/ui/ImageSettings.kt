package io.bigmoeonedge.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.bigmoeonedge.app.chat.ImageDetail
import io.bigmoeonedge.app.chat.ImageDetailPrefs
import io.bigmoeonedge.app.engine.Engine

/**
 * DarkProof: Settings > Images: how much of a photo the model reads. Less detail answers sooner;
 * more reads finer print. The photo's size applies to the next one attached; the engine's cap at
 * the model's next load (the card offers Reload when the loaded model has another one).
 */
@Composable
fun ImagesSection(open: Boolean, onToggle: () -> Unit) {
    val ctx = LocalContext.current
    val tick by ImageDetailPrefs.changes.collectAsStateWithLifecycle()
    val current = remember(tick) { ImageDetailPrefs.get(ctx) }
    BmoeCard(padding = 12.dp) {
        Column(Modifier.fillMaxWidth().clickable(onClick = onToggle)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Images", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Text(current.label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(8.dp))
                Text(if (open) "v" else ">", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Hint("How much of a photo the model reads: less detail answers sooner, more reads finer print.")
        }
        if (!open) return@BmoeCard
        for (d in ImageDetail.entries) {
            Row(
                Modifier.fillMaxWidth()
                    .selectable(selected = d == current, role = Role.RadioButton) {
                        if (d != current) {
                            ImageDetailPrefs.set(ctx, d)
                            Engine.applyImageDetail()
                        }
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = d == current, onClick = null)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (d == ImageDetail.DEFAULT) "${d.label} (recommended)" else d.label, fontSize = 15.sp)
                    Text(d.help, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Hint("Applies to the next photo you attach. A model already loaded keeps the detail it was loaded with until it is reloaded.")
        // The engine's cap is per load: offer the reload right here when the loaded model has another one.
        val engine by Engine.state.collectAsStateWithLifecycle()
        val scope = rememberCoroutineScope()
        if (engine.ready && engine.config?.reloadKeys?.contains("image-max-tokens") == true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("The loaded model still reads images at the earlier detail.", fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton(shape = Corner, onClick = { scope.launch { Engine.load(null) } }) { Text("Reload now") }
            }
        }
    }
}
