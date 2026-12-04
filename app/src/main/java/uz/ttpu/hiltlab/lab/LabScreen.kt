package uz.ttpu.hiltlab.lab

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import uz.ttpu.hiltlab.ui.theme.HiltLabTheme
import javax.inject.Inject

/** What an activity got injected, shown on screen (Q16). */
fun activityLine(name: String, u: UnscopedCounter, s: SingletonCounter, r: RetainedCounter) =
    "$name: unscoped #${u.number}, singleton #${s.number}, retained #${r.number}"

@Composable
fun LabScreen(activityLines: List<String>, vm: ScopeViewModel = hiltViewModel()) {
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Scopes (Q16): rotate, then open the 2nd activity", style = MaterialTheme.typography.titleMedium)
        activityLines.forEach { Text(it) }
        Text(vm.describe())
        OutlinedButton(onClick = { context.startActivity(Intent(context, SecondActivity::class.java)) }) {
            Text("Open SecondActivity")
        }
        OutlinedButton(onClick = {
            context.sendBroadcast(Intent(context, PingReceiver::class.java).setAction(PingReceiver.ACTION))
        }) { Text("Q24: send broadcast to PingReceiver") }
        Text("Logcat: tags System.out (Q3/Q9/Q12/Q16 prints) and HiltLab (Logger)", style = MaterialTheme.typography.bodySmall)
    }
}

@AndroidEntryPoint
class SecondActivity : ComponentActivity() {
    @Inject lateinit var unscoped: UnscopedCounter
    @Inject lateinit var singleton: SingletonCounter
    @Inject lateinit var retained: RetainedCounter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HiltLabTheme {
                Surface(Modifier.fillMaxSize().safeDrawingPadding()) {
                    LabScreen(listOf(activityLine("SecondActivity", unscoped, singleton, retained)))
                }
            }
        }
    }
}
