package id.senryuu.pcremote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import id.senryuu.pcremote.data.AppEntry
import id.senryuu.pcremote.data.AppRelease
import id.senryuu.pcremote.data.DiscoveredPc
import id.senryuu.pcremote.data.Discovery
import id.senryuu.pcremote.data.PcApi
import id.senryuu.pcremote.data.PcApiException
import id.senryuu.pcremote.data.PcPrefs
import id.senryuu.pcremote.data.PcStatusModel
import id.senryuu.pcremote.data.RunningProc
import id.senryuu.pcremote.data.SongResult
import id.senryuu.pcremote.data.Wol
import id.senryuu.pcremote.data.YtNow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.net.UnknownHostException

class PcState(private val scope: CoroutineScope, private val appContext: Context, val prefs: PcPrefs) {
    var configured by mutableStateOf(prefs.token.isNotBlank())
        private set
    var checking by mutableStateOf(false)
        private set
    var online by mutableStateOf(false)
        private set
    var status by mutableStateOf<PcStatusModel?>(null)
        private set
    var lastError by mutableStateOf<String?>(null)
        private set

    var quickApps by mutableStateOf<List<AppEntry>>(emptyList())
        private set
    var installedApps by mutableStateOf<List<AppEntry>>(emptyList())
        private set
    var appsLoading by mutableStateOf(false)
        private set
    var appsLoaded by mutableStateOf(false)
        private set

    var processes by mutableStateOf<List<RunningProc>>(emptyList())
        private set
    var processesLoading by mutableStateOf(false)
        private set
    var processesLoaded by mutableStateOf(false)
        private set

    var busyAction by mutableStateOf<String?>(null)
        private set
    var message by mutableStateOf<String?>(null)

    var discovering by mutableStateOf(false)
        private set
    var discovered by mutableStateOf<List<DiscoveredPc>>(emptyList())
        private set
    var discoverError by mutableStateOf<String?>(null)
        private set

    var musicResults by mutableStateOf<List<SongResult>>(emptyList())
        private set
    var musicQuery by mutableStateOf("")
        private set
    var musicLoading by mutableStateOf(false)
        private set
    var musicError by mutableStateOf<String?>(null)
        private set

    var ytNow by mutableStateOf<YtNow?>(null)
        private set
    var ytNowAt by mutableStateOf(0L)
        private set
    var ytLoading by mutableStateOf(false)
        private set
    var ytError by mutableStateOf<String?>(null)
        private set
    var ytBusy by mutableStateOf<String?>(null)
        private set
    private var ytFetching = false

    var autoCheckUpdates by mutableStateOf(prefs.autoCheckUpdates)
        private set
    var updateChecking by mutableStateOf(false)
        private set
    var updateChecked by mutableStateOf(false)
        private set
    var updateError by mutableStateOf<String?>(null)
        private set
    var updateRelease by mutableStateOf<AppRelease?>(null)
        private set
    var updateDownloading by mutableStateOf(false)
        private set
    var updateProgress by mutableStateOf(-1)
        private set
    var updateReadyFile by mutableStateOf<File?>(null)
        private set

    private fun api() = PcApi(prefs.baseUrl, prefs.token)

    private fun friendly(error: Throwable, host: String = prefs.host, port: Int = prefs.port): String = when {
        error is PcApiException -> error.message ?: "Request failed"
        error is UnknownHostException -> "Can't find \"$host\" — check the PC address"
        error is SocketTimeoutException -> "The PC agent at $host:$port did not respond (are the phone and PC on the same network?)"
        error.message?.contains("timed out", ignoreCase = true) == true -> "The PC agent at $host:$port did not respond"
        else -> "Can't reach the PC agent at $host:$port — check that it is running and the phone is on the same Wi-Fi/LAN"
    }

    fun clearMessage() {
        message = null
    }

    fun discover(onResult: (DiscoveredPc?) -> Unit = {}) {
        if (discovering) return
        discovering = true
        discoverError = null
        discovered = emptyList()
        scope.launch {
            val list = withContext(Dispatchers.IO) { Discovery.find(extraHost = prefs.host) }
            discovered = list
            discovering = false
            if (list.isEmpty()) {
                discoverError = "No PC found. Start PC Remote on the PC and keep the phone on the same Wi-Fi."
                onResult(null)
            } else {
                onResult(list.first())
            }
        }
    }

