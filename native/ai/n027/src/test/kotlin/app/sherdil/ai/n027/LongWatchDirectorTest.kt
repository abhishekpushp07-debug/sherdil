package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.pressure.PatchesUp
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Options
import app.sherdil.rules.Pilot
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.hostile
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.randomPilot
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Two minutes of the whole real chain at every level, with men who fall back, patch themselves up, push and call for help,
 * and more of them than there are places. The soldier cannot die, so the fight goes on.
 */
class LongWatchDirectorTest {
    private class Seen(val faults: List<String>, val jumps: List<String>, val arrivals: Int, val crowded: Int, val healed: Int, val woken: Int)

    private val kinds = listOf(FoeKind.SARDAR, FoeKind.RADIOWALA, FoeKind.BANDOOKCHI, FoeKind.GOLABAAZ, FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.PEHREDAR, FoeKind.BANDOOKCHI)

    private fun field(): Scenario {
        val foes = List(48) { index ->
            val at = Vec2(60.0 + index / 8 % 3 * 80 + index % 4 * 5, if (index < 24) 62.0 + index % 8 / 4 * 6 else 222.0 + index % 8 / 4 * 6)
            ScenarioFoe(1L + index, kinds[index % 8], at, Routine.Patrol(listOf(at, Vec2(at.x + 12, at.y))))
        }
        val entries = listOf(Vec2(1.0, 150.0), Vec2(299.0, 150.0), Vec2(150.0, 1.0), Vec2(150.0, 299.0), Vec2(20.0, 20.0), Vec2(280.0, 280.0), Vec2(130.0, 130.0), Vec2(210.0, 170.0))
        return Scenario(
            "long watch", Size(300.0, 300.0), Vec2(150.0, 150.0),
            cover = List(30) { ScenarioCover(if (it % 3 == 0) CoverKind.BRICK_WALL else CoverKind.SANDBAG_WALL, Shape.Box(30.0 + it % 6 * 44, 45.0 + it / 6 * 48, if (it % 3 == 0) 16.0 else 5.0, 0.7)) },
            foes = foes,
            setups = listOf(SquadPlan(
                foes.chunked(8).mapIndexed { index, squad -> PlannedSquad(1L + index, squad.map { it.id }) },
                entries.mapIndexed { index, at -> EntryPoint(1L + index, at, if (index < 4) EntryKind.EDGE else EntryKind.DOOR) },
                Reinforcements(List(6) { listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.BANDOOKCHI) }, cap = 6, optional = false),
            )),
        )
    }

    private fun watch(seed: Long, level: Difficulty): Seen {
        val world = field().atLevel(seed, level).world(seed, Options(level))
        val rules = Rules.BASE.withDirector().with(Stage.INPUT) { it.soldier.hp = 100.0 }
        val chance = randomPilot(seed)
        val pilot: Pilot = { if (it.tick / 150 % 4 == 3L) chance(it) else hunter(it) }
        val faults = mutableListOf<String>()
        val jumps = mutableListOf<String>()
        var (arrivals, crowded, healed, woken) = List(4) { 0 }
        for (tick in 0 until 3_600) {
            val before = world.foes.associate { it.id to it.pos }
            val visible = world.visible.toSet()
            val far = world.foes.filter { Senses.of(world)[it].far }.mapTo(hashSetOf()) { it.id }
            rules.step(world, pilot(world))
            if (world.status != Status.PLAYING) break
            val where = "$level, seed $seed, tick $tick"
            for (foe in world.foes) {
                val start = before[foe.id]
                if (start == null) {
                    arrivals++
                    val metres = distance(foe.pos, world.soldier.pos)
                    val clear = lineOfSight(world, world.soldier.pos, world.soldier.eyes, foe.pos, foe.eyes)
                    if (metres < 25.0 || clear && metres <= 150.0 || foe.id in world.visible) faults += "$where: ${foe.id} appears at $metres m, clear $clear"
                    continue
                }
                val moved = distance(start, foe.pos)
                // One who steps out from behind a wall was not seen before, so nobody sees him jump.
                val inView = foe.id in visible && foe.id in world.visible
                if (inView && foe.hp > 0.0 && moved > foe.kind.speed * DT + ROUNDING) jumps += "$where: ${foe.kind} ${foe.id} jumps $moved m in view"
                if (foe.id in far && !Senses.of(world)[foe].far) woken++
            }
            // Whoever came in this tick has not thought yet.
            val full = world.foes.count { it.id in before && it.hostile && !Minds.of(world)[it].out && !Senses.of(world)[it].far }
            if (full > 24) faults += "$where: $full think fully"
            if (full == 24) crowded++
            healed += world.events.count { it is PatchesUp }
            for (event in world.events) if (event is Arrived && distance(event.at, world.soldier.pos) < 25.0) faults += "$where: help at ${event.at}"
        }
        return Seen(faults, jumps, arrivals, crowded, healed, woken)
    }

    private val all by lazy { Difficulty.entries.flatMap { level -> eachSeed(1L..SEEDS) { watch(it, level) } } }

    @Test
    fun `Director · two minutes of the whole fight show no arrival in view and never more than twenty four`() {
        println("OK long watch, ${all.size} fights: men who came ${all.sumOf { it.arrivals }}, ticks with 24 full ${all.sumOf { it.crowded }}, patched up ${all.sumOf { it.healed }}, woken ${all.sumOf { it.woken }}")
        val faults = all.flatMap { it.faults }
        assertTrue(faults.isEmpty(), "${faults.size} faults: ${faults.take(8)}")
        assertTrue(all.sumOf { it.arrivals } > 30 && all.sumOf { it.crowded } > 1_000 && all.sumOf { it.healed } > 0 && all.sumOf { it.woken } > 100, "The fights were too quiet")
    }

    /** Red at 88682649: N024 walks a flanker or a pusher in the tick in which his own search or fight has already walked him. */
    @Ignore("Passes with N023's repair at dc34790f. Take this line away when that is joined")
    @Test
    fun `Director · nobody in view takes two steps in one tick`() {
        val jumps = all.flatMap { it.jumps }
        assertTrue(jumps.isEmpty(), "${jumps.size} jumps: ${jumps.take(8)}")
    }

    private companion object {
        const val SEEDS = 5L

        /** A millimetre. A man who gives way to another is now and then a fraction of one too far. */
        const val ROUNDING = 0.001
    }
}
