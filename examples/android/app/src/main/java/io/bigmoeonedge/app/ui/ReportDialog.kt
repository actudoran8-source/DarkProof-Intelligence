package io.bigmoeonedge.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.bigmoeonedge.app.data.Reports
import io.bigmoeonedge.app.engine.Engine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** DarkProof: flag an answer as offensive or wrong, without leaving the app (Reports). */
@Composable
fun ReportDialog(answer: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf(Reports.REASONS.first()) }
    var note by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = { Text("Report this answer") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("What is wrong with it?", fontSize = 13.sp)
                Reports.REASONS.forEach { r ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = reason == r, onClick = { reason = r }).padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = reason == r, onClick = { reason = r })
                        Text(r, fontSize = 14.sp)
                    }
                }
                OutlinedTextField(
                    value = note, onValueChange = { note = it.take(1000) }, label = { Text("Details (optional)") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 5,
                )
                Hint("The report includes this answer's text and the model's name, and nothing else from your chats.")
            }
        },
        confirmButton = {
            Button(enabled = !sending, shape = Corner, colors = primaryButtonColors(), onClick = {
                sending = true
                scope.launch {
                    val model = Engine.state.value.info?.model?.name.orEmpty()
                    val out = withContext(Dispatchers.IO) { Reports.submit(ctx, reason, note, answer, model) }
                    when (out) {
                        Reports.Outcome.Sent -> Toast.makeText(ctx, "Thank you: the report was sent.", Toast.LENGTH_SHORT).show()
                        Reports.Outcome.Kept -> Toast.makeText(ctx, "Thank you: the report was saved.", Toast.LENGTH_SHORT).show()
                        is Reports.Outcome.Email -> runCatching { ctx.startActivity(out.intent) }
                            .onFailure { Toast.makeText(ctx, "Saved; no e-mail app to send it with.", Toast.LENGTH_SHORT).show() }
                        is Reports.Outcome.Failed -> Toast.makeText(ctx, "Saved, but not sent: ${out.why}", Toast.LENGTH_LONG).show()
                    }
                    sending = false
                    onDismiss()
                }
            }) { Text(if (sending) "Sending…" else "Send report") }
        },
        dismissButton = { TextButton(enabled = !sending, onClick = onDismiss) { Text("Cancel") } },
    )
}