    fun connect(hostInput: String, portInput: String, tokenInput: String, macInput: String, onResult: (String?) -> Unit) {
        if (checking) return
        val cleanHost = hostInput.trim().removePrefix("http://").removePrefix("https://").trimEnd('/')
        val cleanPort = portInput.trim().toIntOrNull()
        val cleanToken = tokenInput.trim()
        if (cleanHost.isBlank()) { onResult("Enter the PC's IP address"); return }
        if (cleanHost.any { it.isWhitespace() } || cleanHost.contains('/')) { onResult("Enter only the IP address or host name, e.g. 192.168.0.9"); return }
        if (cleanPort == null || cleanPort !in 1..65535) { onResult("Enter a valid port (default 8787)"); return }
        if (cleanToken.isBlank()) { onResult("Enter the pairing code shown in the PC agent window"); return }
        val cleanMac = if (macInput.isBlank()) "" else Wol.normalizeMac(macInput)
        if (macInput.isNotBlank() && cleanMac.isEmpty()) { onResult("MAC address should look like 9C:6B:00:56:81:21"); return }

        checking = true
        scope.launch {
            var detectedMac = ""
            val error = withContext(Dispatchers.IO) {
                try {
                    detectedMac = PcApi("http://$cleanHost:$cleanPort", cleanToken).status().mac
                    null
                } catch (e: Exception) {
                    friendly(e, cleanHost, cleanPort)
                }
            }
            checking = false
            if (error != null) {
                onResult(error)
                return@launch
            }
            prefs.host = cleanHost
            prefs.port = cleanPort
            prefs.token = cleanToken
            prefs.mac = cleanMac.ifBlank { if (detectedMac.isBlank()) "" else Wol.normalizeMac(detectedMac) }
            resetUpdateState()
            configured = true
            refreshStatus()
            refreshApps(silent = true)
            onResult(null)
        }
    }

    fun disconnect() {
        prefs.clearConnection()
        configured = false
        online = false
        status = null
        lastError = null
        quickApps = emptyList()
        installedApps = emptyList()
        appsLoaded = false
        processes = emptyList()
        processesLoaded = false
        busyAction = null
        message = null
        musicResults = emptyList()
        musicQuery = ""
        musicError = null
        ytNow = null
        ytNowAt = 0L
        ytLoading = false
        ytError = null
        ytBusy = null
        resetUpdateState()
    }

    private fun resetUpdateState() {
        updateChecking = false
        updateChecked = false
        updateError = null
        updateRelease = null
        updateDownloading = false
        updateProgress = -1
        updateReadyFile = null
    }

