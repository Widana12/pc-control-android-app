package id.senryuu.pcremote.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.senryuu.pcremote.PcState
import id.senryuu.pcremote.data.DiscoveredPc

@Composable
fun ConnectScreen(state: PcState) {
    var host by rememberSaveable { mutableStateOf(state.prefs.host) }
    var port by rememberSaveable { mutableStateOf(state.prefs.port.toString()) }
    var token by rememberSaveable { mutableStateOf("") }
    var mac by rememberSaveable { mutableStateOf(state.prefs.mac) }
    var error by remember { mutableStateOf<String?>(null) }

    val applyFound: (DiscoveredPc) -> Unit = { pc ->
        host = pc.address
        port = pc.port.toString()
        if (pc.mac.isNotBlank()) mac = pc.mac
        error = null
    }

    // Like Wolow's network scan: look for the PC automatically when the connect screen opens.
    LaunchedEffect(Unit) {
        if (!state.configured && state.discovered.isEmpty()) {
            state.discover { found -> if (found != null && state.discovered.size == 1) applyFound(found) }
        }
    }

    val canSubmit = host.isNotBlank() && port.isNotBlank() && token.isNotBlank() && !state.checking

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
    ) {
        Spacer(Modifier.height(28.dp))
        Text("PC Remote", style = MaterialTheme.typography.headlineSmall, fontSize = 34.sp, color = TextMain)
        Spacer(Modifier.height(6.dp))
        Text(
            "Open apps, close windows, control Chrome and power from your phone.",
            color = TextMuted,
            fontSize = 14.sp,
        )
        Spacer(Modifier.height(22.dp))

        AutoSearchBlock(state = state, onPick = applyFound)
        Spacer(Modifier.height(18.dp))

        OutlinedTextField(
            value = host,
            onValueChange = { host = it; error = null },
            label = { Text("PC address") },
            placeholder = { Text("192.168.0.9") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = port,
            onValueChange = { port = it.filter(Char::isDigit); error = null },
            label = { Text("Port") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = token,
            onValueChange = { token = it; error = null },
            label = { Text("Pairing code") },
            supportingText = { Text("Shown in the PC agent window on your PC") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = mac,
            onValueChange = { mac = it; error = null },
            label = { Text("MAC address (optional)") },
            placeholder = { Text("9C:6B:00:56:81:21") },
            supportingText = { Text("Only needed to wake the PC from off (Wake-on-LAN)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
        )

        if (error != null) {
            Spacer(Modifier.height(10.dp))
            ErrorCard(error ?: "")
        }

        Spacer(Modifier.height(20.dp))
        Button(
            onClick = { state.connect(host, port, token, mac) { err -> error = err } },
            enabled = canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
        ) {
            if (state.checking) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.size(10.dp))
                Text("Connecting…", fontWeight = FontWeight.SemiBold)
            } else {
                Text("Connect", fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "On the PC, run the PC Remote desktop app (or pc-agent\\start-pc-agent.cmd). The PC answers Auto search automatically and shows the pairing code to type above. Phone and PC must be on the same Wi-Fi/LAN.",
            color = TextMuted,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}
