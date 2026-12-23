package app.sherdil.ai.fight

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.Action
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.guard
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Two measured fights at 30 m. Both print what they found, whether or not it is good enough. */
class ArenaTest {
    private val rules = Rules.BASE.withFighting()

    private fun rate(part: Int, of: Int) = if (of == 0) Double.NaN else part.toDouble() / of

    /** One rifleman and the soldier, each behind low stone, 30 m apart. */
    private fun duel(seed: Long) = Scenario(
        "duel", Size(60.0, 60.0), Vec2(30.0, 14.0),
        listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(28.5, 14.7, 3.0, 0.6)), ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(28.5, 42.7, 3.0, 0.6))),
        foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 44.0))),
    ).world(seed, Options(Difficulty.JAWAN)).also { it.foes[0].heading = headingOf(it.soldier.pos - it.foes[0].pos) }

    @Test
    fun `Run · a duel at thirty metres on Jawan stays inside its bounds`() {
        val seeds = 1L..120L
        var wins = 0
        var longestOpen = 0
        val fired = mutableMapOf<Guard, Int>()
        val hit = mutableMapOf<Guard, Int>()
        var blind = 0
        for (seed in seeds) {
            val world = duel(seed)
            val foe = world.foes[0]
            var begun = false
            var open = 0
            while (world.status == Status.PLAYING && foe.hp > 0 && world.tick < 180 * 30) {
                // Both know of each other before the first round. He is up while the other man shows himself, and reloads down.
                if (world.events.any { it is Tell && it.act == Act.SHOT }) begun = true
                val reloads = world.soldier.gun?.rounds == 0 || world.soldier.action is Action.Reload
                val guard = world.soldier.guard
                rules.step(world, Input(aad = reloads || begun && foe.stance != Stance.STAND, holdFire = !begun))
                for ((index, event) in world.events.withIndex()) {
                    if (event is Event.Shot && event.who == foe.id) {
                        if (world.events.getOrNull(index + 1) is BlindShot) blind++ else fired.merge(guard, 1, Int::plus)
                    }
                    if (event is Event.Hit && event.who == foe.id && event.cause == Cause.BULLET) hit.merge(guard, 1, Int::plus)
                }
                val up = fighterOf(world, foe).plan?.step in setOf(Step.LOOK, Step.TELL, Step.FIRE)
                open = if (up || fighterOf(world, foe).plan == null || hides(world, foe.pos, world.soldier.pos)) 0 else open + 1
                longestOpen = max(longestOpen, open)
            }
            if (foe.hp <= 0) wins++
        }
        val shots = fired.values.sum() + blind
        println("arena duel: rounds $shots, blind $blind, aimed ${fired.toSortedMap()}, hits ${hit.toSortedMap()}, longest open %.2f s, won $wins of ${seeds.count()}".format(longestOpen / 30.0))
        val exposed = rate(hit[Guard.OPEN] ?: 0, fired[Guard.OPEN] ?: 0)
        println("arena duel: exposed %.3f, peeking %.3f".format(exposed, rate(hit[Guard.PEEKING] ?: 0, fired[Guard.PEEKING] ?: 0)))
        val sound = longestOpen <= 60 && exposed in 0.33..0.43 && wins >= 72 && shots >= 200
        println("arena duel: ${if (sound) "OK" else "FAIL"} checked $shots")
        assertTrue(sound)
    }

    @Test
    fun `Combat · the warning before an aimed burst is longer on an easier level`() {
        for ((level, seconds) in Difficulty.entries.zip(listOf(1.1, 0.8, 0.65, 0.6))) {
            val world = Scenario("warning", Size(60.0, 60.0), Vec2(30.0, 14.0), foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 44.0)))).world(1, Options(level))
            world.foes[0].heading = headingOf(world.soldier.pos - world.foes[0].pos)
            var told: Long? = null
            var bursts = 0
            while (world.tick < 60 * 30) {
                world.soldier.hp = 1e6
                rules.step(world, Input(holdFire = true))
                if (told != null && world.events.any { it is Event.Shot }) {
                    assertEquals((seconds * 30).roundToInt(), (world.tick - told).toInt(), "$level")
                    told = null
                    bursts++
                }
                world.events.filterIsInstance<Tell>().singleOrNull { it.act == Act.SHOT }?.let {
                    assertEquals(seconds, it.seconds, "$level")
                    told = world.tick
                }
            }
            assertTrue(bursts > 10, "$level: $bursts bursts")
        }
    }

    private class Level(val delay: Double, val hits: Double, val damage: Double)

    @Test
    fun `Run · on a harder level the first round comes sooner and does more damage a minute`() {
        val seeds = 1L..40L
        val levels = Difficulty.entries.map { level ->
            var delay = 0
            var rounds = 0
            var hits = 0
            var damage = 0.0
            for (seed in seeds) {
                val world = Scenario("levels", Size(60.0, 60.0), Vec2(30.0, 14.0), foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 44.0)))).world(seed, Options(level))
                val foe = world.foes[0]
                foe.heading = headingOf(world.soldier.pos - foe.pos)
                var noticed: Long? = null
                var first: Long? = null
                while (world.tick < (noticed ?: 0) + 60 * 30) {
                    world.soldier.hp = 1e6
                    rules.step(world, Input(holdFire = true))
                    if (noticed == null && mindOf(world, foe).state is State.Combat) noticed = world.tick
                    for (event in world.events) {
                        if (event is Event.Shot && event.who == foe.id) {
                            rounds++
                            if (first == null) first = world.tick
                        }
                        if (event is Event.Hit && event.who == foe.id) {
                            hits++
                            damage += event.damage
                        }
                    }
                }
                delay += (checkNotNull(first) - checkNotNull(noticed)).toInt()
            }
            Level(delay / 30.0 / seeds.count(), rate(hits, rounds), damage / seeds.count()).also {
                println("arena levels: $level first round after %.2f s, hits %.3f, damage a minute %.1f".format(it.delay, it.hits, it.damage))
            }
        }
        val wanted = listOf(1.26, 0.9, 0.72, 0.6)
        val sound = levels.zip(wanted).all { (level, seconds) -> abs(level.delay - seconds) <= 0.1 } && levels.zipWithNext().all { (easier, harder) -> harder.damage > easier.damage }
        println("arena levels: ${if (sound) "OK" else "FAIL"} checked ${levels.size * seeds.count()}")
        assertTrue(sound)
    }
}
