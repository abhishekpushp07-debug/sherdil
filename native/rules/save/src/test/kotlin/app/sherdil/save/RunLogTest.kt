package app.sherdil.save

import app.sherdil.rules.Difficulty
import app.sherdil.rules.DropPack
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.rules.randomPilot
import app.sherdil.rules.fingerprint
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull

private fun RunLog.copy(
    identity: RunIdentity = this.identity, start: Start = this.start, inputs: List<Pair<Long, Input>> = this.inputs, end: Long = this.end,
    marks: List<Mark> = this.marks, forgotten: List<Long> = this.forgotten,
) = RunLog(identity, start, inputs, end, marks, forgotten)

class RunLogTest {
    private fun logs(rules: Int = RULES, build: String = "today", content: Long = 0) =
        RunLogs(Records(rules, { id -> Place(range(), content = content).takeIf { id == "range" } }, sittings = MemoryCodec("sitting")), build)

    /** Plays on and records it. Answers with the fingerprint after every tick. */
    private fun Recorder.play(world: World, ticks: Int): List<String> {
        val pilot = randomPilot(world.tick)
        return List(ticks) {
            val input = pilot(world)
            record(world, input)
            Rules.BASE.step(world, input)
            world.fingerprint()
        }
    }

    private fun RunLogs.readBack(log: RunLog) = assertIs<LogReading.Opened>(read(write(log))).log
    private fun done(played: Played) = assertIs<Played.Done>(played, "$played")
    private fun begun(ticks: Int = 60) = range().world(seed = 7).let { world -> logs().begin(world, attempt = 5).also { it.play(world, ticks) }.log() }

    /** The world after some ticks, saved and opened, and a recorder that goes on from it. */
    private fun goneOn(ticks: Int = 40, options: Options = Options()): Pair<World, Recorder> {
        val world = range().world(seed = 7, options).also { logs().begin(it, attempt = 5).play(it, ticks) }
        val save = game.save(world, attempt = 5)
        val opened = game.opened(save).world
        return opened to logs().goOn(save, opened)
    }

    private val game = Records(RULES, { Place(range()) }, sittings = MemoryCodec("sitting"))

    @Test
    fun `Log · a run from the beginning is played again, and every tick is the same`() {
        val world = range().world(seed = 7)
        val recorder = logs().begin(world, attempt = 5)
        val ticks = recorder.play(world, ticks = 600)
        val again = ArrayList<String>()
        val log = logs().readBack(recorder.log())
        val played = done(logs().play(log, Rules.BASE, afterTick = { again += it.fingerprint() }))
        assertEquals(ticks, again)
        assertNull(played.wrong)
        assertSameWorld(world, played.world)
        assert(log.inputs.size < 600) { "Only changes are kept" }
        assertEquals(RunIdentity("range", range().map, RULES, 7, Options(), 5, "today"), log.identity)
    }

    @Test
    fun `Log · a run from a checkpoint is played again with its forgotten fingers, also when he leaves again in the middle`() {
        val (world, recorder) = goneOn(options = Options(Difficulty.COMMANDO, autoReload = true, autoSidearm = true))
        val ticks = ArrayList<String>()
        repeat(3) {
            recorder.forgetFingers(world).holdFire = it == 1
            recorder.mark(world)
            ticks += recorder.play(world, ticks = 50)
        }
        recorder.mark(world)
        recorder.forgetFingers(world)

        val again = ArrayList<String>()
        val log = logs().readBack(recorder.log())
        val played = done(logs().play(log, Rules.BASE, afterTick = { again += it.fingerprint() }))
        assertEquals(listOf(40L, 90L, 140L, 190L), log.forgotten)
        assertEquals(ticks, again)
        assertNull(played.wrong)
        assertSameWorld(world, played.world)
    }

    /** The world changes between two marks of the same tick, which no rule would do. So a test can see which one is meant. */
    @Test
    fun `Log · a mark is the world before the fingers are forgotten, and the first one of a tick counts`() {
        val (world, recorder) = goneOn()
        recorder.play(world, ticks = 5)
        world.soldier.sprintArmed = true
        val before = world.fingerprint()
        recorder.mark(world)
        recorder.forgetFingers(world)
        assert(world.fingerprint() != before)
        recorder.mark(world)
        recorder.play(world, ticks = 5)
        recorder.forgetFingers(world)
        recorder.mark(world)
        recorder.play(world, ticks = 5)
        val last = world.fingerprint()
        recorder.mark(world)
        world.soldier.sprintArmed = !world.soldier.sprintArmed
        recorder.mark(world)
        assertEquals(listOf(Mark(45, before), Mark(55, last)), recorder.log().marks)
    }