    fun refreshStatus() {
        if (!configured) return
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { api().status() }
                status = result
                online = true
                lastError = null
            } catch (e: Exception) {
                online = false
                lastError = friendly(e)
            }
        }
    }

    fun refreshApps(silent: Boolean = false) {
        if (!configured || appsLoading) return
        appsLoading = true
        scope.launch {
            try {
                val (quick, apps) = withContext(Dispatchers.IO) { api().apps() }
                quickApps = quick
                installedApps = apps
                appsLoaded = true
                online = true
            } catch (e: Exception) {
                if (!silent) message = friendly(e)
            } finally {
                appsLoading = false
            }
        }
    }

    fun refreshProcesses(quiet: Boolean = false) {
        if (!configured || processesLoading) return
        processesLoading = true
        scope.launch {
            try {
                val list = withContext(Dispatchers.IO) { api().processes() }
                processes = list
                processesLoaded = true
                online = true
            } catch (e: Exception) {
                if (!quiet) message = friendly(e)
            } finally {
                processesLoading = false
            }
        }
    }

    private fun runAction(key: String, success: String, block: (PcApi) -> Unit) {
        if (busyAction != null) return
        busyAction = key
        scope.launch {
            try {
                withContext(Dispatchers.IO) { block(api()) }
                if (success.isNotEmpty()) message = success
            } catch (e: Exception) {
                message = friendly(e)
            } finally {
                busyAction = null
            }
        }
    }

    fun openApp(entry: AppEntry) {
        runAction("open:${entry.id}", "Opening ${entry.name}…") { it.openById(entry.id) }
    }

    fun launchTarget(target: String, label: String = target) {
        val clean = target.trim()
        if (clean.isBlank()) {
            message = "Type an app name, path or URI first"
            return
        }
        runAction("target:$clean", "Launching $label…") { it.openTarget(clean) }
    }

    fun closeProcess(proc: RunningProc, force: Boolean) {
        if (busyAction != null) return
        busyAction = "close:${proc.pid}"
        scope.launch {
            try {
                withContext(Dispatchers.IO) { api().close(proc.pid, proc.name, force) }
                message = if (force) "Force closed ${proc.label}" else "Closed ${proc.label}"
                processes = processes.filterNot { it.pid == proc.pid }
            } catch (e: Exception) {
                message = friendly(e)
            } finally {
                busyAction = null
                refreshProcesses(quiet = true)
            }
        }
    }

    fun chromeNewTab() {
        runAction("chrome:newtab", "Opened a new tab in Chrome") { it.chromeNewTab() }
    }

    fun searchSongs(raw: String) {
        val q = raw.trim()
        if (q.isBlank()) {
            message = "Type a song name first"
            return
        }
        if (musicLoading) return
        musicLoading = true
        musicError = null
        scope.launch {
            try {
                val list = withContext(Dispatchers.IO) { api().searchMusic(q) }
                musicResults = list
                musicQuery = q
                online = true
            } catch (e: Exception) {
                musicError = friendly(e)
            } finally {
                musicLoading = false
            }
        }
    }

    private fun applyYtNow(now: YtNow) {
        ytNow = now
        ytNowAt = SystemClock.elapsedRealtime()
        ytError = null
        online = true
    }

    fun refreshMusicNow(quiet: Boolean = false) {
        if (!configured || ytFetching) return
        ytFetching = true
        if (!quiet) ytLoading = true
        scope.launch {
            try {
                val now = withContext(Dispatchers.IO) { api().musicNow() }
                applyYtNow(now)
            } catch (e: Exception) {
                if (!quiet || ytNow == null) ytError = friendly(e)
            } finally {
                ytFetching = false
                ytLoading = false
            }
        }
    }

    fun musicControl(action: String, position: Double? = null, seconds: Double? = null) {
        if (!configured || ytBusy != null) return
        ytBusy = action
        scope.launch {
            try {
                withContext(Dispatchers.IO) { api().musicControl(action, position, seconds) }
                delay(300)
                while (ytFetching) delay(80)
                ytFetching = true
                try {
                    applyYtNow(withContext(Dispatchers.IO) { api().musicNow() })
                } catch (_: Exception) {
                } finally {
                    ytFetching = false
                }
            } catch (e: Exception) {
                message = friendly(e)
            } finally {
                ytBusy = null
            }
        }
    }

    fun playSong(song: SongResult, list: String? = null, index: Int = 0) {
        if (busyAction != null) return
        busyAction = "music:play:${song.id}"
        scope.launch {
            var started = false
            try {
                started = withContext(Dispatchers.IO) { api().musicPlay(song.id, list, index) }
                message = if (started) {
                    "Playing on PC: ${song.title.take(48)}"
                } else {
                    "Opened in Chrome — press play on the PC to start it"
                }
            } catch (e: Exception) {
                message = friendly(e)
            } finally {
                busyAction = null
            }
            if (started) {
                delay(2600)
                refreshMusicNow(quiet = true)
            }
        }
    }

    fun searchOnSpotify(raw: String) {
        val q = raw.trim()
        if (q.isBlank()) {
            message = "Type a song name first"
            return
        }
        val encoded = URLEncoder.encode(q, "UTF-8").replace("+", "%20")
        runAction("music:spotify", "Searching Spotify for \"$q\"…") { it.openTarget("spotify:search:$encoded") }
    }

    // Trackpad moves are high-frequency: send them without touching busyAction or the snackbar.
    fun pointerMove(dx: Int, dy: Int) {
        if (!configured || (dx == 0 && dy == 0)) return
        scope.launch {
            try {
                withContext(Dispatchers.IO) { api().mouseMove(dx, dy) }
            } catch (_: Exception) {
            }
        }
    }

    fun mouseClick(button: String = "left", count: Int = 1) {
        runAction("mouse:click", "") { it.mouseClick(button, count) }
    }

    fun mouseButton(down: Boolean, button: String = "left") {
        runAction(if (down) "mouse:down" else "mouse:up", "") { it.mouseButton(down, button) }
    }

    fun mouseScroll(amount: Int) {
        runAction("mouse:scroll:$amount", "") { it.mouseScroll(amount) }
    }

    fun typeText(text: String) {
        if (text.isEmpty()) return
        runAction("key:text", "Typed on PC") { it.typeText(text) }
    }

    fun pressKey(key: String, mods: List<String> = emptyList()) {
        runAction("key:$key", "") { it.pressKey(key, mods) }
    }

    fun media(action: String) {
        val label = when (action) {
            "playpause" -> "Play / Pause sent"
            "next" -> "Next track"
            "prev" -> "Previous track"
            "stop" -> "Stop sent"
            "mute" -> "Mute toggled"
            "voldown" -> "Volume down"
            "volup" -> "Volume up"
            else -> ""
        }
        runAction("media:$action", label) { it.media(action) }
    }

    fun openInChrome(url: String) {
        val clean = url.trim()
        if (clean.isBlank()) {
            message = "Enter a URL first"
            return
        }
        runAction("chrome:url", "Opening in Chrome…") { it.chromeOpen(clean) }
    }

    fun power(action: String) {
        val label = when (action) {
            "lock" -> "PC locked"
            "sleep" -> "PC is going to sleep"
            "restart" -> "Restarting in 5 seconds — tap Cancel to abort"
            "shutdown" -> "Shutting down in 5 seconds — tap Cancel to abort"
            "cancel" -> "Shutdown cancelled"
            else -> "Done"
        }
        runAction("power:$action", label) { it.power(action) }
        if (action == "restart" || action == "shutdown") {
            scope.launch {
                delay(6500)
                refreshStatus()
            }
        }
        if (action == "sleep") {
            scope.launch {
                delay(4000)
                refreshStatus()
            }
        }
    }

    fun wake() {
        val mac = prefs.mac
        if (mac.isBlank()) {
            message = "Add the PC's MAC address in Settings to use Wake-on-LAN"
            return
        }
        if (busyAction != null) return
        busyAction = "wake"
        scope.launch {
            val broadcast = Wol.subnetBroadcast(prefs.host)
            val ok = withContext(Dispatchers.IO) { Wol.send(mac, broadcast) }
            busyAction = null
            if (!ok) {
                message = "Could not send the wake packet"
                return@launch
            }
            message = "Wake packet sent — waiting for the PC…"
            repeat(7) {
                delay(3000)
                try {
                    val result = withContext(Dispatchers.IO) { api().status() }
                    status = result
                    online = true
                    lastError = null
                    message = "PC is online"
                    return@launch
                } catch (_: Exception) {
                }
            }
            message = "PC did not come online yet — Wake-on-LAN may be disabled in BIOS or Windows"
        }
    }

    fun changeAutoCheckUpdates(value: Boolean) {
        autoCheckUpdates = value
        prefs.autoCheckUpdates = value
    }

    fun checkAppUpdate(manual: Boolean = true) {
        if (!configured || updateChecking || updateDownloading) return
        updateChecking = true
        updateError = null
        scope.launch {
            try {
                val release = withContext(Dispatchers.IO) { api().latestApp() }
                updateRelease = release
                updateChecked = true
                online = true
                if (manual) {
                    message = when {
                        !release.available -> "No app build is published on the PC yet"
                        release.versionCode > BuildConfig.VERSION_CODE -> "Update available: ${release.versionName} (build ${release.versionCode})"
                        else -> "You're on the latest version"
                    }
                }
            } catch (error: Exception) {
                updateError = friendly(error)
                if (manual) message = updateError
            } finally {
                updateChecking = false
            }
        }
    }

    fun downloadAppUpdate() {
        val release = updateRelease ?: return
        if (!release.available || updateDownloading) return
        if (release.versionCode <= BuildConfig.VERSION_CODE) return
        updateError = null
        val dest = File(File(appContext.cacheDir, "updates"), "pc-remote-${release.versionCode}.apk")
        if (dest.exists() && release.size > 0 && dest.length() == release.size) {
            updateReadyFile = dest
            installAppUpdate()
            return
        }
        updateDownloading = true
        updateProgress = 0
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    dest.parentFile?.listFiles()?.forEach { file ->
                        if (file.name.startsWith("pc-remote-") && file != dest) file.delete()
                    }
                    api().downloadApp(release.url, dest) { done, total ->
                        updateProgress = if (total > 0) ((done * 100) / total).toInt().coerceIn(0, 100) else 0
                    }
                }
                updateReadyFile = dest
                updateProgress = 100
                installAppUpdate()
            } catch (error: Exception) {
                updateError = friendly(error)
                updateProgress = -1
            } finally {
                updateDownloading = false
            }
        }
    }

    fun installAppUpdate() {
        val file = updateReadyFile ?: return
        if (!file.exists()) {
            updateReadyFile = null
            updateError = "Update file is missing. Download it again."
            return
        }
        if (!appContext.packageManager.canRequestPackageInstalls()) {
            message = "Allow PC Remote to install apps, then tap Install update again"
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:${appContext.packageName}"),
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
            } catch (error: Exception) {
                updateError = "Could not open install permission settings"
            }
            return
        }
        try {
            val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (error: Exception) {
            updateError = error.message ?: "Could not start the installer"
        }
    }
}
