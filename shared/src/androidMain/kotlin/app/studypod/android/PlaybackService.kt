package app.studypod.android

import android.app.PendingIntent
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/** Lets music continue behind other apps. Media3 shows and removes the notification. */
class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val open = PendingIntent.getActivity(this, 0, appIntent(), PendingIntent.FLAG_IMMUTABLE)
        session = MediaSession.Builder(this, StudyPodRuntime.get(this).audio.remote)
            .setSessionActivity(open)
            .build()
            // No controller connects from inside the app, so the session must be announced by hand.
            .also(::addSession)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        session?.release()
        session = null
        super.onDestroy()
    }
}