    @Test
    fun `Log · a log that was handed out stays as it was while the recording goes on`() {
        val (world, recorder) = goneOn()
        recorder.mark(world)
        recorder.forgetFingers(world)
        recorder.play(world, ticks = 30)
        val early = recorder.log()
        val bytes = logs().write(early)
        recorder.mark(world)
        recorder.forgetFingers(world)
        recorder.play(world, ticks = 30)
        assertContentEquals(bytes, logs().write(early))
    }

    @Test
    fun `Log · he leaves twice before the next tick, and the log can still be written and played`() {
        val (world, recorder) = goneOn()
        repeat(2) { recorder.forgetFingers(world) }
        recorder.play(world, ticks = 30)
        recorder.mark(world)
        val played = done(logs().play(logs().readBack(recorder.log()), Rules.BASE))
        assertNull(played.wrong)
        assertSameWorld(world, played.world)
    }

    @Test
    fun `Log · a button that says the same before and after he left is still held in the replay`() {
        val (world, recorder) = goneOn()
        val controls = ArrayList<Input>()
        val held = Input(holdFire = true, mx = 0.5)
        repeat(20) { tick ->
            if (tick == 10) recorder.forgetFingers(world)
            recorder.record(world, held)
            Rules.BASE.step(world, held)
        }
        assertSameWorld(world, done(logs().play(logs().readBack(recorder.log()), Rules.BASE, afterTick = { controls += it.lastControls })).world)
        assertEquals(List(20) { held }, controls)
    }

    @Test
    fun `Log · the first mark that does not fit is named, and playing goes on`() {
        val (world, recorder) = goneOn()
        repeat(4) {
            recorder.play(world, ticks = 10)
            recorder.mark(world)
        }
        val log = recorder.log()
        val spoilt = log.copy(marks = log.marks.mapIndexed { at, mark -> if (at in 1..2) mark.copy(fingerprint = "other") else mark })
        val played = done(logs().play(logs().readBack(spoilt), Rules.BASE))
        assertEquals(Mark(60, "other"), played.wrong)
        assertEquals(80, played.world.tick)
    }

    @Test
    fun `Log · one input more or less, and the marks do not fit any more`() {
        val world = range().world(seed = 7)
        val recorder = logs().begin(world, attempt = 5).also { it.play(world, ticks = 200) }
        recorder.mark(world)
        val log = recorder.log()
        val inserted = log.copy(inputs = log.inputs.map { (at, input) -> (if (at > 0) at + 1 else at) to input }.filter { it.first < 200 })
        assertEquals(200, done(logs().play(inserted, Rules.BASE)).wrong?.tick)
    }

    @Test
    fun `Log · nobody finds out about a press on something that is not there, it is played like any other`() {
        val log = begun().let { it.copy(inputs = listOf(0L to Input(tap = 9_999, take = 9_999, dropPack = DropPack("nothing", 3)))) }
        assertEquals(60, done(logs().play(logs().readBack(log), Rules.BASE)).world.tick)
    }

    @Test
    fun `Log · a stick pushed further than any thumb can ends in no exception`() {
        for (far in listOf(1e9, 1e200, Double.MAX_VALUE)) {
            val log = begun().copy(inputs = listOf(0L to Input(mx = far, my = -far, sprint = true), 30L to Input(mx = -far)))
            assertEquals(60, done(logs().play(logs().readBack(log), Rules.BASE)).world.tick, "$far")
        }
    }

    @Test
    fun `Log · when the run ends before the log does, the next mark does not fit`() {
        val (world, recorder) = goneOn()
        recorder.play(world, ticks = 20)
        recorder.mark(world)
        val dying = Rules.BASE.with(Stage.END) { if (it.tick == 49L) it.status = Status.WON }
        val played = done(logs().play(recorder.log(), dying))
        assertEquals(50L to 60L, played.world.tick to played.wrong?.tick)
    }

    @Test
    fun `Log · a log that claims a billion ticks is refused at once`() {
        val log = begun().copy(end = 1_000_000_000_000_000)
        assertContains(assertIs<Played.Refused>(logs().play(log, Rules.BASE)).reason, "ticks")
        assertFailsWith<IllegalArgumentException> { logs().write(log) }
    }

