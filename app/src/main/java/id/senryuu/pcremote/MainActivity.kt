package id.senryuu.pcremote

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import id.senryuu.pcremote.data.PcPrefs
import id.senryuu.pcremote.ui.PcRemoteApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class MainActivity : ComponentActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val state = PcState(scope, applicationContext, PcPrefs(applicationContext))
        setContent {
            PcRemoteApp(state)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
