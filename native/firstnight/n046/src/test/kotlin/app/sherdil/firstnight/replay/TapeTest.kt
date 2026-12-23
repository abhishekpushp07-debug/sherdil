package app.sherdil.firstnight.replay

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Mission
import app.sherdil.rules.Action
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val BUILD = "0.1.0 (12)"
private val quiet = Input(holdFire = true)

class TapeTest {
    private val wanted = Wanted(FirstNight.REVISION, seed = 7, attempt = 3, BUILD)

    /** Calls this at the end of every tick that is really played. */
    private fun watched(rules: Rules = Rules.BASE, seen: (World) -> Unit) = rules.with(Stage.END, seen)

    /** Plays a night and records it, as the host does. */
    private fun record(
        ticks: Int, mission: Mission = FirstNight.mission, rules: Rules = Rules.BASE, seen: (World) -> Unit = {}, input: (World) -> Input,
    ): Pair<World, Tape> {
        val attempt = Attempt(mission, watched(rules, seen), seed = 7)
        val log = InputLog(mission.scenario.id, seed = 7)
        repeat(ticks) {
            val now = input(attempt.world)
            log.record(attempt.world, now)
            attempt.step(now)
        }
        return attempt.world to Tape(log, FirstNight.REVISION, attempt = 3, BUILD)
    }

    @Test
    fun `Replay · a tape from another night is refused before its first tick, and the difference is named`() {
        val (world, tape) = record(60, rules = FirstNight.rules) { quiet.copy(my = -1.0) }
        val same = assertIs<Playback.Played>(FirstNight.mission.play(tape, wanted, FirstNight.rules))
        assertEquals(world.fingerprint(), same.world.fingerprint())
        assertNull(same.otherBuild)

        val map = FirstNight.mission
        val moved = map.scenario.items.first().let { it.copy(pos = it.pos + Vec2(0.5, 0.0)) }
        val other = map.copy(scenario = map.scenario.copy(id = "other"))
        val changed = map.copy(scenario = map.scenario.copy(items = listOf(moved) + map.scenario.items.drop(1)))
        val hard = Options(Difficulty.COMMANDO)
        var ticks = 0
        fun refusal(mission: Mission = map, wanted: Wanted = this.wanted) =
            assertIs<Playback.Refused>(mission.play(tape, wanted, watched { ticks++ })).mismatch

        assertEquals(Mismatch(Trait.SCENARIO, "chowki7", "other"), refusal(other))
        assertEquals(Mismatch(Trait.RULES, FirstNight.REVISION, 5), refusal(wanted = Wanted(5, 7, 3, BUILD)))
        assertEquals(Mismatch(Trait.SEED, 7L, 8L), refusal(wanted = Wanted(FirstNight.REVISION, 8, 3, BUILD)))
        assertEquals(Mismatch(Trait.OPTIONS, Options(), hard), refusal(wanted = Wanted(FirstNight.REVISION, 7, 3, BUILD, hard)))
        assertEquals(Mismatch(Trait.ATTEMPT, 3L, 4L), refusal(wanted = Wanted(FirstNight.REVISION, 7, 4, BUILD)))
        val start = refusal(changed)
        assertEquals(Trait.START to tape.log.start, start.trait to start.recorded)
        assertNotEquals(start.recorded, start.here)
        assertEquals(0, ticks, "Nothing was played")
    }

