package app.sherdil.actors.hold

import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.cos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AimTest {
    private fun off(aimed: Aimed, heading: Double) = abs(Math.toDegrees(turn(Math.toRadians(aimed.heading), heading)))

    /** He has looked one way for a tick when a foe stands up another way, 12 metres off. */
    private fun turned(weapon: Weapon, by: Double, looking: Double): Pair<World, Recent> {
        val world = duel()
        val recent = Recent(world.soldier.id)
        world.arm(weapon)
        world.soldier.heading = looking
        world.foes[0].hp = 0.0
        Rules.BASE.step(world, Input())
        recent.observe(world)
        world.foes[0].hp = 1e6
        world.foes[0].pos = Vec2(world.soldier.pos.x + 12 * sin(looking + by), world.soldier.pos.y - 12 * cos(looking + by))
        assertTrue(off(recent.aim()!!, looking) < 0.01)
        return world to recent
    }

    @Test
    fun `the drawn gun points where the round goes on every shot, and is there before the first`() {
        for (weapon in listOf(Weapon.PISTOL, Weapon.SMG, Weapon.SHOTGUN, Weapon.INSAS, Weapon.SNIPER)) for (by in listOf(-2.9, -1.0, 0.4, 1.8)) {
            val (world, recent) = turned(weapon, by, looking = 0.0)
            var shots = 0
            repeat(150) {
                Rules.BASE.step(world, Input())
                recent.observe(world)
                val aimed = assertNotNull(recent.aim())
                if (world.soldier.aim.target != null && world.soldier.aim.settledOn != null && world.soldier.aim.settle in 1..2) {
                    assertTrue(off(aimed, world.soldier.heading) < 0.01, "$weapon turned $by is late: ${off(aimed, world.soldier.heading)}")
                }
                for (shot in world.events.filterIsInstance<Event.Shot>().filter { it.who == world.soldier.id }) {
                    shots++
                    assertTrue(off(aimed, headingOf(shot.to - shot.from)) < 0.5, "$weapon turned $by fires ${off(aimed, headingOf(shot.to - shot.from))} degrees aside")
                }
            }
            assertTrue(shots > 0, "$weapon never fired")
        }
    }

    @Test
    fun `the gun swings to a new target over several ticks`() {
        val (world, recent) = turned(Weapon.INSAS, 1.0, looking = 0.0)
        val path = mutableListOf(assertNotNull(recent.aim()).heading)
        repeat(12) {
            Rules.BASE.step(world, Input())
            recent.observe(world)
            path += recent.aim()!!.heading
        }
        assertEquals(1.0, Math.toRadians(path.last()), 0.02)
        assertTrue(path.zipWithNext().all { (a, b) -> b - a in -1e-9..9.0 }, "$path")
    }

    @Test
    fun `it goes the short way through south, also between two ticks`() {
        val (world, recent) = turned(Weapon.INSAS, 0.6, looking = PI - 0.3)
        repeat(12) {
            Rules.BASE.step(world, Input())
            recent.observe(world)
            for (fraction in listOf(0.0, 0.3, 0.7, 1.0)) {
                assertTrue(off(recent.aim(fraction)!!, PI) < 20, "tick $it at $fraction: ${recent.aim(fraction)}")
            }
        }
        assertTrue(off(recent.aim()!!, -PI + 0.3) < 1)
    }
}
