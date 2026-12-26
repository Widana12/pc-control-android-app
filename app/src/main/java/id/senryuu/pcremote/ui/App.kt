package id.senryuu.pcremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.sp
import id.senryuu.pcremote.PcState
import kotlinx.coroutines.delay

private data class Tab(val id: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("home", "Remote", Icons.Default.Computer),
    Tab("control", "Control", Icons.Default.TouchApp),
    Tab("music", "Music", Icons.Default.MusicNote),
    Tab("apps", "Apps", Icons.Default.Apps),
    Tab("running", "Running", Icons.Default.List),
    Tab("settings", "Settings", Icons.Default.Settings),
)

@Composable
fun PcRemoteApp(state: PcState) {
    PcRemoteTheme {
        val snackbarHostState = remember { SnackbarHostState() }
        var tab by rememberSaveable { mutableStateOf("home") }

        LaunchedEffect(state.message) {
            val msg = state.message ?: return@LaunchedEffect
            snackbarHostState.showSnackbar(msg, withDismissAction = true, duration = SnackbarDuration.Short)
            state.clearMessage()
        }

        // Keep the connection status fresh while paired.
        LaunchedEffect(state.configured) {
            if (!state.configured) return@LaunchedEffect
            while (true) {
                state.refreshStatus()
                delay(5000)
            }
        }

        // Refresh the open-window list while the Running tab is visible.
        LaunchedEffect(tab, state.configured) {
            if (!state.configured || tab != "running") return@LaunchedEffect
            state.refreshProcesses()
            while (true) {
                delay(4000)
                state.refreshProcesses(quiet = true)
            }
        }

        // Follow YouTube in Chrome while the Music tab is visible.
        LaunchedEffect(tab, state.configured) {
            if (!state.configured || tab != "music") return@LaunchedEffect
            state.refreshMusicNow()
            while (true) {
                delay(2500)
                state.refreshMusicNow(quiet = true)
            }
        }

        // Load the Start Menu app list the first time the Apps tab opens.
        LaunchedEffect(tab, state.configured) {
            if (!state.configured || tab != "apps") return@LaunchedEffect
            if (!state.appsLoaded) state.refreshApps()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Bg),
        ) {
            if (!state.configured) {
                ConnectScreen(state)
            } else {
                Scaffold(
                    containerColor = Bg,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(containerColor = Surface) {
                            TABS.forEach { item ->
                                NavigationBarItem(
                                    selected = tab == item.id,
                                    onClick = { tab = item.id },
                                    icon = { Icon(item.icon, contentDescription = item.label) },
                                    label = { Text(item.label, fontSize = 10.sp, maxLines = 1, softWrap = false) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Blue,
                                        selectedTextColor = Blue,
                                        indicatorColor = Blue.copy(alpha = 0.16f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                )
                            }
                        }
                    },
                ) { padding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                    ) {
                        when (tab) {
                            "home" -> HomeScreen(state)
                            "control" -> ControlScreen(state)
                            "music" -> MusicScreen(state)
                            "apps" -> AppsScreen(state)
                            "running" -> RunningScreen(state)
                            "settings" -> SettingsScreen(state, onDisconnected = { tab = "home" })
                        }
                    }
                }
            }
        }
    }
}
