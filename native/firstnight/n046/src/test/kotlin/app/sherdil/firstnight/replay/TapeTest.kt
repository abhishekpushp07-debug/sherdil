package app.sherdil.firstnight.replay

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Mission
import app.sherdil.firstnight.Step
import app.sherdil.rules.Action
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import app.sherdil.save.Difference
import app.sherdil.save.LogReading
import app.sherdil.save.Played
import app.sherdil.save.Records
import app.sherdil.save.RunIdentity
import app.sherdil.save.RunLog
import app.sherdil.save.RunLogs
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val quiet = Input(holdFire = true)

/** The rules of logs in general are tested with RunLogs. Here a whole night goes through them. */
class TapeTest {
    private val map = FirstNight.mission

    /** Plays a night and records it, as the host does. */
    private fun record(
        ticks: Int, mission: Mission = map, rules: Rules = Rules.BASE, seen: (World) -> Unit = {}, touch: (World) -> Input,
    ): Pair<World, RunLog> {
        val attempt = Attempt(mission, rules, seed = 7)
        return attempt.world to attempt.record(mission, seen = seen, touches = iterator { repeat(ticks) { yield(touch(attempt.world)) } })
    }

    /** The log goes through its bytes, like one from a file. */
    private fun again(log: RunLog, mission: Mission = map, rules: Rules = Rules.BASE, seen: (World) -> Unit = {}): World {
        val logs = mission.runLogs(BUILD)
        val read = assertIs<LogReading.Opened>(logs.read(logs.write(log))).log
        val played = mission.play(logs, read, rules = rules, afterTick = seen)
        assertNull(assertIs<Played.Done>(played, "$played").wrong)
        return played.world
    }

    /** With too few steps this mission cannot make a world, so a refusal that names something else shows that nobody tried. */
    private fun Mission.unplayable() = copy(steps = steps.take(1))

    @Test
    fun `Replay · a tape from another night is refused before its first tick, and the difference is named`() {
        val (world, log) = record(60, rules = FirstNight.rules) { quiet.copy(my = -1.0) }
        assertEquals(world.fingerprint(), again(log, rules = FirstNight.rules).fingerprint())

        fun refusal(mission: Mission = map, logs: RunLogs = mission.runLogs(BUILD), wanted: RunIdentity = log.identity) =
            assertIs<Played.Refused>(mission.play(logs, log, wanted) { error("No tick may be played") })
        fun part(refused: Played.Refused) = refused.differences.single()

        val other = map.copy(scenario = map.scenario.copy(id = "other"))
        assertContains(refusal(other).reason, "chowki7")
        assertEquals(Difference("scenario", "other", "chowki7"), part(refusal(wanted = log.identity.copy(scenario = "other"))))
        assertEquals(Difference("rules", "5", "${FirstNight.REVISION}"), part(refusal(logs = map.runLogs(BUILD, rules = 5))))
        assertEquals(Difference("seed", "8", "7"), part(refusal(wanted = log.identity.copy(seed = 8))))
        val hard = Options(Difficulty.COMMANDO)
        assertEquals(Difference("options", "$hard", "${Options()}"), part(refusal(wanted = log.identity.copy(options = hard))))
        assertEquals(Difference("attempt", "4", "3"), part(refusal(wanted = log.identity.copy(attempt = 4))))

        // A thing that lies elsewhere makes another start, which is known once the world is made.
        val moved = map.scenario.items.first().let { it.copy(pos = it.pos + Vec2(0.5, 0.0)) }
        val changed = map.copy(scenario = map.scenario.copy(items = listOf(moved) + map.scenario.items.drop(1)))
        assertContains(refusal(changed).reason, "another start")
        val scene = map.scenario
        for (edited in listOf(
            scene.copy(cover = scene.cover.dropLast(1)), scene.copy(foes = scene.foes.map { it.copy(pos = it.pos + Vec2(0.0, 0.5)) }), scene.copy(soldier = scene.soldier + Vec2(0.5, 0.0)),
        )) assertContains(refusal(map.copy(scenario = edited)).reason, "another start")
        assertEquals("map", part(refusal(map.copy(scenario = scene.copy(size = scene.size.copy(w = scene.size.w + 1))))).part)
        // Everything else that the mission adds to its map is known before.
        val goal = map.copy(steps = map.steps.map { if (it is Step.Reach) it.copy(at = map.scenario.soldier) else it })
        for (mission in listOf(goal, map.unplayable())) {
            val difference = part(refusal(mission))
            assertEquals("map" to "${log.identity.map}", difference.part to difference.other)
        }
    }