    @Test
    fun `Log · the longest log is an hour, counted from its start`() {
        val (world, recorder) = goneOn()
        recorder.play(world, ticks = 1)
        val log = recorder.log()
        assertEquals(40 + 108_000L, logs().readBack(log.copy(end = 40 + RunLogs.MAX_TICKS)).end)
        assertFailsWith<IllegalArgumentException> { logs().write(log.copy(end = 41 + RunLogs.MAX_TICKS)) }
        assertIs<LogReading.Refused>(logs().read(bypass(log.copy(end = 41 + RunLogs.MAX_TICKS))))
    }

    @Test
    fun `Log · inputs, marks and events that do not rise or lie outside the run are refused`() {
        val (world, recorder) = goneOn()
        recorder.play(world, ticks = 20)
        val log = recorder.log()
        val input = Input(mx = 0.5)
        fun mark(vararg at: Long) = log.copy(marks = at.map { Mark(it, "f") })
        val wrong = mapOf(
            "inputs fall" to log.copy(inputs = listOf(45L to input, 44L to input)), "two inputs at a tick" to log.copy(inputs = listOf(45L to input, 45L to Input())),
            "an input at the end" to log.copy(inputs = listOf(60L to input)), "an input before the start" to log.copy(inputs = listOf(39L to input)),
            "a negative input" to log.copy(inputs = listOf(-1L to input)), "an end before the start" to log.copy(inputs = emptyList(), end = 39),
            "marks fall" to mark(45, 44), "two marks at a tick" to mark(45, 45), "a mark after the end" to mark(61), "a mark before the start" to mark(39),
            "events fall" to log.copy(forgotten = listOf(45, 44)), "an event after the end" to log.copy(forgotten = listOf(61)), "an event before the start" to log.copy(forgotten = listOf(39)),
            "a stick that is no number" to log.copy(inputs = listOf(45L to Input(mx = Double.NaN))), "an endless stick" to log.copy(inputs = listOf(45L to Input(my = Double.POSITIVE_INFINITY))),
            "a negative tap" to log.copy(inputs = listOf(45L to Input(tap = -1))), "a negative take" to log.copy(inputs = listOf(45L to Input(take = -1))),
            "a start before the beginning" to log.copy(start = Start.Checkpoint(ByteArray(0), -1, "f"), inputs = emptyList()),
        )
        for ((what, bad) in wrong) {
            assertIs<LogReading.Refused>(logs().read(bypass(bad)), what)
            assertIs<Played.Refused>(logs().play(bad, Rules.BASE), what)
            assertFailsWith<IllegalArgumentException>(what) { logs().write(bad) }
        }
        for (fine in listOf(mark(40, 60), log.copy(forgotten = listOf(40, 60)), log.copy(inputs = listOf(40L to input, 59L to Input())))) logs().readBack(fine)
    }

    @Test
    fun `Log · bytes that are cut, changed, too many or of another kind are refused, and nothing is thrown`() {
        val (world, recorder) = goneOn()
        recorder.play(world, ticks = 30)
        val bytes = logs().write(recorder.log())
        for (size in bytes.indices) assertIs<LogReading.Refused>(logs().read(bytes.copyOf(size)))
        for (at in bytes.indices) assertIs<LogReading.Refused>(logs().read(bytes.copyOf().also { it[at]++ }))
        assertIs<LogReading.Refused>(logs().read(bytes + 0))
        assertIs<LogReading.Refused>(logs().read(game.save(world)))
        assertIs<Reading.Damaged>(game.read(bytes))
        assertIs<LogReading.Refused>(logs().read(ByteArray(Records.MAX_BYTES + 1)))
        // The checksum is right in these, as after a fault in the game, and a count may ask for all the memory there is.
        for (at in HEADER_AT until bytes.size - 8) for (value in listOf(-1, Int.MAX_VALUE)) {
            val reading = logs().read(bytes.withInt(at, value).resealed())
            if (reading is LogReading.Opened) logs().play(reading.log.copy(end = reading.log.start.tick), Rules.BASE)
        }
    }

    @Test
    fun `Log · a log of a newer format is said to be newer`() {
        val bytes = logs().write(begun())
        assertIs<LogReading.TooNew>(logs().read(bytes.withInt(FORMAT_AT, 2).resealed()))
        assertIs<LogReading.Refused>(logs().read(bytes.withInt(FORMAT_AT, 0).resealed()))
    }

    private val nobody: (Scenario, Long, Options) -> World = { _, _, _ -> error("Nobody may build a world") }

