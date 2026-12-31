package app.studypod.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionState {
    data object Idle : SessionState

    data class Running(
        val session: StudySession,
        val remainingMs: Long,
        /** Seconds until an early stop takes effect, or null when the user did not ask to stop. */
        val stoppingIn: Int? = null,
    ) : SessionState {
        val progress: Float
            get() = 1f - remainingMs.toFloat() / (session.endsAt - session.startedAt).coerceAtLeast(1)
    }

    data class Finished(val minutes: Int, val completed: Boolean) : SessionState
}

/** Runs one study session: music on, apps blocked, and everything back to normal at the end. */
class SessionManager(
    private val storage: Storage,
    private val player: PlayerController,
    private val blocker: AppBlocker,
    private val scope: CoroutineScope,
    private val log: StudyLog,
    private val pauseOtherMusic: () -> Unit = {},
    private val now: () -> Long,
) {
    private val _state = MutableStateFlow<SessionState>(SessionState.Idle)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    private var clock: Job? = null
    private var stopping: Job? = null

    /** What the session asked for. The phone may refuse, then the state shows no lock. */
    private var wantsLock = false

    /** Continues a session after the app was closed, or cleans up one that ended meanwhile. */
    fun restore() {
        val saved = storage.read(FILE, StudySession.serializer())
        if (saved == null) {
            // Nothing may stay blocked without a session the user can stop.
            blocker.unblock()
            return
        }
        if (saved.endsAt > now()) {
            wantsLock = saved.locked
            // Blocks again: on Android the service may have been closed together with the app.
            run(saved.copy(locked = wantsLock && blocker.block(saved.endsAt)))
        } else {
            finish(saved, completed = true)
        }
    }

    /** [startMusic] runs only when no session is active. The app of [otherMusic] stays open to the user. */
    fun start(minutes: Int, otherMusic: StudySource.OtherApp? = null, startMusic: () -> Unit) {
        if (_state.value is SessionState.Running) return
        val length = minutes.coerceIn(MIN_MINUTES, MAX_MINUTES)
        val startedAt = now()
        val endsAt = startedAt + length * 60_000L
        val spared = if (otherMusic?.id in blocker.selectedIds()) 1 else 0
        val canLock = blocker.status.value == LockStatus.Ready && blocker.selectedCount.value > spared
        wantsLock = canLock
        // Stored before anything is blocked, so a crash in between cannot leave a lock that nobody knows of.
        val session = StudySession(startedAt, endsAt, length, locked = canLock, otherMusic = otherMusic)
        storage.write(FILE, StudySession.serializer(), session)
        run(session.copy(locked = canLock && blocker.block(endsAt)))
        startMusic()
    }

    /** Blocks again after the phone refused or ended it. Call when the app is in front. */
    fun ensureBlocked() {
        val running = _state.value as? SessionState.Running ?: return
        if (!wantsLock) return
        val locked = blocker.block(running.session.endsAt)
        updateRunning { it.copy(session = it.session.copy(locked = locked)) }
    }

    fun requestStop() {
        if (_state.value !is SessionState.Running || stopping?.isActive == true) return
        stopping = scope.launch {
            for (second in STOP_DELAY_SECONDS downTo 1) {
                updateRunning { it.copy(stoppingIn = second) }
                delay(1_000)
            }
            (_state.value as? SessionState.Running)?.let { finish(it.session, completed = false) }
        }
    }

    fun cancelStop() {
        stopping?.cancel()
        stopping = null
        updateRunning { it.copy(stoppingIn = null) }
    }

    fun dismissResult() {
        if (_state.value is SessionState.Finished) _state.value = SessionState.Idle
    }

    private fun run(session: StudySession) {
        clock?.cancel()
        player.setFade(1f)
        player.endless = true
        _state.value = SessionState.Running(session, session.endsAt - now())
        clock = scope.launch {
            while (true) {
                val remaining = session.endsAt - now()
                if (remaining <= 0) break
                updateRunning { it.copy(remainingMs = remaining) }
                if (remaining < FADE_MS) player.setFade(remaining.toFloat() / FADE_MS)
                delay(if (remaining < FADE_MS) 100 else 500)
            }
            finish(session, completed = true)
        }
    }

    private fun finish(session: StudySession, completed: Boolean) {
        blocker.unblock()
        player.pause()
        player.setFade(1f)
        player.endless = false
        // Silence tells that the time is over. Not for a session that ended long ago, while the app was closed.
        if (session.otherMusic != null && now() - session.endsAt < FADE_MS) pauseOtherMusic()
        storage.remove(FILE)
        val minutes = if (completed) session.minutes else ((now() - session.startedAt) / 60_000).toInt()
        // A session may have ended while the app was closed, so the present is not always its end.
        log.add(TicketStub(minOf(now(), session.endsAt), minutes, completed))
        _state.value = SessionState.Finished(minutes, completed)
        // Last, because this function may itself run inside one of these jobs.
        val jobs = listOfNotNull(clock, stopping)
        clock = null
        stopping = null
        jobs.forEach { it.cancel() }
    }

    private fun updateRunning(change: (SessionState.Running) -> SessionState.Running) {
        val running = _state.value as? SessionState.Running ?: return
        _state.value = change(running)
    }

    companion object {
        /** iOS refuses to schedule the automatic unlock for anything shorter than 15 minutes. */
        const val MIN_MINUTES = 15
        const val MAX_MINUTES = 180
        const val STEP_MINUTES = 5
        const val STOP_DELAY_SECONDS = 10
        private const val FADE_MS = 8_000L
        private const val FILE = "session.json"
    }
}
