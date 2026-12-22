package id.senryuu.pcremote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.senryuu.pcremote.PcState
import id.senryuu.pcremote.data.RunningProc

@Composable
fun RunningScreen(state: PcState) {
    var pendingClose by remember { mutableStateOf<RunningProc?>(null) }
    val busy = state.busyAction != null

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Running apps",
            trailing = {
                IconButton(onClick = { state.refreshProcesses() }, enabled = !state.processesLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh running apps")
                }
            },
        )
        when {
            state.processesLoading && state.processes.isEmpty() -> LoadingRow("Checking open windows…")
            state.processes.isEmpty() -> Column(Modifier.padding(16.dp)) {
                SectionCard {
                    Text(
                        if (state.online) "No apps with open windows right now." else "PC is offline — start the agent on the PC and retry.",
                        color = TextMuted,
                        fontSize = 13.sp,
                    )
                }
                if (!state.online) {
                    Spacer(Modifier.padding(top = 10.dp))
                    ErrorCard(message = state.lastError ?: "PC agent not reachable", onRetry = { state.refreshProcesses() })
                }
            }
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    Text("${state.processes.size} open windows — tap one to close it", color = TextMuted, fontSize = 12.sp)
                }
                items(state.processes, key = { it.pid }) { proc ->
                    Surface(
                        color = Surface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !busy) { pendingClose = proc },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    proc.title,
                                    color = TextMain,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${proc.name}.exe · PID ${proc.pid}",
                                    color = TextMuted,
                                    fontSize = 12.sp,
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            IconButton(onClick = { pendingClose = proc }, enabled = !busy) {
                                Icon(Icons.Default.Close, contentDescription = "Close ${proc.label}", tint = Red)
                            }
                        }
                    }
                }
            }
        }
    }

    pendingClose?.let { proc ->
        AlertDialog(
            onDismissRequest = { pendingClose = null },
            title = { Text("Close ${proc.label}?") },
            text = {
                Text("Close asks the app to shut down normally (it may ask to save). Force close kills it immediately — unsaved work is lost.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingClose = null
                    state.closeProcess(proc, false)
                }) {
                    Text("Close", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    pendingClose = null
                    state.closeProcess(proc, true)
                }) {
                    Text("Force close", color = Red, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }
}