    @Test
    fun `Log · other rules, another map and another scenario are refused with both values, before a world is built`() {
        val log = begun()
        val rules = assertIs<Played.Refused>(logs(rules = 10).play(log, Rules.BASE, nobody))
        assertEquals(listOf(Difference("rules", "10", "9")), rules.differences)
        assertEquals("map", assertIs<Played.Refused>(logs(content = 4).play(log, Rules.BASE, nobody)).differences.single().part)
        val elsewhere = log.copy(identity = log.identity.copy(scenario = "gone"))
        assertContains(assertIs<Played.Refused>(logs().play(elsewhere, Rules.BASE, nobody)).reason, "gone")
        assertNull(logs().today(elsewhere))
    }

    @Test
    fun `Log · a log of a mission with content of its own plays while that is the same, and not after it was edited`() {
        val log = range().world(seed = 7).let { world -> logs(content = 4).begin(world, attempt = 5).also { it.play(world, 30) }.log() }
        assertEquals(30, done(logs(content = 4).play(log, Rules.BASE)).world.tick)
        for (edited in listOf(0L, 5L)) assertEquals("map", assertIs<Played.Refused>(logs(content = edited).play(log, Rules.BASE, nobody)).differences.single().part)
    }

    @Test
    fun `Log · another build is told and does not stop the log`() {
        val log = begun()
        val tomorrow = logs(build = "tomorrow")
        assertEquals(listOf(Difference("build", "tomorrow", "today")), tomorrow.today(log)!!.differences(log.identity))
        assertNull(done(tomorrow.play(log, Rules.BASE)).wrong)
    }

    @Test
    fun `Log · every part of the identity that differs is named with both values`() {
        val one = RunIdentity("a", 1, 2, 3, Options(), 4, "x")
        val two = RunIdentity("b", 5, 6, 7, Options(Difficulty.SHERDIL), 8, "y")
        assertEquals(emptyList(), one.differences(one))
        assertEquals(listOf("scenario", "map", "rules", "seed", "options", "attempt", "build"), one.differences(two).map { it.part })
        assertEquals(Difference("map", "1", "5"), one.differences(two)[1])
    }

    @Test
    fun `Log · a start that is not the one of the log is refused before the first tick`() {
        val log = begun()
        val moved: (Scenario, Long, Options) -> World = { scenario, seed, options -> scenario.copy(soldier = scenario.soldier.copy(x = scenario.soldier.x + 1)).world(seed, options) }
        val seeded: (Scenario, Long, Options) -> World = { scenario, _, options -> scenario.world(8, options) }
        for (world in listOf(moved, seeded, nobody)) assertIs<Played.Refused>(logs().play(log, Rules.BASE, world) { error("No tick may be played") })
    }

    @Test
    fun `Log · a checkpoint that does not open, or belongs to another run, is refused before the first tick`() {
        val (world, recorder) = goneOn()
        recorder.play(world, ticks = 10)
        val log = recorder.log()
        val start = assertIs<Start.Checkpoint>(log.start)
        fun from(save: ByteArray = start.save, tick: Long = start.tick, print: String = start.fingerprint) = log.copy(start = Start.Checkpoint(save, tick, print), inputs = emptyList())
        val other = range().world(seed = 8).also { logs().begin(it, attempt = 5).play(it, 40) }
        val wrong = mapOf(
            "damaged" to from(start.save.copyOf(100)), "another start" to from(print = "other"), "another tick" to from(tick = 39),
            "another seed" to from(game.save(other, attempt = 5)), "another attempt" to log.copy(identity = log.identity.copy(attempt = 6)),
            "other options" to log.copy(identity = log.identity.copy(options = Options(autoSidearm = true))),
        )
        for ((what, bad) in wrong) assertIs<Played.Refused>(logs().play(logs().readBack(bad), Rules.BASE) { error("No tick may be played") }, what)
        assertEquals("seed", assertIs<Played.Refused>(logs().play(wrong.getValue("another seed"), Rules.BASE)).differences.single().part)
    }

    @Test
    fun `Log · a recorder does not go on after a hole, and stops with the run`() {
        val (world, recorder) = goneOn()
        recorder.play(world, ticks = 5)
        Rules.BASE.step(world, Input())
        assertFailsWith<IllegalArgumentException> { recorder.record(world, Input()) }
        assertFailsWith<IllegalArgumentException> { recorder.mark(world) }
        assertFailsWith<IllegalArgumentException> { recorder.forgetFingers(world) }

        val (dead, last) = goneOn()
        dead.soldier.hp = 0.0
        last.play(dead, ticks = 9)
        assertEquals(dead.tick, last.log().end)
    }

    /** What write would refuse. */
    private fun bypass(log: RunLog) = logs().seal(log)
}