    @Test
    fun `Replay · another build plays the tape and is reported`() {
        val (world, log) = record(60) { quiet.copy(my = -1.0) }
        val tomorrow = map.runLogs("0.2.0 (30)")
        val today = checkNotNull(tomorrow.today(log))
        assertEquals(listOf(Difference("build", "0.2.0 (30)", BUILD)), today.differences(log.identity))
        val played = assertIs<Played.Done>(map.play(tomorrow, log, wanted = today, rules = Rules.BASE))
        assertEquals(world.fingerprint(), played.world.fingerprint())
    }

    @Test
    fun `Replay · the stick means what the player sees, wherever the camera looks`() {
        fun assertNear(expected: Vec2, actual: Vec2) = assertTrue(distance(expected, actual) < 1e-12, "$actual instead of $expected")
        for ((camera, ahead, right) in listOf(
            Triple(0.0, Vec2(0.0, -1.0), Vec2(1.0, 0.0)),
            Triple(PI / 2, Vec2(1.0, 0.0), Vec2(0.0, 1.0)),
            Triple(PI, Vec2(0.0, 1.0), Vec2(-1.0, 0.0)),
        )) {
            assertNear(ahead, push(right = 0.0, up = 1.0, camera))
            assertNear(right, push(right = 1.0, up = 0.0, camera))
        }
        // A light touch stays light.
        assertEquals(0.5, distance(Vec2(0.0, 0.0), push(right = 0.3, up = 0.4, camera = 1.234)), 1e-12)
    }

    @Test
    fun `Replay · a walk under a turning camera takes the same way when the camera stands still`() {
        // The finger never moves. The camera turns by itself, so he walks in a curve.
        fun walk(turn: Double): Pair<List<Vec2>, RunLog> {
            val way = mutableListOf<Vec2>()
            var camera = 0.0
            val (_, tape) = record(150, seen = { way += it.soldier.pos }) {
                camera += turn
                push(right = 0.3, up = 0.9, camera).let { quiet.copy(mx = it.x, my = it.y) }
            }
            return way to tape
        }
        val (live, tape) = walk(turn = 0.01)
        val again = mutableListOf<Vec2>()
        again(tape) { again += it.soldier.pos }
        assertEquals(live, again)
        assertTrue(distance(live.last(), walk(turn = 0.0).first.last()) > 3.0, "The turn of the camera did not matter")
    }

    @Test
    fun `Replay · a button held for twenty seconds goes down and up on the same ticks`() {
        val (_, tape) = record(700) { quiet.copy(aad = it.tick in 37L..<637L) }
        assertEquals(listOf(0L, 37L, 637L), tape.inputs.map { it.first }, "The ticks between take no room")
        val edges = mutableListOf<Pair<Long, Boolean>>()
        var down = false
        again(tape) {
            if (it.controls.aad != down) {
                down = !down
                // The tick has been played already.
                edges += it.tick - 1 to down
            }
        }
        assertEquals(listOf(37L to true, 637L to false), edges)
    }

    /** One tick as the player notices it. */
    private data class Seen(val events: List<Event>, val action: Action?, val hand: Slot, val rounds: Int?, val lying: Boolean)

