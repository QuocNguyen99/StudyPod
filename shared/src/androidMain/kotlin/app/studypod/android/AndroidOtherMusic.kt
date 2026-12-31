package app.studypod.android

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.media.AudioManager
import android.view.KeyEvent
import app.studypod.core.BlockableApp
import app.studypod.core.OtherMusic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** Sends the same keys as headphones do. Android passes them to the app that played last. */
class AndroidOtherMusic(private val context: Context) : OtherMusic {
    private val audio = context.getSystemService(AudioManager::class.java)

    /** The app that was chosen when music was last heard. Android does not tell which app the keys would reach. */
    private var heard: String? = null

    /** Apps that call themselves a music player, or that offer their music to cars and are filed under audio. */
    override suspend fun apps(): List<BlockableApp> = withContext(Dispatchers.Default) {
        val packages = context.packageManager
        val players = packages.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC), 0)
            .map { it.activityInfo.applicationInfo }
        val forCars = packages.queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0)
            .map { it.serviceInfo.applicationInfo }
            .filter { it.category == ApplicationInfo.CATEGORY_AUDIO }
        (players + forCars)
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName && packages.getLaunchIntentForPackage(it.packageName) != null }
            .map { BlockableApp(it.packageName, it.loadLabel(packages).toString()) }
            .sortedBy { it.name.lowercase() }
    }

    override fun open(id: String) {
        // Null when the app was removed since it was chosen.
        val intent = context.packageManager.getLaunchIntentForPackage(id) ?: return
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun playPause(id: String?) {
        if (audio.isMusicActive) heard = id
        if (id != null && id != heard) open(id) else send(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
    }

    override fun pause() = send(KeyEvent.KEYCODE_MEDIA_PAUSE)
    override fun next() = send(KeyEvent.KEYCODE_MEDIA_NEXT)
    override fun previous() = send(KeyEvent.KEYCODE_MEDIA_PREVIOUS)

    private fun send(key: Int) {
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
    }

    override fun changeVolume(steps: Int): Boolean {
        val before = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val way = if (steps > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        repeat(abs(steps)) { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, way, AudioManager.FLAG_SHOW_UI) }
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC) != before
    }
}
