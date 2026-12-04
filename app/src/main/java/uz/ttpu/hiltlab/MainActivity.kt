package uz.ttpu.hiltlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import uz.ttpu.hiltlab.data.logging.Logger
import uz.ttpu.hiltlab.data.network.FileDownloader
import uz.ttpu.hiltlab.feature.notes.NotesRoutes
import uz.ttpu.hiltlab.feature.notes.notesGraph
import uz.ttpu.hiltlab.lab.A
import uz.ttpu.hiltlab.lab.LabScreen
import uz.ttpu.hiltlab.lab.RetainedCounter
import uz.ttpu.hiltlab.lab.SingletonCounter
import uz.ttpu.hiltlab.lab.UnscopedCounter
import uz.ttpu.hiltlab.lab.activityLine
import uz.ttpu.hiltlab.ui.theme.HiltLabTheme
import javax.inject.Inject

/**
 * Q8: field injection. The system creates activities with a no-argument constructor, so Hilt
 * can't use constructor injection here. It fills these fields inside super.onCreate().
 * The fields must not be private (the generated injector sets them from outside).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var logger: Logger                 // Q8, Q11
    @Inject lateinit var a1: A                          // Q9
    @Inject lateinit var a2: A                          // Q9: a second request for A
    @Inject lateinit var unscoped: UnscopedCounter      // Q16
    @Inject lateinit var singleton: SingletonCounter
    @Inject lateinit var retained: RetainedCounter
    @Inject lateinit var downloader: FileDownloader     // Q14

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)              // <- the fields are injected here
        logger.log("MainActivity: logger is ${logger::class.simpleName}, a1 === a2: ${a1 === a2}")
        logger.log("MainActivity: download client timeout = ${downloader.timeoutSeconds} s")

        val labLines = listOf(
            activityLine("MainActivity", unscoped, singleton, retained),
            "Q9: a1 === a2 -> ${a1 === a2} (A is unscoped)",
            "Q11: Logger = ${logger::class.simpleName}",
            "Q14: download timeout ${downloader.timeoutSeconds} s",
        )

        enableEdgeToEdge()
        setContent {
            HiltLabTheme {
                val navController = rememberNavController()
                Scaffold(Modifier.fillMaxSize()) { padding ->
                    NavHost(navController, startDestination = NotesRoutes.NOTES, modifier = Modifier.padding(padding)) {
                        notesGraph(navController, onOpenLab = { navController.navigate("lab") })
                        composable("lab") { LabScreen(labLines) }
                    }
                }
            }
        }
    }
}