    @Test
    fun `Replay · take, swap and trigger on one tick end in the same way when played again`() {
        // A man in the open and a bandage at his feet, from the first tick.
        val map = FirstNight.mission.scenario
        val mission = FirstNight.mission.copy(
            scenario = map.copy(
                items = map.items + ScenarioItem(400, "bandage", map.soldier),
                foes = map.foes + ScenarioFoe(401, FoeKind.BANDOOKCHI, map.soldier + Vec2(0.0, -12.0)),
            ),
        )
        fun Seen.shot() = events.any { it is Event.Shot }
        fun watching(into: MutableList<Seen>) = { world: World ->
            into += Seen(world.events.toList(), world.soldier.action, world.soldier.hand, world.soldier.gun?.rounds, world.items.any { it.id == 400L })
        }
        fun play(conflict: Input): List<Seen> {
            val live = mutableListOf<Seen>()
            // He aims first, so the trigger has something to do on the tick of the conflict.
            val (world, tape) = record(120, mission, seen = watching(live)) { if (it.tick < 45) quiet else if (it.tick == 45L) conflict else Input() }
            val again = mutableListOf<Seen>()
            val played = again(tape, mission, seen = watching(again))
            assertEquals(live, again)
            assertEquals(world.fingerprint(), played.fingerprint())
            return live
        }
        // Each of the three does its work alone.
        assertTrue(!play(Input(take = 400))[45].lying)
        assertEquals(Slot.KHUKRI, play(Input(swap = Slot.KHUKRI)).last().hand)
        assertTrue(play(Input())[45].shot())

        // Together he picks up the bandage and begins the swap, and a man who swaps does not shoot.
        val both = play(Input(take = 400, swap = Slot.KHUKRI))
        assertTrue(!both[45].lying && both[45].action is Action.Swap)
        assertEquals(Slot.KHUKRI, both.last().hand)
        assertTrue(both.none { it.shot() })
    }

    @Test
    fun `Replay · a log that nobody can have played is refused before a world is made`() {
        fun refused(touch: Input): String {
            val (_, log) = record(5) { if (it.tick == 3L) touch else quiet }
            val broken = map.unplayable()
            val logs = broken.runLogs(BUILD)
            assertFailsWith<IllegalArgumentException> { logs.write(log) }
            return assertIs<Played.Refused>(broken.play(logs, log)).reason
        }
        for (id in listOf(-1L, Long.MIN_VALUE)) for (touch in listOf(Input(take = id), Input(tap = id))) assertContains(refused(touch), "tick 3")
        for (touch in listOf(Input(mx = Double.NaN), Input(my = Double.POSITIVE_INFINITY))) assertContains(refused(touch), "stick")
    }

    @Test
    fun `Replay · the bytes of a night that are cut, spoilt or far too many never become a log`() {
        val logs = map.runLogs(BUILD)
        val bytes = logs.write(record(60) { if (it.tick % 7 == 0L) Input(take = it.tick) else quiet }.second)
        assertIs<LogReading.Opened>(logs.read(bytes))
        for (size in bytes.indices) assertIs<LogReading.Refused>(logs.read(bytes.copyOf(size)), "$size of ${bytes.size} bytes")
        for (at in bytes.indices) assertIs<LogReading.Refused>(logs.read(bytes.copyOf().also { it[at]++ }), "Byte $at")
        assertIs<LogReading.Refused>(logs.read(bytes.copyOf(Records.MAX_BYTES + 1)))
    }

    @Test
    fun `Replay · the last tick and the highest id are legal`() {
        val (_, log) = record(60) { if (it.tick == 59L) quiet.copy(take = Long.MAX_VALUE, tap = 0) else quiet }
        assertEquals(59L, log.inputs.last().first)
        assertEquals(60, again(log).tick)
    }

    @Test
    fun `Replay · a press on something that is not there does nothing`() {
        fun things(take: Long?) = record(60) { quiet.copy(take = take.takeIf { _ -> it.tick == 30L }) }.let { (world, tape) ->
            val again = again(tape)
            assertEquals(world.fingerprint(), again.fingerprint())
            again.items.map { it.id to it.count } to again.soldier.bag.map { it.itemId to it.count }
        }
        assertEquals(things(null), things(987_654_321))
    }
}
