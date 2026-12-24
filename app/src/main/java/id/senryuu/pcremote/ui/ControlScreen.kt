package id.senryuu.pcremote.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.senryuu.pcremote.PcState
import java.util.Locale

@Composable
fun ControlScreen(state: PcState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ScreenHeader("Control")
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TrackpadCard(state)
            KeyboardCard(state)
            MediaCard(state)
        }
    }
}

@Composable
private fun TrackpadCard(state: PcState) {
    var dragHeld by remember { mutableStateOf(false) }
    var accX by remember { mutableFloatStateOf(0f) }
    var accY by remember { mutableFloatStateOf(0f) }
    var lastMoveAt by remember { mutableLongStateOf(0L) }

    DisposableEffect(Unit) {
        onDispose {
            if (dragHeld) state.mouseButton(false)
        }
    }

    SectionCard("Mouse") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceHigh)
                .border(1.dp, Outline, RoundedCornerShape(14.dp))
                .pointerInput(state) {
                    detectTapGestures(
                        onTap = { state.mouseClick("left", 1) },
                        onDoubleTap = { state.mouseClick("left", 2) },
                        onLongPress = { state.mouseClick("right", 1) },
                    )
                }
                .pointerInput(state) {
                    detectDragGestures(
                        onDragStart = {
                            accX = 0f
                            accY = 0f
                        },
                        onDrag = { change, drag ->
                            change.consume()
                            accX += drag.x * 1.7f
                            accY += drag.y * 1.7f
                            val now = SystemClock.uptimeMillis()
                            if (now - lastMoveAt >= 24L) {
                                val ix = accX.toInt()
                                val iy = accY.toInt()
                                if (ix != 0 || iy != 0) {
                                    accX -= ix
                                    accY -= iy
                                    lastMoveAt = now
                                    state.pointerMove(ix, iy)
                                }
                            }
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.TouchApp, contentDescription = null, tint = TextMuted, modifier = Modifier.size(32.dp))
                Spacer(Modifier.height(8.dp))
                Text("Drag to move the cursor", color = TextMain, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(3.dp))
                Text(
                    "Tap = click · Double tap = double click · Hold = right click",
                    color = TextMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PadButton("Left click", Modifier.weight(1f)) { state.mouseClick("left", 1) }
            PadButton("Right click", Modifier.weight(1f)) { state.mouseClick("right", 1) }
            PadButton("Double", Modifier.weight(1f)) { state.mouseClick("left", 2) }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PadButton("Scroll up", Modifier.weight(1f)) { state.mouseScroll(3) }
            PadButton("Scroll down", Modifier.weight(1f)) { state.mouseScroll(-3) }
            PadButton(if (dragHeld) "Release" else "Hold drag", Modifier.weight(1f), active = dragHeld) {
                dragHeld = !dragHeld
                state.mouseButton(dragHeld, "left")
            }
        }
    }
}

@Composable
private fun PadButton(label: String, modifier: Modifier = Modifier, active: Boolean = false, onClick: () -> Unit) {
    if (active) {
        Button(
            onClick = onClick,
            modifier = modifier.height(42.dp),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(42.dp),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 4.dp),
        ) {
            Text(label, fontSize = 13.sp, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeyboardCard(state: PcState) {
    var text by remember { mutableStateOf("") }
    val sendText = {
        val value = text
        if (value.isNotBlank()) {
            state.typeText(value)
            text = ""
        }
    }

    SectionCard("Keyboard") {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            placeholder = { Text("Text to type on the PC") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { sendText() }),
            trailingIcon = {
                IconButton(onClick = sendText, enabled = text.isNotBlank()) {
                    Icon(Icons.Default.Send, contentDescription = "Type on PC", tint = if (text.isNotBlank()) Blue else TextMuted)
                }
            },
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            KeyChip("Esc") { state.pressKey("ESC") }
            KeyChip("Tab") { state.pressKey("TAB") }
            KeyChip("Enter") { state.pressKey("ENTER") }
            KeyChip("Backspace") { state.pressKey("BACKSPACE") }
            KeyChip("Delete") { state.pressKey("DELETE") }
            KeyChip("Space") { state.pressKey("SPACE") }
            KeyChip("↑") { state.pressKey("UP") }
            KeyChip("↓") { state.pressKey("DOWN") }
            KeyChip("←") { state.pressKey("LEFT") }
            KeyChip("→") { state.pressKey("RIGHT") }
            KeyChip("Ctrl+A") { state.pressKey("A", listOf("ctrl")) }
            KeyChip("Ctrl+C") { state.pressKey("C", listOf("ctrl")) }
            KeyChip("Ctrl+V") { state.pressKey("V", listOf("ctrl")) }
            KeyChip("Ctrl+Z") { state.pressKey("Z", listOf("ctrl")) }
            KeyChip("Win") { state.pressKey("WIN") }
            KeyChip("F5") { state.pressKey("F5") }
            KeyChip("F11") { state.pressKey("F11") }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Text goes to whichever window is focused on the PC. Tap the trackpad first to focus something.",
            color = TextMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun KeyChip(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.height(38.dp),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        Text(label, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
private fun MediaCard(state: PcState) {
    SectionCard("Media") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MediaButton(Icons.Default.SkipPrevious, "Prev", Modifier.weight(1f)) { state.media("prev") }
            MediaButton(Icons.Default.PlayArrow, "Play/Pause", Modifier.weight(1f), primary = true) { state.media("playpause") }
            MediaButton(Icons.Default.SkipNext, "Next", Modifier.weight(1f)) { state.media("next") }
            MediaButton(Icons.Default.Stop, "Stop", Modifier.weight(1f)) { state.media("stop") }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PadButton("Vol −", Modifier.weight(1f)) { state.media("voldown") }
            PadButton("Mute", Modifier.weight(1f)) { state.media("mute") }
            PadButton("Vol +", Modifier.weight(1f)) { state.media("volup") }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Uses the keyboard's media keys: controls YouTube in Chrome, Spotify and other players.",
            color = TextMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun MediaButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val content: @Composable () -> Unit = {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(26.dp))
            Spacer(Modifier.height(2.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
    }
    if (primary) {
        Button(
            onClick = onClick,
            modifier = modifier.height(64.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(64.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
        ) { content() }
    }
}
