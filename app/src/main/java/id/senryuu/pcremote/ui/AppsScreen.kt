package id.senryuu.pcremote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.senryuu.pcremote.PcState
import id.senryuu.pcremote.data.AppEntry

@Composable
fun AppsScreen(state: PcState) {
    var query by rememberSaveable { mutableStateOf("") }
    var custom by rememberSaveable { mutableStateOf("") }
    val busy = state.busyAction != null
    val filtered = remember(state.installedApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.installedApps
        else state.installedApps.filter { it.name.lowercase().contains(q) || it.subtitle.lowercase().contains(q) }
    }

    Column(Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Apps",
            trailing = {
                IconButton(onClick = { state.refreshApps() }, enabled = !state.appsLoading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh apps")
                }
            },
        )
        Column(Modifier.padding(horizontal = 16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search installed apps") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = custom,
                    onValueChange = { custom = it },
                    placeholder = { Text("Run anything: notepad.exe, C:\\Tools\\app.exe, ms-settings:") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = {
                        if (custom.isNotBlank() && !busy) {
                            state.launchTarget(custom.trim())
                            custom = ""
                        }
                    }),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                )
                Button(
                    onClick = {
                        state.launchTarget(custom.trim())
                        custom = ""
                    },
                    enabled = custom.isNotBlank() && !busy,
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Run", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (state.quickApps.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.quickApps, key = { it.id }) { entry ->
                    OutlinedButton(
                        onClick = { state.openApp(entry) },
                        enabled = !busy,
                        modifier = Modifier.height(40.dp),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(entry.name, fontSize = 13.sp, maxLines = 1)
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        when {
            state.appsLoading && state.installedApps.isEmpty() -> LoadingRow("Reading Start Menu apps…")
            state.installedApps.isEmpty() -> Column(Modifier.padding(16.dp)) {
                ErrorCard(
                    message = if (state.online) "No Start Menu apps found on the PC." else "PC is offline — start the agent on the PC and retry.",
                    onRetry = { state.refreshApps() },
                )
            }
            filtered.isEmpty() -> Text(
                "No apps match \"${query.trim()}\"",
                color = TextMuted,
                fontSize = 13.sp,
                modifier = Modifier.padding(16.dp),
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    Text("${filtered.size} installed app${if (filtered.size == 1) "" else "s"} — tap to open", color = TextMuted, fontSize = 12.sp)
                }
                items(filtered, key = { it.id }) { entry ->
                    AppRow(entry, enabled = !busy, onClick = { state.openApp(entry) })
                }
            }
        }
    }
}

@Composable
private fun AppRow(entry: AppEntry, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        color = Surface,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Apps, contentDescription = null, tint = Blue, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.name,
                    color = TextMain,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.subtitle.isNotBlank()) {
                    Text(
                        entry.subtitle,
                        color = TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.PlayArrow, contentDescription = "Open", tint = TextMuted, modifier = Modifier.size(20.dp))
        }
    }
}
