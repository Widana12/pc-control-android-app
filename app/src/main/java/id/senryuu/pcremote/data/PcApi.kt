package id.senryuu.pcremote.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class PcApiException(message: String) : Exception(message)

class PcApi(private val baseUrl: String, private val token: String) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .callTimeout(35, TimeUnit.SECONDS)
        .build()

    private fun request(method: String, path: String, body: JSONObject? = null): JSONObject {
        val builder = Request.Builder()
            .url(baseUrl.trimEnd('/') + path)
            .header("X-PC-Token", token)
        if (method == "POST") {
            builder.post((body ?: JSONObject()).toString().toRequestBody(JSON))
        } else {
            builder.get()
        }
        client.newCall(builder.build()).execute().use { response ->
            val text = response.body?.string().orEmpty()
            val json = try {
                JSONObject(text)
            } catch (error: Exception) {
                JSONObject().put("ok", false).put("error", "Unexpected reply from the PC agent (${response.code})")
            }
            if (!response.isSuccessful || !json.optBoolean("ok", false)) {
                val message = json.optString("error").ifBlank { "Request failed (${response.code})" }
                throw PcApiException(message)
            }
            return json
        }
    }

    fun status(): PcStatusModel {
        val json = request("GET", "/api/status")
        return PcStatusModel(
            name = json.optString("name", "PC"),
            user = json.optString("user", ""),
            version = json.optString("version", ""),
            chromeRunning = json.optBoolean("chromeRunning", false),
            uptimeSeconds = json.optLong("uptimeSeconds", 0),
            mac = json.optString("mac", ""),
        )
    }

    fun apps(): Pair<List<AppEntry>, List<AppEntry>> {
        val json = request("GET", "/api/apps")
        val quick = parseEntries(json.optJSONArray("quick"), withSubtitle = false)
        val apps = parseEntries(json.optJSONArray("apps"), withSubtitle = true)
        return quick to apps
    }

    private fun parseEntries(array: org.json.JSONArray?, withSubtitle: Boolean): List<AppEntry> {
        if (array == null) return emptyList()
        val out = ArrayList<AppEntry>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val id = item.optString("id")
            val name = item.optString("name")
            if (id.isBlank() || name.isBlank()) continue
            out.add(AppEntry(id, name, if (withSubtitle) item.optString("subtitle", "") else ""))
        }
        return out
    }

    fun processes(): List<RunningProc> {
        val json = request("GET", "/api/processes")
        val array = json.optJSONArray("processes") ?: return emptyList()
        val out = ArrayList<RunningProc>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val pid = item.optInt("pid", 0)
            val name = item.optString("name")
            if (pid <= 0 || name.isBlank()) continue
            out.add(RunningProc(pid, name, item.optString("title", "")))
        }
        return out
    }

    fun openById(id: String) {
        request("POST", "/api/open", JSONObject().put("id", id))
    }

    fun openTarget(target: String) {
        request("POST", "/api/open", JSONObject().put("target", target))
    }

    fun close(pid: Int, name: String, force: Boolean) {
        request("POST", "/api/close", JSONObject().put("pid", pid).put("name", name).put("force", force))
    }

    fun chromeNewTab() {
        request("POST", "/api/chrome/newtab")
    }

    fun chromeOpen(url: String) {
        request("POST", "/api/chrome/open", JSONObject().put("url", url))
    }

    fun power(action: String) {
        request("POST", "/api/power", JSONObject().put("action", action))
    }

    fun mouseMove(dx: Int, dy: Int) {
        request("POST", "/api/input/mouse", JSONObject().put("type", "move").put("dx", dx).put("dy", dy))
    }

    fun mouseClick(button: String = "left", count: Int = 1) {
        request("POST", "/api/input/mouse", JSONObject().put("type", "click").put("button", button).put("count", count))
    }

    fun mouseButton(down: Boolean, button: String = "left") {
        request("POST", "/api/input/mouse", JSONObject().put("type", if (down) "down" else "up").put("button", button))
    }

    fun mouseScroll(amount: Int) {
        request("POST", "/api/input/mouse", JSONObject().put("type", "scroll").put("amount", amount))
    }

    fun typeText(text: String) {
        request("POST", "/api/input/key", JSONObject().put("type", "text").put("text", text))
    }

    fun pressKey(key: String, mods: List<String> = emptyList()) {
        val modArray = org.json.JSONArray()
        mods.forEach { modArray.put(it) }
        request("POST", "/api/input/key", JSONObject().put("type", "key").put("key", key).put("mods", modArray))
    }

    fun media(action: String) {
        request("POST", "/api/media", JSONObject().put("action", action))
    }

    fun searchMusic(query: String): List<SongResult> {
        val json = request("GET", "/api/music/search?q=" + URLEncoder.encode(query, "UTF-8"))
        val array = json.optJSONArray("results") ?: return emptyList()
        val out = ArrayList<SongResult>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val id = item.optString("id")
            val title = item.optString("title")
            if (id.isBlank() || title.isBlank()) continue
            out.add(
                SongResult(
                    id = id,
                    title = title,
                    channel = item.optString("channel", ""),
                    duration = item.optString("duration", ""),
                    views = item.optString("views", ""),
                    url = item.optString("url", "https://www.youtube.com/watch?v=$id"),
                )
            )
        }
        return out
    }

    fun musicPlay(id: String, list: String? = null, index: Int = 0): Boolean {
        val body = JSONObject().put("id", id)
        if (!list.isNullOrBlank()) body.put("list", list)
        if (index > 0) body.put("index", index)
        val json = request("POST", "/api/music/play", body)
        return json.optBoolean("started", false)
    }

    fun musicNow(): YtNow {
        val json = request("GET", "/api/music/now")
        if (!json.optBoolean("active", false)) {
            return YtNow(active = false, playing = false, status = "", title = "", artist = "", videoId = "", listId = "", position = 0.0, duration = 0.0, mix = null, upNext = null, canNext = false, canPrev = false, canSeek = false)
        }
        val mixJson = json.optJSONObject("mix")
        val mix = mixJson?.let { m ->
            val array = m.optJSONArray("items")
            val items = ArrayList<YtItem>()
            if (array != null) {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    val title = item.optString("title")
                    if (id.isBlank() || title.isBlank()) continue
                    items.add(
                        YtItem(
                            id = id,
                            title = title,
                            channel = item.optString("channel", ""),
                            duration = item.optString("duration", ""),
                            index = item.optInt("index", 0),
                            current = item.optBoolean("current", false),
                        )
                    )
                }
            }
            YtMix(
                id = m.optString("id", ""),
                title = m.optString("title", ""),
                items = items,
            )
        }
        val upNext = json.optJSONObject("upNext")?.let { u ->
            val id = u.optString("id")
            val title = u.optString("title")
            if (id.isBlank() || title.isBlank()) null else YtItem(
                id = id,
                title = title,
                channel = u.optString("channel", ""),
                duration = u.optString("duration", ""),
                index = u.optInt("index", 0),
                current = false,
            )
        }
        return YtNow(
            active = true,
            playing = json.optBoolean("playing", false),
            status = json.optString("status", ""),
            title = json.optString("title", ""),
            artist = json.optString("artist", ""),
            videoId = json.optString("videoId", ""),
            listId = json.optString("listId", ""),
            position = json.optDouble("position", 0.0).let { if (it.isNaN()) 0.0 else it },
            duration = json.optDouble("duration", 0.0).let { if (it.isNaN()) 0.0 else it },
            mix = mix,
            upNext = upNext,
            canNext = json.optBoolean("canNext", false),
            canPrev = json.optBoolean("canPrev", false),
            canSeek = json.optBoolean("canSeek", false),
        )
    }

    fun musicControl(action: String, position: Double? = null, seconds: Double? = null) {
        val body = JSONObject().put("action", action)
        if (position != null) body.put("position", position)
        if (seconds != null) body.put("seconds", seconds)
        request("POST", "/api/music/control", body)
    }

    fun latestApp(): AppRelease = parseAppRelease(request("GET", "/api/app/latest"))

    fun downloadApp(path: String, dest: File, onProgress: (Long, Long) -> Unit) {
        val url = if (path.startsWith("http://") || path.startsWith("https://")) path else baseUrl.trimEnd('/') + path
        val builder = Request.Builder()
            .url(url)
            .header("X-PC-Token", token)
        val response = try {
            // The APK is ~17 MB; give the transfer its own, longer timeouts.
            client.newBuilder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .callTimeout(180, TimeUnit.SECONDS)
                .build()
                .newCall(builder.build())
                .execute()
        } catch (error: IOException) {
            throw PcApiException("Can't reach the PC agent at $baseUrl")
        }
        response.use { result ->
            if (!result.isSuccessful) {
                val text = result.body?.string().orEmpty()
                val message = try {
                    JSONObject(text).optString("error", "")
                } catch (error: Exception) {
                    ""
                }
                throw PcApiException(message.ifBlank { "Download failed (HTTP ${result.code})" })
            }
            val body = result.body ?: throw PcApiException("Empty download")
            val total = body.contentLength().takeIf { it > 0 } ?: -1L
            dest.parentFile?.mkdirs()
            val temp = File(dest.parentFile, dest.name + ".part")
            var lastPercent = -1
            body.byteStream().use { input ->
                FileOutputStream(temp).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var done = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        done += read
                        val percent = if (total > 0) ((done * 100) / total).toInt() else 0
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(done, total)
                        }
                    }
                }
            }
            if (dest.exists()) dest.delete()
            if (!temp.renameTo(dest)) {
                temp.delete()
                throw PcApiException("Could not save update file")
            }
            onProgress(dest.length(), dest.length())
        }
    }

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
    }
}