    @Test
    fun `Replay · another build plays the tape and is reported`() {
        val (world, tape) = record(60) { quiet.copy(my = -1.0) }
        val played = assertIs<Playback.Played>(FirstNight.mission.play(tape, Wanted(FirstNight.REVISION, 7, 3, "0.2.0 (30)"), Rules.BASE))
        assertEquals(Mismatch(Trait.BUILD, BUILD, "0.2.0 (30)"), played.otherBuild)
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
        fun walk(turn: Double): Pair<List<Vec2>, Tape> {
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
        FirstNight.mission.play(tape, wanted, watched { again += it.soldier.pos })
        assertEquals(live, again)
        assertTrue(distance(live.last(), walk(turn = 0.0).first.last()) > 3.0, "The turn of the camera did not matter")
    }

    @Test
    fun `Replay · a button held for twenty seconds goes down and up on the same ticks`() {
        val (_, tape) = record(700) { quiet.copy(aad = it.tick in 37L..<637L) }
        assertEquals(listOf(0L, 37L, 637L), tape.log.entries.map { it.first }, "The ticks between take no room")
        val edges = mutableListOf<Pair<Long, Boolean>>()
        var down = false
        FirstNight.mission.play(tape, wanted, watched {
            if (it.controls.aad != down) {
                down = !down
                edges += it.tick to down
            }
        })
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
            val played = assertIs<Playback.Played>(mission.play(tape, wanted, watched(seen = watching(again))))
            assertEquals(live, again)
            assertEquals(world.fingerprint(), played.world.fingerprint())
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
    fun `Replay · a log that no recorder writes is refused before a world is made`() {
        val (_, tape) = record(60) { quiet }
        val start = tape.log.start
        fun answer(entries: List<Pair<Long, Input>>, end: Long = 60, start: String? = tape.log.start): Playback {
            // Making a world from this mission would fail, so a refusal shows that nobody tried.
            val unplayable = FirstNight.mission.let { it.copy(steps = it.steps.take(1)) }
            return unplayable.play(Tape(InputLog("chowki7", 7, entries, end, start = start), FirstNight.REVISION, 3, BUILD), wanted, Rules.BASE)
        }
        fun reason(entries: List<Pair<Long, Input>>, end: Long = 60, start: String? = tape.log.start) =
            assertIs<Playback.Malformed>(answer(entries, end, start), "$entries to $end").reason

        for (malformed in listOf(
            listOf(-5L to Input(take = 7)),
            listOf(10L to quiet, 9L to Input()),
            listOf(10L to quiet, 10L to Input()),
            listOf(60L to quiet),
        )) assertTrue("tick" in reason(malformed), "$malformed")
        for (id in listOf(-1L, Long.MIN_VALUE)) for (input in listOf(Input(take = id), Input(tap = id))) assertTrue("$id" in reason(listOf(3L to input)))
        for (push in listOf(Input(mx = Double.NaN), Input(my = Double.POSITIVE_INFINITY))) assertTrue("stick" in reason(listOf(3L to push)))
        assertTrue("-1" in reason(emptyList(), end = -1))
        assertTrue("0" in reason(emptyList(), end = 0), "Nothing was played")
        assertTrue("long" in reason(emptyList(), end = LONGEST_TICKS + 1))
        assertTrue("start" in reason(emptyList(), start = null))
        assertTrue("start" in reason(emptyList(), end = 0, start = null), "An empty log")

        // The longest night, the last tick and the highest id are all legal.
        val edge = Tape(InputLog("chowki7", 7, listOf(0L to quiet, 59L to quiet.copy(take = Long.MAX_VALUE, tap = 0)), 60, start = start), FirstNight.REVISION, 3, BUILD)
        assertEquals(60, assertIs<Playback.Played>(FirstNight.mission.play(edge, wanted, Rules.BASE)).world.tick)
        assertEquals(null, InputLog("chowki7", 7, end = LONGEST_TICKS, start = start).problem())
    }

    @Test
    fun `Replay · a press on something that is not there does nothing`() {
        fun things(take: Long?) = record(60) { quiet.copy(take = take.takeIf { _ -> it.tick == 30L }) }.let { (world, tape) ->
            val again = assertIs<Playback.Played>(FirstNight.mission.play(tape, wanted, Rules.BASE)).world
            assertEquals(world.fingerprint(), again.fingerprint())
            again.items.map { it.id to it.count } to again.soldier.bag.map { it.itemId to it.count }
        }
        assertEquals(things(null), things(987_654_321))
    }
}
