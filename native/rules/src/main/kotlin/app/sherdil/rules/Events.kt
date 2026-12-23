package app.sherdil.rules

/** The tick an event came from, and its place within that tick. */
data class EventKey(val tick: Long, val ordinal: Int)

data class KeyedEvent(val key: EventKey, val event: Event)

/** The events of the last completed tick. Each key appears once in a run, so nothing plays twice. */
fun World.keyedEvents(): List<KeyedEvent> = events.mapIndexed { ordinal, event -> KeyedEvent(EventKey(tick - 1, ordinal), event) }

/** The first place where two event streams part. A null means that stream has no event there. */
data class Mismatch(val key: EventKey, val expected: Event?, val actual: Event?)

fun firstMismatch(expected: List<KeyedEvent>, actual: List<KeyedEvent>): Mismatch? {
    for (index in 0 until maxOf(expected.size, actual.size)) {
        val want = expected.getOrNull(index)
        val got = actual.getOrNull(index)
        if (want == got) continue
        val key = listOfNotNull(want?.key, got?.key).minWith(compareBy(EventKey::tick, EventKey::ordinal))
        return Mismatch(key, want?.event.takeIf { want?.key == key }, got?.event.takeIf { got?.key == key })
    }
    return null
}
