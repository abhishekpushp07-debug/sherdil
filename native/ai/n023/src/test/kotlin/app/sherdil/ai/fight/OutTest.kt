package app.sherdil.ai.fight

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Men who have left the fight, and men without a gun. */
class OutTest {
    private val exit = Vec2(30.0, 55.0)
    private val rules = Rules.BASE.withFighting()

    /** Another phase that walks everyone who is out to the exit, after the fight has had its turn. */
    private val running = rules.with(Stage.AI) { world ->
        for (foe in world.foes) if (mindOf(world, foe).out && walks(world, foe) == Walk.STUCK) error("Foe ${foe.id} found no way")
    }

    private fun walks(world: World, foe: Foe) = followPath(world, foe, exit, foe.kind.speed)

    private fun World.play(ticks: Int, rules: Rules = this@OutTest.rules, each: (List<Event>) -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each(events)
    }

    /** A long wall stands between him and the exit. */
    private fun fighting(): World = Scenario(
        "out", Size(60.0, 60.0), Vec2(30.0, 10.0), cover = listOf(ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(15.0, 40.0, 30.0, 0.8))),
        foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 34.0))),
    ).world(seed = 6).also { world ->
        world.soldier.hp = 1e6
        var shots = 0
        while (shots < 2) {
            check(world.tick < 600)
            world.play(1) { events -> shots += events.count { it is Event.Shot } }
        }
    }

    @Test
    fun `Combat · a man who has left the fight walks his way round a wall to the end`() {
        val world = fighting()
        val foe = world.foes[0]
        fighterOf(world, foe).holds = true
        mindOf(world, foe).out = true
        val way = 3 * distance(foe.pos, exit) / foe.kind.speed * 30
        val copy = world.copy()
        for (each in listOf(world, copy)) each.play(way.toInt(), running) { events ->
            assertTrue(events.none { it is Event.Shot }, "He fires no more")
            assertNull(fighterOf(each, each.foes[0]).spot)
            assertNull(fighterOf(each, each.foes[0]).plan)
            assertEquals(false, fighterOf(each, each.foes[0]).holds)
        }
        assertEquals(exit, foe.pos)
        assertEquals(world.fingerprint(), copy.fingerprint())
    }

    @Test
    fun `Combat · a gun is taken with its rounds, and without it he does not fight`() {
        val world = fighting()
        val foe = world.foes[0]
        val before = Fighting.of(world).gunOf(world, foe)
        val gun = assertNotNull(takeGun(world, foe))
        assertEquals(before.serial, gun.serial)
        assertTrue(gun.rounds in 1 until gun.weapon.magazine, "He has fired ${gun.weapon.magazine - gun.rounds}")
        assertNull(takeGun(world, foe), "There is only one")
        val rounds = gun.rounds
        val copy = world.copy()
        for (each in listOf(world, copy)) each.play(300) { events -> assertTrue(events.none { it is Event.Shot }) }
        assertTrue(mindOf(world, foe).state is State.Combat, "He still sees the soldier")
        assertEquals(world.fingerprint(), copy.fingerprint())

        giveGun(world, foe, gun)
        assertNotEquals(world.fingerprint(), copy.fingerprint())
        assertFailsWith<IllegalStateException> { giveGun(world, foe, gun) }
        var shots = 0
        world.play(300) { events ->
            if (shots == 0 && events.any { it is Event.Shot }) assertEquals(rounds - events.count { it is Event.Shot }, gun.rounds)
            shots += events.count { it is Event.Shot }
        }
        assertTrue(shots > 0, "He fights again")
    }
}
