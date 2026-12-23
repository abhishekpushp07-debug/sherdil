package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Feed
import app.sherdil.rules.Shape
import app.sherdil.rules.Surface
import app.sherdil.rules.Zone
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.scenarios.range
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import kotlin.math.atan2
import app.sherdil.rules.Stance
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

    /** Every shot of a fight in which he kills one man, goes on to another who lasts, and loads on the way. */
    @Test
    fun `on every shot the drawn barrel lies on the line of the round, also uphill, on a kill and after loading`() {
        for (weapon in Weapon.entries.filter { it.rpm > 0 }) for (ground in listOf(-6.0, 0.0, 6.0)) {
            // The step is close to whoever stands high, so that it hides nobody.
            val edge = if (ground > 0) 99.0 else 109.0
            val hill = Zone(Shape.Box(0.0, 0.0, 60.0, edge), Surface.entries.first(), maxOf(ground, 0.0))
            val here = Zone(Shape.Box(0.0, edge, 60.0, 120.0 - edge), Surface.entries.first(), maxOf(-ground, 0.0))
            val foes = range().foes.take(2).mapIndexed { i, it -> it.copy(pos = Vec2(26.0 + 8 * i, 98.0)) }
            val world = range().copy(foes = foes, zones = listOf(hill, here), cover = emptyList()).world(seed = 7)
            world.arm(weapon, 2)
            world.soldier.hp = 1e9
            world.foes[0].hp = 1.0
            world.foes[1].hp = 1e9
            val recent = Recent(world.soldier.id)
            var kills = 0
            var loaded = false
            var after = 0
            repeat(700) {
                Rules.BASE.step(world, Input())
                recent.observe(world)
                loaded = loaded || world.events.any { it is Event.ReloadDone }
                for (shot in world.events.filterIsInstance<Event.Shot>().filter { it.who == world.soldier.id }) {
                    if (loaded) after++
                    if (world.events.any { it is Event.Kill && it.who == world.soldier.id }) kills++
                    val aimed = recent.aim()!!
                    val foe = world.foe(shot.target)!!
                    val up = world.terrain.height(shot.to) + foe.eyes - world.terrain.height(shot.from) - world.soldier.eyes
                    val line = Vec3(0.0, up, -distance(shot.from, shot.to)).unit()
                    val barrel = hold(weapon, stand(), 0.0, aimed.pitch, AHEAD, dip = recent.dip(), kick = recent.kick()).gun.turn * Vec3.FORWARD
                    val said = "$weapon, ground $ground, tick ${world.tick}"
                    assertTrue(Math.toDegrees((barrel - line).length) < 0.5, "$said: the barrel is ${Math.toDegrees((barrel - line).length)} degrees off")
                    assertTrue(off(aimed, headingOf(shot.to - shot.from)) < 0.5, said)
                    assertEquals(0.0, recent.dip(), said)
                    if (ground != 0.0) assertTrue(aimed.pitch * ground > 0 && abs(aimed.pitch) > 10, "$said: he aims ${aimed.pitch} up")
                }
            }
            assertTrue(kills == 1 && after > 0, "$weapon, ground $ground: kills $kills, shots after loading $after")
        }
    }

    @Test
    fun `he aims down at a man who lies at his feet, and up from the ground at one who stands`() {
        for ((his, theirs, sign) in listOf(Triple(Stance.STAND, Stance.PRONE, -1), Triple(Stance.PRONE, Stance.STAND, 1))) {
            val world = duel().also { it.arm(Weapon.INSAS) }
            world.soldier.stance = his
            world.foes[0].stance = theirs
            world.foes[0].pos = Vec2(world.soldier.pos.x, world.soldier.pos.y - 2)
            val recent = Recent(world.soldier.id)
            var shots = 0
            repeat(60) {
                world.foes[0].stance = theirs
                Rules.BASE.step(world, Input())
                recent.observe(world)
                val shot = world.events.filterIsInstance<Event.Shot>().firstOrNull { it.who == world.soldier.id } ?: return@repeat
                shots++
                val wanted = Math.toDegrees(atan2(world.foes[0].eyes - world.soldier.eyes, distance(shot.from, shot.to)))
                assertTrue(wanted * sign > 25, "The two eyes are only $wanted degrees apart")
                assertEquals(wanted, recent.aim()!!.pitch, 0.5)
            }
            assertTrue(shots > 0, "$his never fired")
        }
    }

    /** A runner this near moves about six degrees in a tick, so a gun that is one tick behind shows. */
    @Test
    fun `the settled gun stays on a man who runs past him, on every tick and not only when he fires`() {
        for (weapon in listOf(Weapon.PISTOL, Weapon.INSAS)) {
            val world = duel().also { it.arm(weapon) }
            val recent = Recent(world.soldier.id)
            val (x, y) = world.soldier.pos
            var settled = 0
            repeat(120) { tick ->
                // To and fro on a line two metres before him, six metres a second.
                world.foes[0].pos = Vec2(x - 3 + abs((tick * 0.2) % 12 - 6), y - 2)
                val there = world.foes[0].pos
                Rules.BASE.step(world, Input())
                world.foes[0].pos = there
                recent.observe(world)
                val aim = world.soldier.aim
                if (aim.settledOn == world.foes[0].id && aim.settle <= 0) {
                    settled++
                    val behind = off(recent.aim()!!, headingOf(world.foes[0].pos - world.soldier.pos))
                    assertTrue(behind < 1.0, "$weapon, tick $tick: the gun is $behind degrees behind him")
                }
            }
            assertTrue(settled > 20, "$weapon settled for only $settled ticks")
        }
    }

    @Test
    fun `the gun is back at his eye before he fires, and stays there while he feeds single rounds`() {
        for (weapon in Weapon.entries.filter { it.rpm > 0 }) {
            val world = duel().also { it.arm(weapon, 0) }
            val recent = Recent(world.soldier.id)
            var before = 0.0
            var deepest = 0.0
            repeat(400) {
                Rules.BASE.step(world, Input())
                recent.observe(world)
                if (recent.sinceShot == 0L) assertTrue(before < 0.01, "$weapon fires from a dip of $before")
                before = recent.dip()
                deepest = maxOf(deepest, before)
            }
            if (weapon.feed == Feed.PER_ROUND) assertEquals(0.0, deepest, "$weapon") else assertTrue(deepest > 0.3, "$weapon never sank")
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
