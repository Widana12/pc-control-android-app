package id.senryuu.pcremote.ui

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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
                        "Type a song or artist above and tap Search YouTube. The PC opens the song in Chrome; use the Control tab's Media buttons to pause, skip or change volume.",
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
