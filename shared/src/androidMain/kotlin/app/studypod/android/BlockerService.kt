package app.studypod.android

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import app.studypod.Strings
import app.studypod.core.SessionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Watches which app is in front while a session runs, and returns to the player when it is a blocked one. */
class BlockerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val usage by lazy { getSystemService(UsageStatsManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private var watching: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val endsAt = intent?.getLongExtra(ENDS_AT, 0) ?: 0
        // Android demands this call after every start, even when the service stops right away.
        showNotification(endsAt)
        // Android may start this service again after closing the app, when the session is already gone.
        val session = (StudyPodRuntime.get(this).graph.session.state.value as? SessionState.Running)?.session
        if (session == null || endsAt <= System.currentTimeMillis()) {
            stopSelf()
            return START_NOT_STICKY
        }
        watching?.cancel()
        watching = scope.launch { watch(endsAt, spared = session.otherMusic?.id) }
        return START_REDELIVER_INTENT
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private suspend fun watch(endsAt: Long, spared: String?) {
        val runtime = StudyPodRuntime.get(this)
        val blocked = runtime.blocker.selectedIds() - setOfNotNull(spared)
        var front: String? = null
        var since = System.currentTimeMillis() - 60_000
        while (System.currentTimeMillis() < endsAt) {
            // Nobody opens an app on a dark screen, so the battery can rest.
            if (power.isInteractive) {
                val now = System.currentTimeMillis()
                front = lastOpened(since, now) ?: front
                // Events may arrive a little late, so each look overlaps the one before.
                since = now - 2_000
                if (front in blocked) {
                    runtime.graph.blockedNotice.value = nameOf(front!!)
                    startActivity(appIntent())
                }
            }
            delay(700)
        }
        stopSelf()
    }

    private fun lastOpened(from: Long, to: Long): String? {
        val events = usage.queryEvents(from, to) ?: return null
        val event = UsageEvents.Event()
        var name: String? = null
        while (events.getNextEvent(event)) {
            // The same number as ACTIVITY_RESUMED, which older versions do not have.
            @Suppress("DEPRECATION")
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) name = event.packageName
        }
        return name
    }

    private fun nameOf(id: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(id, 0)).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        id
    }

    private fun showNotification(endsAt: Long) {
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel(CHANNEL, Strings.STUDY, NotificationManager.IMPORTANCE_LOW))
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_lock)
            .setContentTitle(Strings.FOCUSING_LOCKED)
            .setContentText(Strings.TIME_LEFT)
            .setWhen(endsAt)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setOngoing(true)
            .setContentIntent(PendingIntent.getActivity(this, 1, appIntent(), PendingIntent.FLAG_IMMUTABLE))
            .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIFICATION, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION, notification)
        }
    }

    companion object {
        private const val ENDS_AT = "endsAt"
        private const val CHANNEL = "session"
        private const val NOTIFICATION = 41

        fun intent(context: Context, endsAt: Long): Intent =
            Intent(context, BlockerService::class.java).putExtra(ENDS_AT, endsAt)
    }
}
