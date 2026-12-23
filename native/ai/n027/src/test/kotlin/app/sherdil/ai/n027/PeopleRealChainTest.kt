package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.n026.Escaped
import app.sherdil.ai.n026.NerveLevel
import app.sherdil.ai.n026.NerveLost
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n026.Tied
import app.sherdil.ai.n026.tyingPilot
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.expectSquad
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.fighter
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.randomPilot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Prisoners, runners and squads that come in, in the whole real chain. */
class PeopleRealChainTest {
    private val rifle = FoeKind.BANDOOKCHI

    /** One squad that breaks, with a member 90 m off behind a wall, and a calm crowd beyond who fill the places. */
    private fun breaking(): World {
        val squad = listOf(
            ScenarioFoe(1, FoeKind.SARDAR, Vec2(150.0, 64.0)),
            ScenarioFoe(2, rifle, Vec2(144.0, 64.0)), ScenarioFoe(3, rifle, Vec2(156.0, 64.0)), ScenarioFoe(4, rifle, Vec2(141.0, 62.0)),
            ScenarioFoe(5, rifle, Vec2(159.0, 62.0)), ScenarioFoe(6, rifle, Vec2(162.0, 60.0)),
            ScenarioFoe(7, rifle, Vec2(153.0, 65.0)), ScenarioFoe(8, rifle, Vec2(150.0, 145.0)),
        )
        val crowd = List(30) { ScenarioFoe(9L + it, rifle, Vec2(115.0 + it % 15 * 5, 95.0 + it / 15 * 6)) }
        val plan = SquadPlan(listOf(PlannedSquad(1, squad.map { it.id })), listOf(EntryPoint(1, Vec2(150.0, 198.0), EntryKind.EDGE)))
        return Scenario(
            "breaking", Size(300.0, 200.0), Vec2(150.0, 50.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 90.0, 260.0, 0.5))), foes = squad + crowd,
            setups = listOf(plan),
        ).world(1)
    }

    @Test
    fun `Real people · whoever runs, gives up or is tied is never far, takes no place and moves once a tick`() {
        val world = breaking()
        val rules = Rules.BASE.withDirector().with(Stage.INPUT) { it.soldier.hp = 1_000.0 }
        val tying = tyingPilot { Input(holdFire = true) }
        val seen = mutableListOf<Event>()
        val ran = hashSetOf<Long>()
        var broken = false
        var wasFar = false
        var crowded = 0
        repeat(1_500) { tick ->
            val out = world.foes.filter { !it.hostile || Minds.of(world)[it].out }.associate { it.id to it.pos }
            wasFar = wasFar || Senses.of(world)[8].far
            val input = if (broken) tying(world) else Input(tap = (1L..6L).find { (world.foe(it)?.hp ?: 0.0) > 0.0 })
            rules.step(world, input)
            assertEquals(Status.PLAYING, world.status)
            for ((id, before) in out) {
                val foe = world.foe(id) ?: continue
                assertEquals(false, Senses.of(world)[foe].far, "Tick $tick: $id is far")
                val moved = distance(before, foe.pos)
                assertTrue(moved <= foe.kind.speed * DT + 1e-9, "Tick $tick: $id moved $moved m in one tick")
                if (foe.surrendered) assertEquals(0.0, moved, "Tick $tick: prisoner $id walks")
                if (moved > 0.0) ran += id
            }
            val able = world.foes.filter { it.hostile && !Minds.of(world)[it].out }
            // More men want a place than there are, so one given to a man who is out would be missing here. A calm man
            // far off wants none.
            val wanting = able.count { threatOf(world, it) > Threat.CALM || distance(it.pos, world.soldier.pos) < Near.BACK_WITHIN - 1 }
            // Whoever falls or breaks in this very tick may leave his empty until the next.
            val lost = world.foes.count { it.id !in out && it !in able }
            val full = able.count { !Senses.of(world)[it].far }
            assertTrue(full in minOf(24, wanting) - lost..24, "Tick $tick: $full near, $wanting want to be, $lost lost in this tick")
            if (wanting >= 24) crowded++
            seen += world.events.filter { it is Surrendered || it is Tied || it is Escaped }
            broken = broken || NerveLost(1, NerveLevel.BROKEN) in world.events
            for (id in Director.of(world).lived.keys) assertTrue(world.foe(id) != null, "Tick $tick: $id is gone but still owed ticks")
        }
        assertTrue(crowded > 1_000, "Only $crowded ticks had more men than places")
        assertTrue(wasFar && 8L in ran, "One was far when his squad broke, and ran")
        assertTrue(seen.any { it is Surrendered } && seen.any { it is Tied } && seen.any { it is Escaped }, "$seen")
    }

    private fun field() = Scenario(
        "field", Size(300.0, 300.0), Vec2(150.0, 150.0),
        cover = List(24) { ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(40.0 + it % 6 * 38, 60.0 + it / 6 * 55, 14.0, 0.8)) },
        foes = List(12) { ScenarioFoe(1L + it, FoeKind.entries[it % 4], Vec2(70.0 + it % 6 * 30, if (it < 6) 90.0 else 205.0)) },
    )

    private val gates = List(8) { Vec2(20.0 + it % 4 * 85, if (it < 4) 40.0 else 285.0) }

    private val bad = listOf(Vec2(150.0, 175.0), Vec2(100.0, 100.0), Vec2(200.0, 200.0))

    /** Every five seconds a squad wants to come. Every second one knows only entries in the middle of the field, and often has to wait. */
    private val busy = Rules.BASE.withDirector().with(Stage.INPUT) { world ->
        world.soldier.hp = 100.0
        if (world.tick % 150 == 60L && world.foes.size < 60) expectSquad(world, List(3) { rifle }, world.soldier.pos, bad + if (world.tick % 300 == 60L) gates else emptyList(), optional = false)
    }

    private fun walker(seed: Long): Pilot {
        val chance = randomPilot(seed)
        return { world -> if (world.tick / 60 % 3 == 2L) fighter(world) else chance(world) }
    }

    @Test
    fun `Real people · no squad comes in near him or in clear view`() {
        var men = 0
        for (seed in 1L..12L) {
            val world = field().world(seed)
            val pilot = walker(seed)
            repeat(1_200) { tick ->
                val before = world.foes.mapTo(hashSetOf()) { it.id }
                busy.step(world, pilot(world))
                assertEquals(Status.PLAYING, world.status)
                for (foe in world.foes) if (foe.id !in before) {
                    men++
                    val metres = distance(foe.pos, world.soldier.pos)
                    assertTrue(metres >= 25.0, "Seed $seed, tick $tick: $metres m")
                    val clear = lineOfSight(world, world.soldier.pos, world.soldier.eyes, foe.pos, foe.eyes) || lineOfSight(world, foe.pos, foe.eyes, world.soldier.pos, world.soldier.eyes)
                    assertTrue(metres > 150.0 || !clear, "Seed $seed, tick $tick: in clear view at $metres m")
                    assertTrue(foe.id !in world.visible, "Seed $seed, tick $tick")
                }
            }
        }
        assertTrue(men > 200, "Only $men men came")
    }

    @Test
    fun `Real people · copies and the replay are the same in every tick while squads come in`() {
        val world = field().world(4)
        val pilot = walker(4)
        val log = InputLog("field", 4)
        val prints = mutableListOf<String>()
        val inputs = mutableListOf<Input>()
        var arrivals = 0
        while (world.tick < 900 && world.status == Status.PLAYING) {
            val copy = world.copy()
            val input = pilot(world)
            inputs += input
            log.record(world, input)
            busy.step(world, input)
            busy.step(copy, input)
            prints += world.fingerprint()
            assertEquals(prints.last(), copy.fingerprint(), "Tick ${world.tick}: the copy")
            arrivals += world.events.count { it is Arrived }
        }
        assertTrue(arrivals >= 3, "Only $arrivals squads came")
        val again = field().world(4)
        for ((tick, input) in inputs.withIndex()) {
            busy.step(again, input)
            assertEquals(prints[tick], again.fingerprint(), "Tick $tick: the replay")
        }
        assertEquals(prints.last(), log.play(field(), busy).fingerprint())
    }
}
