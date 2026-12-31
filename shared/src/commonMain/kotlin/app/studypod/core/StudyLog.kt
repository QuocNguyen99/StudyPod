package app.studypod.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.builtins.ListSerializer

/** Remembers the sessions that are over, newest last. */
class StudyLog(private val storage: Storage) {
    private val _stubs = MutableStateFlow(storage.read(FILE, SERIALIZER).orEmpty())
    val stubs: StateFlow<List<TicketStub>> = _stubs.asStateFlow()

    /** A session given up within the first minute leaves nothing behind. */
    fun add(stub: TicketStub) {
        if (stub.minutes < 1) return
        _stubs.value = (_stubs.value + stub).takeLast(KEEP)
        storage.write(FILE, SERIALIZER, _stubs.value)
    }

    private companion object {
        const val FILE = "study-log.json"
        const val KEEP = 500
        val SERIALIZER = ListSerializer(TicketStub.serializer())
    }
}

/** The stubs of the calendar day that [now] falls on, as the user's clock shows it. */
fun List<TicketStub>.onDayOf(now: Long, utcOffset: (Long) -> Long): List<TicketStub> {
    val today = localDay(now, utcOffset)
    return filter { localDay(it.endedAt, utcOffset) == today }
}