data class PcStatusModel(
    val name: String,
    val user: String,
    val version: String,
    val chromeRunning: Boolean,
    val uptimeSeconds: Long,
    val mac: String = "",
)

data class AppEntry(
    val id: String,
    val name: String,
    val subtitle: String = "",
)

data class RunningProc(
    val pid: Int,
    val name: String,
    val title: String,
) {
    // UWP windows are all hosted by ApplicationFrameHost, so the window title is the better label.
    val label: String
        get() = title.ifBlank { name }.let { if (it.length > 44) it.take(44).trimEnd() + "…" else it }
}

data class SongResult(
    val id: String,
    val title: String,
    val channel: String,
    val duration: String,
    val views: String,
    val url: String,
)

data class YtItem(
    val id: String,
    val title: String,
    val channel: String,
    val duration: String,
    val index: Int = 0,
    val current: Boolean = false,
)

data class YtMix(
    val id: String,
    val title: String,
    val items: List<YtItem>,
)

data class YtNow(
    val active: Boolean,
    val playing: Boolean,
    val status: String,
    val title: String,
    val artist: String,
    val videoId: String,
    val listId: String,
    val position: Double,
    val duration: Double,
    val mix: YtMix?,
    val upNext: YtItem?,
    val canNext: Boolean,
    val canPrev: Boolean,
    val canSeek: Boolean,
)

fun isTransportError(error: Throwable): Boolean = error !is PcApiException && error is IOException

data class AppRelease(
    val available: Boolean,
    val versionCode: Int,
    val versionName: String,
    val size: Long,
    val notes: String,
    val publishedAt: String,
    val url: String,
)

private fun parseAppRelease(json: JSONObject) = AppRelease(
    available = json.optBoolean("available", false),
    versionCode = json.optInt("versionCode", 0),
    versionName = json.optString("versionName", ""),
    size = json.optLong("size", 0L),
    notes = json.optString("notes", ""),
    publishedAt = json.optString("publishedAt", ""),
    url = json.optString("url", "/api/app/download"),
)
