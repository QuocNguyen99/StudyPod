package app.studypod.android.app

import android.Manifest
import android.app.Application
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenMultipleDocuments
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import app.studypod.android.StudyPodRuntime
import app.studypod.core.PickKind
import app.studypod.ui.App

class StudyPodApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // Before any service, so a session that Android restarts finds its state.
        StudyPodRuntime.get(this)
    }
}

class MainActivity : ComponentActivity() {
    private val runtime by lazy { StudyPodRuntime.get(this) }
    private val songs = registerForActivityResult(OpenMultipleDocuments()) {
        if (!runtime.picker.deliver(it) && it.isNotEmpty()) runtime.importSongs(it)
    }
    private val song = registerForActivityResult(OpenDocument()) { runtime.picker.deliver(listOfNotNull(it)) }
    private val picture = registerForActivityResult(PickVisualMedia()) { runtime.picker.deliver(listOfNotNull(it)) }
    private val notifications = registerForActivityResult(RequestPermission()) { runtime.blocker.refresh() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        runtime.picker.show = { kind, multiple ->
            when {
                kind == PickKind.Image -> picture.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
                multiple -> songs.launch(songTypes)
                else -> song.launch(songTypes)
            }
        }
        runtime.blocker.askNotifications = {
            if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        onBackPressedDispatcher.addCallback(this) {
            // Leaving keeps the activity, so the player is still there when the user returns.
            if (!runtime.navigator.back()) moveTaskToBack(true)
        }
        setContent {
            App(runtime.graph, runtime.navigator) { lightText ->
                val bars = if (lightText) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(bars, bars)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The user may come back from the settings page where the permissions are given.
        runtime.blocker.refresh()
        runtime.graph.session.ensureBlocked()
    }

    override fun onDestroy() {
        // During a rotation the next activity has already put its own functions here.
        if (isFinishing) {
            runtime.picker.show = null
            runtime.blocker.askNotifications = null
        }
        super.onDestroy()
    }

    private companion object {
        val songTypes = arrayOf("audio/*", "application/zip", "application/x-zip-compressed")
    }
}
