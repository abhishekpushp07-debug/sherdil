package app.sherdil.ai.n027

import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.forward
import app.sherdil.rules.hostile
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * At most twenty four think fully, for N027.30. Sixty authored men stand round the soldier on each level, so many more want
 * a place than there are. The director's own word for who is far is not enough here: whoever he set aside must not change his
 * mind, announce anything or shoot in that tick. The soldier cannot die, so the fight goes on.
 */
class CrowdRun {
    private class Seen(val men: Int, val most: Int, val ticksAtMost: Int, val mostClose: Int, val short: Int, val deeds: Int, val mostDeeds: Int, val faults: List<String>)

    private val kinds = listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.BANDOOKCHI, FoeKind.RADIOWALA, FoeKind.GOLABAAZ)
    private val rules = Rules.BASE.withDirector().with(Stage.INPUT) { it.soldier.hp = 100.0 }

    private val crowd = Vec2(150.0, 150.0).let { middle ->
        Scenario(
            "crowd", Size(300.0, 300.0), middle,
            cover = List(12) { index -> (middle + forward(index * PI / 6) * 24.0).let { ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(it.x - 1.5, it.y - 0.3, 3.0, 0.6)) } },
            foes = List(60) { index ->
                val at = middle + forward(index * 2 * PI / 20) * (36.0 + index / 20 * 12)
                ScenarioFoe(1L + index, kinds[index % kinds.size], at, Routine.Patrol(listOf(at, at + Vec2(4.0, 0.0))))
            },
        )
    }

    private fun play(seed: Long, level: Difficulty): Seen {
        val scenario = crowd.atLevel(seed, level)
        val options = Options(level)
        val world = scenario.world(seed, options)
        val men = world.foes.size
        val log = InputLog(scenario.id, seed, options = options)
        val pilot = hunter
        var aside = setOf<Long>()
        val faults = mutableListOf<String>()
        var (most, ticksAtMost, mostClose, short) = List(4) { 0 }
        var (deeds, mostDeeds) = List(2) { 0 }
        // Everyone has thought by the end of this stage, and nobody can be woken before the tick ends.
        val watched = rules.with(Stage.AI) { now ->
            val here = now.foes.filter { it.hp > 0.0 && it.hostile && !Minds.of(now)[it].out }
            val (far, near) = here.partition { Senses.of(now)[it].far }
            aside = far.mapTo(hashSetOf()) { it.id }
            // Without the limit each of these would think.
            val close = here.count { distance(it.pos, now.soldier.pos) < 75.0 }
            if (near.size > 24) faults += "tick ${now.tick}: ${near.size} think fully"
            if (near.size == 24) ticksAtMost++
            if (close > 24) short++
            most = maxOf(most, near.size)
            mostClose = maxOf(mostClose, close)
        }
        repeat(60 * TICKS_PER_SECOND) {
            val input = pilot(world)
            log.record(world, input)
            watched.step(world, input)
            val acted = world.events.mapNotNull { event ->
                when (event) {
                    is Changed -> event.who
                    is Acted -> event.who
                    is Event.Shot -> event.who.takeIf { it != world.soldier.id }
                    else -> null
                }
            }.toSet()
            deeds += acted.size
            mostDeeds = maxOf(mostDeeds, acted.size)
            if (acted.size > 24) faults += "tick ${world.tick}: ${acted.size} act"
            for (id in acted) if (id in aside) faults += "tick ${world.tick}: $id was set aside and acts"
        }
        assertEquals(world.fingerprint(), log.play(scenario, rules).fingerprint(), "$level, seed $seed: the log plays the same fight without the watch")
        return Seen(men, most, ticksAtMost, mostClose, short, deeds, mostDeeds, faults)
    }

    @Test
    fun `Run · at most twenty four think fully on every level`() {
        for (level in Difficulty.entries) {
            val all = eachSeed(1L..5L) { play(it, level) }
            val faults = all.flatMap { it.faults }
            println("$level: men ${all[0].men}, fights ${all.size}, most who thought fully ${all.maxOf { it.most }}, ticks with 24 ${all.sumOf { it.ticksAtMost }}, most within 75 m ${all.maxOf { it.mostClose }}, " +
                "ticks with more than 24 there ${all.sumOf { it.short }}, deeds ${all.sumOf { it.deeds }}, most in one tick ${all.maxOf { it.mostDeeds }}, faults ${faults.size}, replayed alike ${all.size}")
            assertTrue(faults.isEmpty(), "$level: ${faults.take(5)}")
            // With places to spare this would show nothing.
            assertTrue(all.all { it.most == 24 && it.short > TICKS_PER_SECOND && it.deeds > 100 }, "$level: too few wanted to think")
        }
        println("arena crowd: OK checked ${Difficulty.entries.size}")
    }
}
