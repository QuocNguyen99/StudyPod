package app.studypod.preview

import androidx.compose.runtime.remember
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import app.studypod.core.AppGraph
import app.studypod.ui.App
import app.studypod.ui.AppNavigator
import okio.Path.Companion.toPath

/** The interface in a phone-sized window. Run with `gradlew :preview:run`. */
fun main() = application {
    val state = rememberWindowState(size = DpSize(406.dp, 860.dp))
    Window(onCloseRequest = ::exitApplication, state = state, title = "StudyPod preview") {
        val graph = remember { AppGraph(previewServices("${System.getProperty("user.home")}/.studypod-preview".toPath())) }
        val navigator = remember { AppNavigator(graph) }
        App(graph, navigator)
    }
}
