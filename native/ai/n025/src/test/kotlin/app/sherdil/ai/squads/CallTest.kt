package app.sherdil.ai.squads

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CallTest {
    /** Man 1 sees the soldier and fights for as long as he lives. Man 2 stands behind the wall in earshot. */
    private fun fight(first: FoeKind = FoeKind.RADIOWALA, second: FoeKind = FoeKind.BANDOOKCHI) =
        walled("call", man(1, 50.0, 60.0, first), man(2, 74.0, 60.0, second)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))))).world(1)

    private fun squad(world: World) = Squads.of(world).all.single()
    private fun stages(log: List<Pair<Long, Event>>) = log.only<HelpCall>().map { (tick, call) -> Triple(tick, call.caller, call.stage) }

    /** Man 1 has his hands full, so no warning of his own shots delays his call. */
    private val quiet = real.with(Stage.INPUT) { fighterOf(it, it.foe(1)!!).busy = true }

    /** The tick in which the squad began to fight. */
    private fun begin(world: World): Long {
        repeat(300) { if (squad(world).state != Mood.ENGAGED) play(world, 1) }
        assertEquals(Mood.ENGAGED, squad(world).state)
        return world.tick - 1
    }

    @Test
    fun `Squad · the call starts at eight seconds`() {
        val world = fight()
        val start = begin(world) + 240
        val log = play(world, 240, quiet).toMutableList()
        val at = world.foe(1)!!.pos
        assertEquals(listOf(Triple(start, 1L, CallStage.START)), stages(log))
        assertEquals(at, log.only<HelpCall>().single().second.at)
        assertEquals(listOf(start to Tell(1, Act.CALL, at, seconds = 3.0)), log.only<Tell>().filter { it.second.act == Act.CALL })
        assertEquals(squad(world).members[0].contact?.place, log.only<HelpCall>().single().second.contact.place)

        // He kneels and stays where he is until the call is out.
        val ways = listOf<(World) -> Unit>(
            { it.foe(1)!!.hp = 0.0 }, { it.foe(1)!!.surrendered = true }, { mindOf(it, it.foe(1)!!).out = true }, { Senses.of(it)[1L].far = true },
        )
        val cut = mutableListOf<World>()
        repeat(90) {
            if (it == 1 || it == 89) ways.mapTo(cut) { stop -> world.copy().also(stop) }
            log += play(world, 1)
            // In the last tick he is on his feet again, so he cannot fire from his knees.
            assertEquals(if (it < 89) Stance.CROUCH else Stance.STAND, world.foe(1)!!.stance, "Tick ${world.tick}")
            assertEquals(Pose.KNEEL, mindOf(world, world.foe(1)!!).pose)
            assertEquals(at, world.foe(1)!!.pos)
        }
        assertEquals(listOf(Triple(start, 1L, CallStage.START), Triple(start + 90, 1L, CallStage.SENT)), stages(log))
        assertEquals(emptyList(), log.filter { (tick, event) -> tick > start && (event is Tell || event is Acted && event.act != Act.CALL) }, "His hands are full")
        // Two minutes more of the same fight bring no second call, and he is back on his feet.
        assertEquals(emptyList(), stages(play(world, 3_600)))
        assertEquals(Mood.ENGAGED, squad(world).state)

        // Dead, surrendered, on the run or far away, even in the last tick: the call is cut once and nothing is sent.
        for (world in cut) {
            val at = world.tick
            assertEquals(listOf(Triple(at, 1L, CallStage.CUT)), stages(play(world, 1)))
            assertEquals(false, fighterOf(world, world.foe(1)!!).busy)
            assertEquals(emptyList(), stages(play(world, 400)))
        }
    }

    @Test
    fun `Squad · only a radio man who knows calls for help`() {
        // Nobody has a radio. Then the radio man stands at 26 m and heard nothing.
        assertEquals(emptyList(), stages(play(fight(FoeKind.BANDOOKCHI), 600)))
        val deaf = walled("deaf", man(1, 50.0, 60.0), man(2, 76.0, 60.0, FoeKind.RADIOWALA)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))))).world(1)
        assertEquals(emptyList(), stages(play(deaf, 600)))

        // A fight that is over sooner needs no help. One that goes on while he is lost does.
        for ((seen, calls) in listOf(5 to 0, 60 to 1)) {
            val world = fight()
            begin(world)
            play(world, seen)
            world.soldier.pos = Vec2(190.0, 20.0)
            assertEquals(calls, play(world, 900).only<HelpCall>().count { it.second.stage == CallStage.SENT }, "Seen for $seen ticks")
        }
        assertNull(squad(fight()).call)
    }

    @Test
    fun `Squad · a caller stays where he is although he lost the soldier`() {
        val world = fight()
        begin(world)
        play(world, 220)
        world.soldier.pos = Vec2(190.0, 20.0)
        val call = until<HelpCall>(world)
        val caller = world.foe(1)!!
        val log = buildList {
            repeat(90) {
                addAll(play(world, 1))
                assertEquals(call.at, caller.pos, "Tick ${world.tick}")
            }
        }
        assertIs<State.Lost>(world.state(1))
        assertEquals(listOf(CallStage.SENT), log.only<HelpCall>().map { it.second.stage })
        play(world, 300)
        assertNotEquals(call.at, caller.pos, "Afterwards he goes")
    }

    @Test
    fun `Squad · a caller who was only told stops his search and kneels`() {
        val world = fight(FoeKind.BANDOOKCHI, FoeKind.RADIOWALA)
        begin(world)
        play(world, 200)
        val before = world.foe(2)!!.pos
        val call = until<HelpCall>(world)
        assertEquals(2L, call.caller)
        assertIs<State.Alert>(world.state(2))
        assertNotEquals(before, call.at, "He was on his way")
        repeat(89) {
            play(world, 1)
            assertEquals(call.at to Stance.CROUCH, world.foe(2)!!.run { pos to stance }, "Tick ${world.tick}")
        }
        assertEquals(CallStage.SENT, until<HelpCall>(world).stage)
        // His next fight begins without a pause.
        assertEquals(false, fighterOf(world, world.foe(2)!!).busy)
    }

    @Test
    fun `Squad · the call starts at eight seconds wherever he stands`() {
        for (seed in 1L..5L) for (x in listOf(44.0, 50.0, 54.0)) {
            val world = walled("call", man(1, x, 60.0, FoeKind.RADIOWALA)).world(seed)
            val start = begin(world) + 240
            assertEquals(listOf(Triple(start, 1L, CallStage.START)), stages(play(world, 240, quiet)), "Seed $seed, x $x")
        }
    }

    @Test
    fun `Squad · a man who is about to fire calls a little later`() {
        val world = fight()
        val start = begin(world) + 240
        play(world, 235, quiet)
        assertTrue(startTell(world, world.foe(1)!!, Act.SHOT, 0.5))
        val (tick, call) = play(world, 60).only<HelpCall>().first()
        assertEquals(CallStage.START, call.stage)
        assertTrue(tick in start + 1..start + 15, "He called at $tick")
    }

    @Test
    fun `Squad · a caller neither moves nor fires from the first tick of his call`() {
        for (seed in 1L..6L) for (gone in listOf(null, 150L)) {
            val world = walled("call", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 74.0, 60.0)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2))))).world(seed)
            val rules = real.with(Stage.INPUT) { if (it.tick == gone) it.soldier.pos = Vec2(190.0, 20.0) }
            val call = (1..330).firstNotNullOf { play(world, 1, rules).only<HelpCall>().firstOrNull()?.second }
            repeat(90) {
                val log = play(world, 1, rules)
                assertEquals(call.at, world.foe(1)!!.pos, "Seed $seed, tick ${world.tick}")
                assertEquals(0, log.count { (_, event) -> event is Event.Shot && event.who == 1L }, "Seed $seed, tick ${world.tick}")
            }
        }
    }
}
