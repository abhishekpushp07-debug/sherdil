package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.Told
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Kit
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The whole enemy in plain scenarios. The tests give controls and look on, and set nothing. */
class RealDirectorTest {
    private val rules = Rules.BASE.withDirector()

    private fun patrol(id: Long, kind: FoeKind, from: Vec2, to: Vec2) = ScenarioFoe(id, kind, from, Routine.Patrol(listOf(from, to)))

    /** A radio man and a rifleman walk towards the soldier's sandbags. Two more patrol ninety metres away. Of the entries only the last two are hidden. */
    private fun camp() = Scenario(
        "camp", Size(400.0, 400.0), soldier = Vec2(200.0, 250.0),
        cover = listOf(
            ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(197.0, 248.8, 6.0, 0.6)),
            ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(100.0, 330.0, 60.0, 1.0)),
            ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(60.0, 215.0, 1.0, 60.0)),
        ),
        kit = Kit(ArmourLevel.THREE, ArmourLevel.THREE),
        foes = listOf(
            patrol(1, FoeKind.RADIOWALA, Vec2(200.0, 200.0), Vec2(200.0, 214.0)),
            patrol(2, FoeKind.BANDOOKCHI, Vec2(203.0, 200.0), Vec2(203.0, 214.0)),
            patrol(3, FoeKind.RADIOWALA, Vec2(180.0, 160.0), Vec2(210.0, 160.0)),
            patrol(4, FoeKind.BANDOOKCHI, Vec2(180.0, 157.0), Vec2(210.0, 157.0)),
        ),
        setups = listOf(
            SquadPlan(
                listOf(PlannedSquad(1, listOf(1, 2)), PlannedSquad(2, listOf(3, 4))),
                listOf(EntryPoint(1, Vec2(150.0, 200.0), EntryKind.DOOR), EntryPoint(2, Vec2(130.0, 340.0), EntryKind.DOOR), EntryPoint(3, Vec2(50.0, 245.0), EntryKind.DOOR)),
            ),
        ),
    )

    /** What happened in one run, in ticks. */
    private class Story(val seen: Long, val woken: Long, val sent: Long, val arrived: Long?)

    /**
     * The soldier ducks behind his sandbags and looks out again and again. Once the call is out he shoots back.
     * Whatever a squad does on its arrival is checked in the tick in which it comes.
     */
    private fun play(seed: Long): Story {
        val world = camp().world(seed)
        fun man(id: Long) = checkNotNull(world.foe(id))
        var seen: Long? = null
        var woken: Long? = null
        var sent: Long? = null
        for (tick in 0L until 2_700L) {
            val before = world.foes.map { it.id }
            rules.step(world, Input(aad = sent == null && seen != null && tick % 60 < 45, holdFire = sent == null))
            assertEquals(Status.PLAYING, world.status, "Seed $seed, tick $tick")
            if (seen == null && Minds.of(world)[man(1)].state is State.Combat) seen = tick
            if (woken == null) {
                if (world.events.any { it is Told && it.receiver == 3L }) woken = tick
                for (id in listOf(3L, 4L)) assertEquals(woken == null, world.isFar(man(id)), "Seed $seed, tick $tick, man $id")
            } else if (tick == woken + 1) {
                for (id in listOf(3L, 4L)) assertTrue(Minds.of(world)[man(id)].state is State.Alert, "He thinks one tick later")
            }
            if (world.events.any { it is HelpCall && it.stage == CallStage.SENT }) sent = tick
            if (world.events.none { it is Arrived }) continue
            val fresh = world.foes.filter { it.id !in before }
            assertTrue(fresh.isNotEmpty())
            for (each in fresh) {
                val metres = distance(world.soldier.pos, each.pos)
                assertTrue(metres >= 25.0 && (metres > 150.0 || !plainSight(world, world.soldier.pos, each.pos)), "Seed $seed: ${each.pos} is not fair")
            }
            return Story(checkNotNull(seen), checkNotNull(woken), checkNotNull(sent), tick)
        }
        return Story(assertNotNull(seen, "Nobody saw him"), assertNotNull(woken, "The patrol slept on"), assertNotNull(sent, "Nobody called"), arrived = null)
    }

    @Test
    fun `Real · a man who sees the soldier wakes a far patrol by radio and calls for help`() {
        for (seed in 1L..5L) with(play(seed)) {
            println("OK real camp, seed $seed: seen at tick $seen, the patrol woke at $woken, the call was out at $sent, help came at $arrived")
            assertTrue(woken - seen <= 90, "The patrol wakes within three seconds")
            assertTrue(sent - seen in 330..450, "Eight seconds of fighting and three on the radio")
        }
    }

    @Ignore("Needs N025.15: a call that is out brings no squad yet, because nothing puts one on the due list")
    @Test
    fun `Real · the director brings help from a fair place and wakes a far patrol in time`() {
        for (seed in 1L..5L) with(play(seed)) {
            assertTrue(woken < sent, "The patrol was awake long before")
            assertTrue(assertNotNull(arrived, "Nobody came") - sent in 1_200..1_801, "Help comes after forty to sixty seconds")
        }
    }

    /** They stand and look away from him, so only their ears help them. At 80 m he is beyond their sight, and they have to come nearer first. */
    @Test
    fun `Real · men who look away from the soldier answer his first shot within seconds`() {
        for ((metres, seconds) in listOf(30.0 to 3, 40.0 to 3, 80.0 to 40)) for (seed in 1L..10L) {
            val men = List(3) { ScenarioFoe(1L + it, FoeKind.BANDOOKCHI, Vec2(196.0 + it * 4, 250.0 - metres)) }
            val world = Scenario("away", Size(400.0, 400.0), Vec2(200.0, 250.0), foes = men, setups = listOf(SquadPlan(listOf(PlannedSquad(1, listOf(1, 2, 3)))))).world(seed)
            var first: Long? = null
            var turned: Long? = null
            var answered: Long? = null
            for (tick in 0L until 1_800L) {
                // One shot, and then he only waits.
                rules.step(world, Input(holdFire = first != null))
                if (first == null) {
                    if (world.events.any { it is Event.Shot && it.who == world.soldier.id }) first = tick
                    continue
                }
                val left = world.foes.filter { it.hp > 0.0 }
                if (turned == null && left.all { Minds.of(world)[it].state != State.Routine }) turned = tick
                if (world.events.any { it is Event.Shot && it.who != world.soldier.id }) {
                    answered = tick
                    break
                }
            }
            println("OK real away, $metres m, seed $seed: first shot at tick $first, all alarmed at $turned, first answer at $answered")
            assertTrue(assertNotNull(turned) - checkNotNull(first) <= 2, "Everyone alive heard it")
            assertTrue(assertNotNull(answered, "Nobody answered from $metres m") - first <= seconds * 30, "$metres m, seed $seed")
        }
    }
}
