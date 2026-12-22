package id.senryuu.pcremote.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.senryuu.pcremote.PcState

private data class QuickTarget(val label: String, val target: String, val icon: ImageVector)

private val QUICK_TARGETS = listOf(
    QuickTarget("Notepad", "notepad.exe", Icons.Default.Edit),
    QuickTarget("Calculator", "calc.exe", Icons.Default.Calculate),
    QuickTarget("File Explorer", "explorer.exe", Icons.Default.Folder),
    QuickTarget("Terminal", "cmd.exe", Icons.Default.Terminal),
)

@Composable
fun HomeScreen(state: PcState) {
    var url by rememberSaveable { mutableStateOf("") }
    var confirmPower by remember { mutableStateOf<String?>(null) }
    val busy = state.busyAction != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(bottom = 16.dp),
    ) {
        ScreenHeader(
            title = "PC Remote",
            trailing = {
                StatusPill(
                    text = if (state.online) "Online" else "Offline",
                    color = if (state.online) Green else Red,
                )
            },
        )
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard("This PC") {
                val status = state.status
                if (state.online && status != null) {
                    InfoRow("Computer", status.name)
                    InfoRow("User", status.user)
                    InfoRow("Agent", "v${status.version} · up ${formatUptime(status.uptimeSeconds)}")
                    InfoRow("Chrome", if (status.chromeRunning) "Running" else "Not running")
                } else {
                    Text(
                        "Can't reach the PC agent at ${state.prefs.baseUrl}",
                        color = TextMain,
                        fontSize = 13.sp,
                    )
                    val detail = state.lastError
                    if (detail != null && !detail.startsWith("Can't reach the PC agent")) {
                        Spacer(Modifier.height(2.dp))
                        Text(detail, color = TextMuted, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { state.refreshStatus() },
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retry")
                        }
                        if (state.prefs.mac.isNotBlank()) {
                            Button(
                                onClick = { state.wake() },
                                enabled = !busy,
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(Icons.Default.Power, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (state.busyAction == "wake") "Waking…" else "Wake PC")
                            }
                        }
                    }
                }
            }

            SectionCard("Chrome") {
                Button(
                    onClick = { state.chromeNewTab() },
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("New tab", fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Open a URL in Chrome") },
                    placeholder = { Text("example.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        if (url.isNotBlank() && !busy) {
                            state.openInChrome(url)
                            url = ""
                        }
                    }),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        state.openInChrome(url)
                        url = ""
                    },
                    enabled = url.isNotBlank() && !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open in Chrome")
                }
            }

            SectionCard("Quick open") {
                QUICK_TARGETS.chunked(2).forEachIndexed { index, rowItems ->
                    if (index > 0) Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowItems.forEach { item ->
                            OutlinedButton(
                                onClick = { state.launchTarget(item.target, item.label) },
                                enabled = !busy,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(item.icon, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(item.label, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            SectionCard("Power") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerButton("Lock", Icons.Default.Lock, Blue, enabled = !busy) { state.power("lock") }
                    PowerButton("Sleep", Icons.Default.Bedtime, Purple, enabled = !busy) { confirmPower = "sleep" }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PowerButton("Restart", Icons.Default.RestartAlt, Amber, enabled = !busy) { confirmPower = "restart" }
                    PowerButton("Shut down", Icons.Default.PowerSettingsNew, Red, enabled = !busy) { confirmPower = "shutdown" }
                }
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { state.power("cancel") },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Cancel a pending restart or shutdown", fontSize = 13.sp)
                }
            }
        }
    }

    confirmPower?.let { action ->
        val title: String
        val body: String
        val confirmLabel: String
        when (action) {
            "sleep" -> {
                title = "Sleep PC?"
                body = if (state.prefs.mac.isNotBlank()) {
                    "The PC goes to sleep. Use Wake PC on this screen to wake it again — Wake-on-LAN has to be enabled in the PC's BIOS and network adapter."
                } else {
                    "The PC goes to sleep. Add its MAC address in Settings first if you want to wake it from this app."
                }
                confirmLabel = "Sleep"
            }
            "restart" -> {
                title = "Restart PC?"
                body = "The PC restarts in 5 seconds. Save your work first."
                confirmLabel = "Restart"
            }
            else -> {
                title = "Shut down PC?"
                body = "The PC shuts down in 5 seconds. You can cancel during the countdown from this screen (or use Cancel on the PC)."
                confirmLabel = "Shut down"
            }
        }
        AlertDialog(
            onDismissRequest = { confirmPower = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                TextButton(onClick = {
                    confirmPower = null
                    state.power(action)
                }) {
                    Text(confirmLabel, color = Red, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmPower = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun RowScope.PowerButton(
    label: String,
    icon: ImageVector,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .weight(1f)
            .height(46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
