package app.sherdil.ai.n027

import app.sherdil.rules.Action
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Guard
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** One soldier behind sandbags, or in the open, and nobody else. */
class HealerTest {
    private val scenario = Scenario("bags", Size(40.0, 40.0), soldier = Vec2(20.0, 21.1), cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(18.5, 20.0, 3.0, 0.6))))

    /** He takes his cover in the first half second, if at all, and is up from then on. */
    private inner class Scene(cover: Boolean) {
        val world = scenario.world(1).withBandages()
        private val healer = Healer { Input(aad = cover && it.tick < 15) }
        var started = 0
        val ended = mutableListOf<Boolean>()

        fun play(ticks: Int) = repeat(ticks) {
            Rules.BASE.step(world, healer(world))
            started += world.events.count { it is Event.HealStarted }
            world.events.filterIsInstance<Event.HealEnded>().mapTo(ended) { it.done }
        }

        fun hurt() = applyHit(world, Hit(world.soldier.id, 1.0, Cause.FALL, world.soldier.pos, by = null))
    }

    private fun scene(health: Double, cover: Boolean = true) = Scene(cover).apply {
        play(90)
        world.soldier.hp = health
    }

    @Test
    fun `Healer · he uses a bandage only below sixty health`() {
        assertEquals(0, scene(60.0).apply { play(300) }.started)
        assertEquals(1, scene(59.0).apply { play(300) }.started)
    }

    @Test
    fun `Healer · he ducks first, stays down until it is done, and gets up again`() {
        val scene = scene(59.0)
        assertEquals(Guard.PEEKING, scene.world.soldier.shelter?.guard)
        while (scene.started == 0 && scene.world.tick < 150) scene.play(1)
        assertIs<Action.Heal>(scene.world.soldier.action)
        while (scene.ended.isEmpty() && scene.world.tick < 400) {
            assertEquals(Guard.DUCKED, scene.world.soldier.shelter?.guard, "tick ${scene.world.tick}")
            scene.play(1)
        }
        assertEquals(listOf(true), scene.ended)
        assertEquals(74.0, scene.world.soldier.hp, 1e-6)
        scene.play(30)
        assertEquals(Guard.PEEKING, scene.world.soldier.shelter?.guard)
    }

    @Test
    fun `Healer · in the open he does not begin`() {
        val scene = scene(30.0, cover = false).apply { play(300) }
        assertNull(scene.world.soldier.shelter)
        assertEquals(0, scene.started)
    }

    @Test
    fun `Healer · he waits two seconds after a hit`() {
        val scene = scene(40.0)
        scene.hurt()
        scene.play(60)
        assertEquals(0, scene.started)
        scene.play(30)
        assertEquals(1, scene.started)
    }

    @Test
    fun `Healer · each bandage is one try, also when a hit breaks it off`() {
        val scene = scene(20.0)
        while (scene.started == 0 && scene.world.tick < 150) scene.play(1)
        scene.hurt()
        scene.play(1)
        assertNull(scene.world.soldier.action)
        scene.play(600)
        assertEquals(2, scene.started)
        assertTrue(scene.world.soldier.bag.isEmpty() && scene.world.soldier.hp < 60.0)
    }
}
