package app.sherdil.ai.fight

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.withMinds
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Posture
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.eyes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RealTest {
    private val rules = Rules.BASE.withFighting()

    /** A man on patrol, the soldier 25 m north of him, and sandbags a few steps from the patrol. The player holds his fire. */
    private fun patrol(vararg cover: ScenarioCover) = Scenario(
        "patrol", Size(60.0, 60.0), soldier = Vec2(30.0, 10.0),
        cover = cover.toList(),
        foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 35.0), Routine.Patrol(listOf(Vec2(30.0, 35.0), Vec2(30.0, 33.0))))),
    )

    private val sandbags = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(34.0, 30.0, 3.0, 0.8))
    private val quiet = Input(holdFire = true)

    private fun World.play(seconds: Double, rules: Rules, each: (List<Event>) -> Boolean) {
        repeat((seconds / DT).toInt()) {
            rules.step(this, quiet)
            if (each(events)) return
        }
    }

    @Test
    fun `Real · a man on patrol notices the soldier, takes cover and hits him`() {
        // Notice at most 3 s, 7 m at 4 m/s with two turns 3.5 s, then rounds of at most 1.6 s down, 0.5 s warning and
        // 0.3 s firing. A round hits with 0.66 * 0.6 = 0.39 less bloom, so a burst misses altogether in at most a third of the
        // cases, and 12 bursts miss once in half a million.
        val limit = 3 + 3.5 + 12 * 2.6
        for (seed in 1L..20L) {
            val world = patrol(sandbags).world(seed)
            val foe = world.foes.single()
            var combat = -1L
            var hidden = -1L
            var tell = -1L
            var shot = -1L
            var hurt = -1L
            world.play(limit, rules) { events ->
                for (event in events) when (event) {
                    is Changed -> if (combat < 0 && event.to is State.Combat) combat = world.tick
                    is Tell -> if (tell < 0 && event.act == Act.SHOT) tell = world.tick
                    is Event.Shot -> {
                        assertEquals(foe.id, event.who)
                        assertEquals(Posture.PEEK, foe.posture, "seed $seed: he fires from his cover")
                        if (shot < 0) shot = world.tick
                    }
                    is Event.Hit -> hurt = world.tick
                    else -> {}
                }
                val spot = Fighting.of(world)[foe].spot
                if (hidden < 0 && foe.stance == Stance.CROUCH) {
                    hidden = world.tick
                    assertTrue(distance(foe.pos, assertNotNull(spot).at) < 0.01)
                }
                if (hidden >= 0 && hurt < 0) {
                    assertTrue(distance(foe.pos, assertNotNull(spot).at) < 0.01, "seed $seed: he leaves his cover at ${world.tick}")
                    if (foe.stance == Stance.CROUCH) assertTrue(!lineOfSight(world, world.soldier.pos, world.soldier.eyes, foe.pos, foe.eyes), "seed $seed")
                }
                hurt >= 0
            }
            assertTrue(combat in 0..90, "seed $seed: combat at $combat")
            assertTrue(hidden > combat && tell > hidden && shot >= tell + 15 && hurt >= shot, "seed $seed: $combat $hidden $tell $shot $hurt")
            assertTrue(world.soldier.hp < Player.HP)
        }
    }

    @Test
    fun `Real · nobody fires through a wall, and without the fight nobody fires at all`() {
        val wall = ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 20.0, 60.0, 1.0))
        for (seed in 1L..5L) for ((world, rules) in listOf(patrol(sandbags, wall).world(seed) to rules, patrol(sandbags).world(seed) to Rules.BASE.withMinds())) {
            world.play(30.0, rules) { events -> events.none { it is Event.Shot }.also { assertTrue(it, "seed $seed") }.not() }
            assertEquals(Player.HP, world.soldier.hp)
        }
    }

    @Test
    fun `Real · without cover he fires from where he stands`() {
        for (seed in 1L..5L) {
            val world = patrol().world(seed)
            world.play(40.0, rules) { world.soldier.hp < Player.HP }
            assertTrue(world.soldier.hp < Player.HP, "seed $seed")
        }
    }

    @Test
    fun `Real · a fight goes on the same in a copied world`() {
        val world = patrol(sandbags).world(3)
        repeat(30) {
            world.play(0.5, rules) { false }
            val copy = world.copy()
            assertEquals(world.fingerprint(), copy.fingerprint())
            repeat(45) {
                rules.step(copy, quiet)
            }
            val again = world.copy()
            repeat(45) { rules.step(again, quiet) }
            assertEquals(copy.fingerprint(), again.fingerprint())
        }
        val copy = world.copy()
        repeat(300) {
            rules.step(world, quiet)
            rules.step(copy, quiet)
            assertEquals(world.fingerprint(), copy.fingerprint(), "tick ${world.tick}")
        }
    }

    @Test
    fun `Real · he fires three rounds a burst, stays down 0,8 to 1,6 s and changes an empty magazine down there`() {
        val world = patrol(sandbags).world(2)
        val foe = world.foes.single()
        world.soldier.hp = 1e6
        val shots = mutableListOf<Long>()
        world.play(120.0, rules) { events ->
            repeat(events.count { it is Event.Shot }) { shots += world.tick }
            false
        }
        val bursts = mutableListOf<MutableList<Long>>()
        for (shot in shots) if (bursts.isEmpty() || shot - bursts.last().last() > 10) bursts += mutableListOf(shot) else bursts.last() += shot
        assertTrue(bursts.size > 20, "${bursts.size} bursts")
        for (burst in bursts.dropLast(1)) assertEquals(listOf(0L, 3L, 6L), burst.map { it - burst[0] })
        val pauses = bursts.zipWithNext { a, b -> b.first() - a.last() }
        // Down, up and seen, then half a second of warning.
        for ((index, pause) in pauses.withIndex()) {
            if ((index + 1) % 10 == 0) assertTrue(pause >= foe.kind.weapon.reload * 30, "He refills in $pause ticks")
            else assertTrue(pause in 24 + 15..48 + 15 + 12, "pause $pause")
        }
    }

    @Test
    fun `Real · a man walking his patrol breaks it off for the same fight`() {
        for (seed in 1L..10L) {
            val route = listOf(Vec2(14.0, 38.0), Vec2(46.0, 38.0))
            val world = Scenario(
                "walk", Size(60.0, 60.0), soldier = Vec2(46.0, 12.0), cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(20.0, 33.0, 3.0, 0.8))),
                foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, route[0], Routine.Patrol(route))),
            ).world(seed)
            val foe = world.foes.single()
            var walked = 0.0
            var combat = false
            var hidden = false
            world.play(60.0, rules) { events ->
                if (!combat) walked = distance(foe.pos, route[0])
                combat = combat || events.any { it is Changed && it.to is State.Combat }
                hidden = hidden || foe.stance == Stance.CROUCH
                if (events.any { it is Event.Shot }) assertTrue(hidden, "seed $seed")
                world.soldier.hp < Player.HP
            }
            assertTrue(walked > 1.0, "seed $seed: he walked $walked m before he noticed")
            assertTrue(combat && hidden && world.soldier.hp < Player.HP, "seed $seed: $combat $hidden")
        }
    }

    @Test
    fun `Real · a patrol and a search go round a wall`() {
        val route = listOf(Vec2(20.0, 38.0), Vec2(20.0, 44.0))
        val world = Scenario(
            "wall", Size(60.0, 60.0), soldier = Vec2(58.0, 2.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(14.0, 41.0, 12.0, 0.4)), ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 20.0, 60.0, 0.4))),
            foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, route[0], Routine.Patrol(route))),
        ).world(seed = 1)
        val foe = world.foes.single()
        val visits = route.map { 0 }.toMutableList()
        world.play(90.0, rules) {
            for ((index, place) in route.withIndex()) if (distance(foe.pos, place) < 0.31) visits[index]++
            visits.all { it > 0 } && distance(foe.pos, route[0]) < 0.31 && world.tick > 600
        }
        assertTrue(visits.all { it > 0 }, "$visits")
        // Someone tells him of a place on the other side.
        val place = Vec2(20.0, if (foe.pos.y < 41) 43.5 else 38.5)
        raise(world, foe, Notice.ALERT, place)
        var nearest = 100.0
        world.play(20.0, rules) {
            nearest = minOf(nearest, distance(foe.pos, place))
            false
        }
        assertTrue(nearest < 0.6, "He came no nearer than $nearest m")
    }
}
