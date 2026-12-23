package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.rules.Event
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.fingerprint
import app.sherdil.save.LogReading
import app.sherdil.save.Mark
import app.sherdil.save.Recorder
import app.sherdil.save.Records
import app.sherdil.save.RunIdentity
import app.sherdil.save.RunLog
import app.sherdil.save.Start
import java.net.InetAddress
import java.util.TimeZone
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** What a tape of the real night costs, and what is in it. */
class StorageTest {
    private val night = FirstNight.mission

    /** The size of the tape after every tick of the defence, as the host would write it then. */
    private fun sizes(seen: (Recorder, Long) -> Unit): List<Int> {
        val (from, to) = won.ends[1].tick to won.ends[2].tick
        val attempt = FirstNight.attempt(won.log.identity.seed)
        val recorder = logs.begin(attempt.world, won.log.identity.attempt)
        val sizes = mutableListOf<Int>()
        for (input in won.log.touches.take(to.toInt())) {
            recorder.record(attempt.world, input)
            attempt.step(input)
            if (attempt.world.tick < from) continue
            sizes += logs.write(recorder.log()).size
            seen(recorder, attempt.world.tick)
        }
        return sizes
    }

    @Test
    fun `Storage · the defence costs few bytes a minute, and the tape opens as it was at any time`() {
        val sizes = sizes { recorder, tick ->
            if (tick % 300 == 0L) assertSameLog(recorder.log(), recorder.log().sent())
        }
        val (from, to) = won.ends[1].tick to won.ends[2].tick
        var shots = 0
        night.play(logs, won.log) { world -> if (world.tick in from..to) shots += world.events.count { it is Event.Shot } }
        assertTrue(shots > 50, "Only $shots shots fell, so this is no fight")

        val minutes = (to - from) / (60.0 * TICKS_PER_SECOND)
        val perMinute = (sizes.last() - sizes.first()) / minutes
        val record = sizes.zipWithNext { a, b -> b - a }.max()
        val ticks = listOf(from) + won.log.inputs.map { it.first }.filter { it in from..<to } + to
        val gap = ticks.zipWithNext { a, b -> b - a }.max()
        println("STORAGE ${perMinute.toInt()} bytes a minute in the defence, the largest record $record bytes, the longest gap $gap ticks, the whole night ${logs.write(won.log).size} bytes")
        // The worst a thumb can do is another input on every tick. A long night of that still fits, and an hour of it would not.
        val room = Records.MAX_BYTES / record / TICKS_PER_SECOND / 60
        println("ROOM for $room minutes with a new input on every tick")
        assertTrue(room >= 15, "Only $room minutes fit")
        assertTrue(gap > 1)
        assertSameLog(won.log, won.log.sent())
    }

    private fun assertSameLog(one: RunLog, other: RunLog) {
        assertEquals(listOf(one.identity, one.start, one.inputs, one.end, one.marks, one.forgotten), listOf(other.identity, other.start, other.inputs, other.end, other.marks, other.forgotten))
        assertContentEquals(logs.write(one), logs.write(other))
    }

    /** All text of four signs and more, as anybody finds it who looks into the file. */
    private fun texts(bytes: ByteArray) = Regex("[\\x20-\\x7e]{4,}").findAll(String(bytes, Charsets.ISO_8859_1)).map { it.value }.toList()

    @Test
    fun `Export · a tape holds the inputs, the build and nothing about the person, the phone or the day`() {
        // A new field in any of these must be looked at by somebody before it leaves a phone.
        fun fields(type: Class<*>) = type.declaredFields.filter { !it.isSynthetic && '$' !in it.name && it.name != "Companion" }.map { it.name }.toSet()
        assertEquals(setOf("scenario", "map", "rules", "seed", "options", "attempt", "build"), fields(RunIdentity::class.java))
        assertEquals(setOf("identity", "start", "inputs", "end", "marks", "forgotten"), fields(RunLog::class.java))
        assertEquals(setOf("tick", "fingerprint"), fields(Mark::class.java))
        assertEquals(setOf("fingerprint"), fields(Start.Beginning::class.java))
        assertEquals(setOf("save", "tick", "fingerprint"), fields(Start.Checkpoint::class.java))

        val (retried, _) = lost(plan = stands)
        retried.retry()
        val save = retried.save()
        val later = logs.goOn(save, opened(save).world).log()
        val secrets = listOf("user.name", "user.home", "user.dir", "java.io.tmpdir", "os.version", "os.name", "java.vm.name").mapNotNull(System::getProperty) +
            runCatching { InetAddress.getLocalHost().hostName }.getOrNull() + TimeZone.getDefault().id
        for (log in listOf(won.log, later)) {
            val bytes = logs.write(log)
            val found = texts(bytes)
            for (secret in secrets.filterNotNull().filter { it.length >= 4 }) assertTrue(found.none { secret in it }, "The tape names $secret")
            assertTrue(found.any { BUILD in it } && found.any { night.scenario.id in it })
            // The same night on another day and another phone gives the same bytes.
            val name = System.getProperty("user.name")
            val zone = TimeZone.getDefault()
            try {
                System.setProperty("user.name", "somebody else")
                TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Auckland"))
                Thread.sleep(5)
                assertContentEquals(bytes, logs.write(assertIs<LogReading.Opened>(logs.read(bytes)).log))
                if (log === won.log) assertContentEquals(bytes, logs.write(won.log.again { it }))
            } finally {
                System.setProperty("user.name", name)
                TimeZone.setDefault(zone)
            }
        }
        assertEquals(won.world.fingerprint(), won.log.sent().marks.last().fingerprint)
    }
}
