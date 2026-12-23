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
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Scenario
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertIsNot
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CallTest {
    private val help = listOf(FoeKind.SARDAR, FoeKind.BANDOOKCHI, FoeKind.DHAAVA)

    /** Help can come from behind the wall. */
    private val hidden = EntryPoint(1, Vec2(150.0, 100.0), EntryKind.DOOR)

    private fun plan(vararg squads: List<Long>, cap: Int = 1, entry: EntryPoint = hidden) = SquadPlan(
        squads.mapIndexed { index, men -> PlannedSquad(index + 1L, men) }, listOf(entry), Reinforcements(listOf(help, listOf(FoeKind.GOLABAAZ)), cap),
    )

    /** Man 1 sees the soldier and fights for as long as he lives. Man 2 stands behind the wall in earshot. */
    private fun fight(first: FoeKind = FoeKind.RADIOWALA, second: FoeKind = FoeKind.BANDOOKCHI) =
        walled("call", man(1, 50.0, 60.0, first), man(2, 74.0, 60.0, second)).with(plan(listOf(1, 2))).world(1)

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
        val deaf = walled("deaf", man(1, 50.0, 60.0), man(2, 76.0, 60.0, FoeKind.RADIOWALA)).with(plan(listOf(1, 2))).world(1)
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
            assertEquals(listOf(call.at, Stance.CROUCH, Vec2(0.0, 0.0)), world.foe(2)!!.run { listOf(pos, stance, velocity) }, "Tick ${world.tick}")
        }
        assertEquals(CallStage.SENT, until<HelpCall>(world).stage)
        // His next fight begins without a pause.
        assertEquals(false, fighterOf(world, world.foe(2)!!).busy)
    }

    @Test
    fun `Squad · the call starts at eight seconds wherever he stands`() {
        for (seed in 1L..5L) for (x in listOf(44.0, 50.0, 54.0)) {
            val world = walled("call", man(1, x, 60.0, FoeKind.RADIOWALA)).with(plan(listOf(1))).world(seed)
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
            val world = walled("call", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 74.0, 60.0)).with(plan(listOf(1, 2))).world(seed)
            val rules = real.with(Stage.INPUT) { if (it.tick == gone) it.soldier.pos = Vec2(190.0, 20.0) }
            val call = (1..330).firstNotNullOf { play(world, 1, rules).only<HelpCall>().firstOrNull()?.second }
            assertTrue(fighterOf(world, world.foe(1)!!).busy)
            repeat(90) {
                val log = play(world, 1, rules)
                assertEquals(call.at, world.foe(1)!!.pos, "Seed $seed, tick ${world.tick}")
                assertEquals(0, log.count { (_, event) -> event is Event.Shot && event.who == 1L }, "Seed $seed, tick ${world.tick}")
            }
        }
    }

    @Test
    fun `Squad · a caller who is already looking for the soldier stops at once`() {
        val world = fight()
        begin(world)
        play(world, 60)
        world.soldier.pos = Vec2(190.0, 20.0)
        val call = until<HelpCall>(world)
        assertIsNot<State.Combat>(world.state(1))
        play(world, 90)
        assertEquals(call.at, world.foe(1)!!.pos)
    }

    @Test
    fun `Squad · help arrives between forty and sixty seconds`() {
        val rules = real.withArrivals()
        fun arrivals(scenario: Scenario, seed: Long): Pair<List<Long>, List<Long>> {
            val log = play(scenario.world(seed), 2_400, rules)
            val sent = log.only<HelpCall>().filter { it.second.stage == CallStage.SENT }.map { it.first }
            return sent to log.only<Arrived>().map { it.first }
        }
        val alone = walled("help", man(1, 50.0, 60.0, FoeKind.RADIOWALA)).with(plan(listOf(1)))
        for (seed in 1L..5L) {
            val (sent, came) = arrivals(alone, seed)
            assertEquals(sent to came, arrivals(alone, seed), "The same seed gives the same time")
            assertEquals(0L, (came.single() - sent.single()) % TICKS_PER_SECOND, "Whole seconds")
        }
        // The seed decides, from the first second to the last.
        val waits = (1L..150L).map { seed ->
            val world = alone.world(seed)
            until<HelpCall>(world)
            until<HelpCall>(world) { it.stage == CallStage.SENT }
            Squads.of(world).coming.single().since - (world.tick - 1)
        }
        assertEquals(listOf(1_200L, 1_800L), listOf(waits.min(), waits.max()))

        // A copy taken while they are on their way brings the same men, and that they are coming is part of the state.
        val world = alone.world(1)
        play(world, 1_000, rules)
        val copy = world.copy()
        val print = world.fingerprint()
        assertEquals(print, copy.fingerprint())
        val without = world.copy()
        Squads.of(without).coming.clear()
        assertNotEquals(print, without.fingerprint())
        for (run in listOf(world, copy)) assertEquals(hidden.pos, play(run, 1_400, rules).only<Arrived>().single().second.at)
        assertEquals(world.fingerprint(), copy.fingerprint())
        assertEquals(help, world.foes.drop(1).map { it.kind })

        // Two squads call in the same moment. The cap says how many get help, each its own squad.
        val two = walled("two", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 46.0, 60.0, FoeKind.RADIOWALA))
        for (cap in 1..2) {
            val (sent, came) = arrivals(two.with(plan(listOf(1), listOf(2), cap = cap)), 1)
            assertEquals(2 to cap, sent.size to came.size)
        }
        val both = two.with(plan(listOf(1), listOf(2), cap = 2)).world(1)
        until<HelpCall>(both)
        play(both, 89)
        val calls = play(both, 1).only<HelpCall>().map { it.second }
        val sent = Squads.of(both).coming.map { it.due }
        assertEquals(calls.map { it.contact } to 2, sent.map { it.call } to sent.map { it.id }.toSet().size)
        assertEquals<List<DueSquad?>>(sent, calls.map { answer(both, it) })
        play(both, 2_000, rules)
        assertEquals((help + FoeKind.GOLABAAZ).sorted(), both.foes.drop(2).map { it.kind }.sorted())
    }

    @Test
    fun `Squad · nobody calls when no help is left`() {
        val none = walled("none", man(1, 50.0, 60.0, FoeKind.RADIOWALA)).with(SquadPlan(listOf(PlannedSquad(1, listOf(1))))).world(1)
        assertEquals(emptyList(), stages(play(none, 900)))

        // Man 2 looks the other way until the call of the first squad is out.
        val late = walled("late", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 46.0, 60.0, FoeKind.RADIOWALA))
        val hold = real.with(Stage.INPUT) { it.foe(2)!!.heading = if (it.tick < 400) PI else 0.0 }
        for (cap in 1..2) {
            val world = late.with(plan(listOf(1), listOf(2), cap = cap)).world(1)
            assertEquals(cap, play(world, 1_200, hold).only<HelpCall>().count { it.second.stage == CallStage.START })
        }
    }

    @Test
    fun `Squad · help waits while its entry is in sight`() {
        val rules = real.withArrivals()
        val blocked = plan(listOf(1), entry = EntryPoint(1, Vec2(50.0, 150.0), EntryKind.DOOR))
        val scenario = walled("seen", man(1, 50.0, 60.0, FoeKind.RADIOWALA))
        val world = scenario.with(blocked).world(1)
        val log = play(world, 2_400, rules)
        assertEquals(0, log.only<Arrived>().size)
        val call = log.only<HelpCall>().first().second
        val copy = world.copy()
        // Those who wait know who called for them, and the fight may keep only optional help waiting.
        val due = Squads.of(world).due.single()
        assertEquals(listOf(call.at, true, call.contact), listOf(due.caller, due.optional, due.call))
        for (run in listOf(world, copy)) {
            run.soldier.pos = Vec2(190.0, 20.0)
            assertEquals(1, play(run, 1, rules).only<Arrived>().size)
        }
        assertEquals(world.fingerprint(), copy.fingerprint())

        val story = scenario.with(blocked.copy(reinforcements = blocked.reinforcements?.copy(optional = false))).world(1)
        play(story, 2_400, rules)
        assertEquals(false, Squads.of(story).due.single().optional)
    }

    @Test
    fun `Squad · one call brings one squad, also after a save and after its arrival`() {
        val rules = real.withArrivals()
        val scenario = walled("twice", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 46.0, 60.0, FoeKind.RADIOWALA))
        var world = scenario.with(plan(listOf(1), listOf(2), cap = 1)).world(1)
        assertFailsWith<IllegalArgumentException> { answer(world, until<HelpCall>(world)) }
        play(world, 89)
        // Both squads call in the same tick, and there is help for the first.
        val (first, second) = play(world, 1).only<HelpCall>().map { it.second }
        val sent = assertNotNull(answer(world, first))
        assertEquals(first.contact, sent.call)
        fun checkAgain(expected: DueSquad?) {
            val before = world.fingerprint()
            assertEquals(expected to null, answer(world, first) to answer(world, second))
            assertEquals(before, world.fingerprint(), "Asking again changes nothing")
        }
        checkAgain(sent)
        world = saved(world)
        checkAgain(sent)
        // He waits outside for a while, then he comes in.
        play(world, 1_900)
        assertEquals(listOf(sent), Squads.of(world).due)
        world = saved(world)
        checkAgain(sent)
        assertEquals(sent.id, play(world, 1, rules).only<Arrived>().single().second.squad)
        checkAgain(null)
        world = saved(world)
        checkAgain(null)
        assertEquals(0, play(world, 1_900, rules).only<Arrived>().size)
    }

    @Test
    fun `Squad · the sardar can call too`() {
        fun calls(world: World, stop: (Long) -> Unit = {}): List<Pair<Long, CallStage>> = buildList {
            repeat(1_200) {
                stop(world.tick)
                addAll(play(world, 1).only<HelpCall>().map { it.second.caller to it.second.stage })
            }
        }
        val radio = listOf(1L to CallStage.START, 1L to CallStage.SENT)
        val sardar = listOf(2L to CallStage.START, 2L to CallStage.SENT)

        // Both know where the soldier is. The Sardar calls only when the radio man is out of it, and once is enough.
        assertEquals(radio, calls(fight(second = FoeKind.SARDAR)))
        for (stop in listOf<(Foe) -> Unit>({ it.hp = 0.0 }, { it.surrendered = true })) {
            val early = fight(second = FoeKind.SARDAR)
            // The Sardar sees for himself, so the fight goes on without the first man.
            early.foe(2)!!.pos = Vec2(46.0, 60.0)
            assertEquals(sardar, calls(early) { if (it == 100L) stop(early.foe(1)!!) })
            val late = fight(second = FoeKind.SARDAR)
            late.foe(2)!!.pos = Vec2(46.0, 60.0)
            var started = -1L
            val log = calls(late) { tick ->
                if (squad(late).call != null && started < 0) started = tick
                if (started >= 0 && tick == started + 40) stop(late.foe(1)!!)
            }
            assertEquals(listOf(1L to CallStage.START, 1L to CallStage.CUT) + sardar, log)
        }

        // The radio man is out of earshot, but the Sardar reports to him by radio, and he calls. A Sardar whom nobody told does not.
        fun apart(near: FoeKind, away: FoeKind) =
            walled("apart", man(1, 50.0, 60.0), man(2, 46.0, 60.0, near), man(3, 90.0, 60.0, away)).with(plan(listOf(1, 2, 3))).world(1)
        assertEquals(listOf(3L to CallStage.START, 3L to CallStage.SENT), calls(apart(FoeKind.SARDAR, FoeKind.RADIOWALA)))
        assertEquals(emptyList(), calls(apart(FoeKind.BANDOOKCHI, FoeKind.SARDAR)))
    }

    @Test
    fun `Squad · call events carry place and time`() {
        val rules = real.withArrivals()
        val two = walled("two", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 46.0, 60.0, FoeKind.RADIOWALA))
        for (seed in 1L..3L) {
            val world = two.with(plan(listOf(1), listOf(2), cap = 1)).world(seed)
            val begun = play(world, 330, rules).only<HelpCall>()
            assertEquals(listOf(CallStage.START to null, CallStage.START to null), begun.map { it.second.stage to it.second.eta })
            // Each names his own squad and the place where he kneels. Either may be the first.
            assertEquals(listOf(1L, 2L).associateWith { world.foe(it)!!.pos }, begun.associate { it.second.squad to it.second.at })

            val log = play(world, 2_100, rules)
            val sent = log.only<HelpCall>()
            assertEquals(begun.map { it.second.run { listOf(squad, caller, at, contact) } }, sent.map { it.second.run { listOf(squad, caller, at, contact) } })
            // There is help for one of them. Nobody waits for the other.
            val (tick, arrived) = log.only<Arrived>().single()
            assertEquals(listOf((tick - sent[0].first) / TICKS_PER_SECOND, null), sent.map { it.second.eta?.toLong() })
            assertEquals(hidden.pos, arrived.at)
            assertEquals(Squads.of(world)[world.foes[2]]?.id, arrived.squad)
        }

        // A call that was cut promises nothing, but says where it was.
        val world = fight()
        val call = until<HelpCall>(world)
        world.foe(1)!!.hp = 0.0
        assertEquals(call.copy(stage = CallStage.CUT), until<HelpCall>(world))
    }
}
