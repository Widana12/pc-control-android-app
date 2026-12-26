package id.senryuu.pcremote.ui

import android.os.SystemClock
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.senryuu.pcremote.PcState
import id.senryuu.pcremote.data.SongResult
import id.senryuu.pcremote.data.YtItem
import id.senryuu.pcremote.data.YtMix
import id.senryuu.pcremote.data.YtNow
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun MusicScreen(state: PcState) {
    var query by rememberSaveable { mutableStateOf("") }
    val busy = state.busyAction != null
    val focus = LocalFocusManager.current
    val submit: () -> Unit = {
        if (query.isNotBlank() && !state.musicLoading && !busy) {
            state.searchSongs(query)
            focus.clearFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(bottom = 16.dp),
    ) {
        ScreenHeader("Music")
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NowPlayingCard(state)

            val now = state.ytNow
            val mix = now?.mix
            if (now != null && now.active && mix != null && mix.items.isNotEmpty()) {
                MixPlaylistCard(state, mix, now, busy)
            }

            SectionCard("Search a song") {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Song or artist") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = submit,
                        enabled = query.isNotBlank() && !state.musicLoading && !busy,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Search YouTube", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            state.searchOnSpotify(query)
                            focus.clearFocus()
                        },
                        enabled = query.isNotBlank() && !busy,
                        modifier = Modifier.height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Spotify", fontSize = 13.sp, maxLines = 1)
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap a YouTube result to play it in Chrome on the PC. Spotify opens the Spotify app with the same search.",
                    color = TextMuted,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }

            when {
                state.musicLoading -> SectionCard { LoadingRow("Searching YouTube…") }
                state.musicError != null -> ErrorCard(
                    message = state.musicError ?: "",
                    onRetry = { state.searchSongs(state.musicQuery.ifBlank { query }) },
                )
                state.musicQuery.isNotBlank() && state.musicResults.isEmpty() -> SectionCard {
                    Text(
                        "No songs found for \"${state.musicQuery}\". Try a different spelling or artist.",
                        color = TextMuted,
                        fontSize = 13.sp,
                    )
                }
                state.musicResults.isNotEmpty() -> SectionCard("YouTube results · ${state.musicResults.size}") {
                    state.musicResults.forEachIndexed { index, song ->
                        if (index > 0) {
                            HorizontalDivider(color = Outline.copy(alpha = 0.6f), thickness = 1.dp, modifier = Modifier.padding(vertical = 2.dp))
                        }
                        SongRow(song, enabled = !busy, onClick = { state.playSong(song) })
                    }
                }
                else -> SectionCard {
                    Text(
                        "Type a song or artist above and tap Search YouTube. The PC opens the song in Chrome; use the player above to pause, seek or skip.",
                        color = TextMuted,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun NowPlayingCard(state: PcState) {
    val now = state.ytNow
    val error = state.ytError
    if (now == null) {
        if (error != null) {
            ErrorCard(message = error, onRetry = { state.refreshMusicNow() })
        } else {
            SectionCard("Now playing") { LoadingRow("Checking YouTube on the PC…") }
        }
        return
    }
    if (!now.active) {
        SectionCard("Now playing") {
            Text(
                "Nothing is playing in Chrome on the PC right now. Start a YouTube video there, or search below to play one from here.",
                color = TextMuted,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }
        return
    }
    SectionCard(
        title = "Now playing",
        trailing = { StatusPill(if (now.playing) "Playing" else "Paused", if (now.playing) Green else Amber) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(SurfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = Blue, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    now.title.ifBlank { "Unknown title" },
                    color = TextMain,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (now.artist.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        now.artist,
                        color = TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        val dur = now.duration
        val seekable = now.canSeek && dur > 0
        var dragPos by remember { mutableStateOf<Float?>(null) }
        var clock by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
        LaunchedEffect(now.playing, now.videoId) {
            if (!now.playing) return@LaunchedEffect
            while (true) {
                clock = SystemClock.elapsedRealtime()
                delay(500)
            }
        }
        val livePos = if (now.playing) {
            now.position + (clock - state.ytNowAt).coerceAtLeast(0L) / 1000.0
        } else {
            now.position
        }
        val shownPos = if (dur > 0) livePos.coerceIn(0.0, dur) else livePos.coerceAtLeast(0.0)

        if (dur > 0) {
            Spacer(Modifier.height(8.dp))
            Slider(
                value = (dragPos ?: shownPos.toFloat()).coerceIn(0f, dur.toFloat()),
                onValueChange = { if (seekable) dragPos = it },
                onValueChangeFinished = {
                    val target = dragPos
                    dragPos = null
                    if (target != null && seekable && state.ytBusy == null) {
                        state.musicControl("seek", position = target.toDouble())
                    }
                },
                enabled = seekable && state.ytBusy == null,
                valueRange = 0f..dur.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = Blue,
                    activeTrackColor = Blue,
                    inactiveTrackColor = Outline,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatClock(dragPos?.toDouble() ?: shownPos), color = TextMuted, fontSize = 12.sp)
                Text(formatClock(dur), color = TextMuted, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(6.dp))
        val idle = state.ytBusy == null
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { state.musicControl("prev") },
                enabled = idle && now.canPrev,
            ) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous track", modifier = Modifier.size(30.dp))
            }
            IconButton(
                onClick = { state.musicControl("skip", seconds = -10.0) },
                enabled = idle && seekable,
            ) {
                Icon(Icons.Default.Replay10, contentDescription = "Back 10 seconds", modifier = Modifier.size(28.dp))
            }
            FilledIconButton(
                onClick = { state.musicControl("toggle") },
                enabled = idle,
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = Blue,
                    contentColor = Bg,
                    disabledContainerColor = Blue.copy(alpha = 0.4f),
                    disabledContentColor = Bg,
                ),
            ) {
                Icon(
                    if (now.playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (now.playing) "Pause" else "Play",
                    modifier = Modifier.size(32.dp),
                )
            }
            IconButton(
                onClick = { state.musicControl("skip", seconds = 10.0) },
                enabled = idle && seekable,
            ) {
                Icon(Icons.Default.Forward10, contentDescription = "Forward 10 seconds", modifier = Modifier.size(28.dp))
            }
            IconButton(
                onClick = { state.musicControl("next") },
                enabled = idle && now.canNext,
            ) {
                Icon(Icons.Default.SkipNext, contentDescription = "Next track", modifier = Modifier.size(30.dp))
            }
        }

        val upNext = now.upNext
        if (upNext != null && upNext.id != now.videoId) {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = Outline.copy(alpha = 0.6f), thickness = 1.dp)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = state.busyAction == null) {
                        state.playSong(upNext.toSong(), list = now.listId.ifBlank { null }, index = upNext.index)
                    }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "UP NEXT",
                        color = TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        upNext.title,
                        color = TextMain,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val meta = listOf(upNext.channel, upNext.duration).filter { it.isNotBlank() }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(meta, color = TextMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.PlayArrow, contentDescription = "Play next track", tint = Blue, modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun MixPlaylistCard(state: PcState, mix: YtMix, now: YtNow, busy: Boolean) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val items = mix.items
    val currentIndex = items.indexOfFirst { it.current || it.id == now.videoId }
    val pageSize = 8
    val visible: List<Pair<Int, YtItem>> = if (expanded || items.size <= pageSize) {
        items.mapIndexed { index, item -> index to item }
    } else {
        val start = (currentIndex - 1).coerceIn(0, (items.size - pageSize).coerceAtLeast(0))
        items.drop(start).take(pageSize).mapIndexed { offset, item -> (start + offset) to item }
    }
    val listForPlay = now.listId.ifBlank { mix.id }

    SectionCard("Mix playlist · ${items.size} tracks") {
        if (mix.title.isNotBlank()) {
            Text(
                mix.title,
                color = TextMain,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
        }
        Text(
            "Tap a track to play it from the queue on the PC.",
            color = TextMuted,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(4.dp))
        Column {
            visible.forEachIndexed { position, (index, item) ->
                if (position > 0) {
                    HorizontalDivider(color = Outline.copy(alpha = 0.5f), thickness = 1.dp)
                }
                val isCurrent = item.current || item.id == now.videoId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !busy && !isCurrent) {
                            state.playSong(item.toSong(), list = listForPlay.ifBlank { null }, index = item.index)
                        }
                        .padding(vertical = 8.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${item.index.takeIf { it > 0 } ?: (index + 1)}",
                        color = if (isCurrent) Blue else TextMuted,
                        fontSize = 12.sp,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.width(26.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            item.title,
                            color = if (isCurrent) Blue else TextMain,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = listOf(item.channel, item.duration).filter { it.isNotBlank() }.joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Spacer(Modifier.height(1.dp))
                            Text(
                                meta,
                                color = TextMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (isCurrent) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.GraphicEq,
                            contentDescription = "Now playing",
                            tint = Blue,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
        if (items.size > pageSize) {
            Spacer(Modifier.height(2.dp))
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (expanded) "Show fewer tracks" else "Show all ${items.size} tracks",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

private fun YtItem.toSong() = SongResult(
    id = id,
    title = title,
    channel = channel,
    duration = duration,
    views = "",
    url = "https://www.youtube.com/watch?v=$id",
)

private fun formatClock(seconds: Double): String {
    if (seconds.isNaN() || seconds.isInfinite() || seconds <= 0.0) return "0:00"
    val total = seconds.toInt()
    return String.format(Locale.US, "%d:%02d", total / 60, total % 60)
}

@Composable
private fun SongRow(song: SongResult, enabled: Boolean, onClick: () -> Unit) {
    val meta = listOf(song.channel, song.views).filter { it.isNotBlank() }.joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(SurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = "Play ${song.title}", tint = Blue, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                song.title,
                color = TextMain,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    meta,
                    color = TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (song.duration.isNotBlank()) {
            Spacer(Modifier.width(10.dp))
            Text(song.duration, color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}
