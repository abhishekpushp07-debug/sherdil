package app.sherdil.actors.foe

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clamp
import app.sherdil.actors.rig.foot
import app.sherdil.actors.rig.solve
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.eyes
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val WARNING = 15
private val PLACE = Vec2(30.0, 50.0)

/** A man who stands with his feet to the north. */
private val WALKING = Walker(1, 0).let { walker ->
    val world = World(seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, PLACE, 100.0), nextId = 10, foes = listOf(Foe(1, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0), 100.0, Routine.Stand)))
    walker.observe(world)
    walker.sample(1.0)
}

class LivingTest {
    private val kinds = FoeKind.entries.distinctBy { it.weapon }

    private fun yard(kind: FoeKind = FoeKind.BANDOOKCHI) = World(
        seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, PLACE, 100.0), nextId = 10,
        foes = listOf(Foe(1, kind, Vec2(30.0, 30.0), 100.0, Routine.Stand).also { it.heading = PI }),
    )

    private fun World.play(body: FoeBody, doing: Doing?, rules: Rules = Rules.EMPTY) {
        rules.step(this, Input())
        body.observe(this, doing)
    }

    private fun warning(from: Long, at: Vec2 = PLACE, height: Double = 1.6, weapon: Weapon = Weapon.AK) =
        Doing(Deed.AIM, from, WARNING, Vec3(at.x, height, at.y), weapon)
    private fun watch(from: Long = 0, weapon: Weapon = Weapon.AK) = Doing(Deed.WATCH, from, weapon = weapon)
    private fun FoeMoment.barrel() = gun!!.frame.turn * Vec3.FORWARD
    private fun degrees(a: Vec3, b: Vec3) = Math.toDegrees(acos((a.unit() dot b.unit()).coerceIn(-1.0, 1.0)))

    /** From his eyes to a place at some height. */
    private fun World.line(at: Vec2, height: Double) = foe(1)!!.let { Vec3(at.x - it.pos.x, height - it.eyes, at.y - it.pos.y) }

    /** The worse of both palms, in millimetres. */
    private fun FoeMoment.palms(): Double {
        val man = solve(pose, placement)
        val sockets = SOCKETS.getValue(gun!!.weapon)
        val right = (man[Socket.PALM_R].at - gun!!.frame * sockets.grip.at).length
        val left = if (gun!!.weapon == Weapon.KHUKRI) 0.0 else (man[Socket.PALM_L].at - gun!!.frame * sockets.support!!.at).length
        return maxOf(right, left) * 1000
    }

    @Test
    fun `Living · every gun is low, comes up in the warning and rests on the target before the first shot`() {
        for (kind in kinds.filter { it.weapon != Weapon.KHUKRI }) {
            val world = yard(kind)
            val body = FoeBody(1)
            repeat(20) { world.play(body, watch(0, kind.weapon)) }
            val line = world.line(PLACE, 3.0)
            val before = body.sample(1.0)!!
            assertTrue(degrees(before.barrel(), line) > 25, "$kind shows no gun on him before he warns")
            val from = world.tick + 1
            val steps = List(WARNING) {
                world.play(body, warning(from, height = 3.0, weapon = kind.weapon))
                degrees(body.sample(1.0)!!.barrel(), line)
            }
            assertTrue(steps.drop(WARNING - 4).all { it < 0.5 }, "$kind is on him before he fires: $steps")
            assertTrue(steps[0] > 20 && steps.zipWithNext().all { (a, b) -> b < a + 0.2 }, "$kind comes up steadily: $steps")
        }
    }

    @Test
    fun `Living · the gun stays on the place he believes in when the soldier has moved unseen`() {
        val (still, moved) = yard() to yard()
        val (one, two) = FoeBody(1) to FoeBody(1)
        repeat(60) {
            moved.soldier.pos = Vec2(30.0 + it * 0.2, 50.0 - it * 0.3)
            moved.soldier.stance = Stance.CROUCH
            for ((world, body) in listOf(still to one, moved to two)) world.play(body, warning(5))
            val (a, b) = listOf(one, two).map { body -> body.sample(1.0)!! }
            assertEquals(a.gun!!.frame, b.gun!!.frame, "tick $it")
        }
        assertTrue(degrees(two.sample(1.0)!!.barrel(), moved.line(PLACE, 1.6)) < 0.5)
    }

    @Test
    fun `Living · without a place he aims level where he faces`() {
        val world = yard()
        val body = FoeBody(1)
        world.foe(1)!!.aiming = true
        repeat(30) { world.play(body, null) }
        assertTrue(degrees(body.sample(1.0)!!.barrel(), Vec3(0.0, 0.0, 1.0)) < 0.5)
    }

    @Test
    fun `Living · a shot always shows the gun on its line`() {
        val aside = Vec2(31.5, 50.0)
        val world = yard()
        val body = FoeBody(1)
        repeat(5) { world.play(body, watch()) }
        world.play(body, null, Rules.EMPTY.with(Stage.FIRE) { it.events += Event.Shot(1, Weapon.AK, Vec2(30.0, 30.0), aside, 0) })
        val barrel = body.sample(1.0)!!.barrel()
        assertTrue(degrees(barrel, world.line(aside, 1.6)) < 0.6, "$barrel")
    }

    /** The muzzle's fastest way in half a tick, in metres a second. */
    private fun List<FoeMoment>.fastest() = map { it.gun!!.frame * SOCKETS.getValue(it.gun!!.weapon).muzzle }.zipWithNext { a, b -> (b - a).length * 60 }.max()

    @Test
    fun `Living · when the short way round changes sides, neither his hips nor his gun fly to the other side`() {
        for (deed in listOf(Deed.WATCH, Deed.AIM)) {
            val world = yard()
            val foe = world.foe(1)!!
            val living = Living(1, 0)
            var before: FoeMoment? = null
            // His feet point north. What he watches goes round behind him, from one side to the other.
            for (tick in 0..90) {
                foe.heading = Math.toRadians(90.0 + 2.0 * tick)
                Rules.EMPTY.step(world, Input())
                living.observe(world, foe, if (deed == Deed.AIM) Doing(deed, 0, 1, null, Weapon.AK) else watch())
                val man = living.sample(1.0, WALKING)
                before?.let {
                    val muzzle = SOCKETS.getValue(Weapon.AK).muzzle
                    assertTrue((man.gun!!.frame * muzzle - it.gun!!.frame * muzzle).length < 0.12, "$deed, tick $tick: the muzzle goes ${(man.gun!!.frame * muzzle - it.gun!!.frame * muzzle).length} m")
                    assertTrue(man.pose[Bone.PELVIS].degreesTo(it.pose[Bone.PELVIS]) < 6, "$deed, tick $tick: his hips go ${man.pose[Bone.PELVIS].degreesTo(it.pose[Bone.PELVIS])}")
                }
                before = man
            }
        }
    }

    @Test
    fun `Living · no ankle goes past its limit, however he moves while he aims`() {
        for (way in 0 until 8) for (stance in listOf(Stance.STAND, Stance.CROUCH)) {
            val world = yard()
            val body = FoeBody(1)
            val foe = world.foe(1)!!.also { it.stance = stance }
            repeat(60) { tick ->
                foe.heading = PI + 0.5 * sin(tick / 9.0)
                if (tick in 15..40) foe.pos += Vec2(sin(way * PI / 4), cos(way * PI / 4)) * 0.1
                world.play(body, warning(5))
                val pose = body.sample(1.0)!!.pose
                val held = pose.copy().apply { clamp() }
                for (side in Side.entries) assertTrue(pose[foot(side)].degreesTo(held[foot(side)]) < 1, "way $way, $stance, tick $tick, $side: ${pose[foot(side)].degreesTo(held[foot(side)])}")
            }
        }
    }

    @Test
    fun `Living · after a shot the gun rests on its line, also when he has to go on at once`() {
        for (goesOn in listOf(true, false)) {
            val aside = Vec2(33.2, 50.0)
            val world = yard()
            val body = FoeBody(1)
            repeat(30) { world.play(body, warning(5)) }
            world.play(body, warning(5), Rules.EMPTY.with(Stage.FIRE) { it.events += Event.Shot(1, Weapon.AK, Vec2(30.0, 30.0), aside, 0) })
            repeat(3) {
                world.play(body, if (goesOn) warning(5) else watch())
                // The kick itself lifts the barrel a little.
                assertTrue(degrees(body.sample(1.0)!!.barrel(), world.line(aside, 1.6)) < 2.0, "goes on $goesOn, tick $it: ${degrees(body.sample(1.0)!!.barrel(), world.line(aside, 1.6))}")
            }
        }
    }

    @Test
    fun `Living · a warning that is broken off and goes on again does not jerk the gun`() {
        for (gap in 1..12) {
            val world = yard()
            val body = FoeBody(1)
            repeat(40) { world.play(body, warning(5)) }
            val take = List(40) {
                world.play(body, if (it < gap) watch() else warning(5))
                listOf(body.sample(0.5)!!, body.sample(1.0)!!)
            }.flatten()
            assertTrue(take.fastest() < 9, "$gap ticks between: ${take.fastest()} m/s")
        }
    }

    @Test
    fun `Living · every man keeps both hands on every gun while he turns, crouches and warns`() {
        val wrong = ArrayList<String>()
        for (kind in kinds) for (seed in 1L..40L) for (interrupt in listOf(1, 8, WARNING + 3)) {
            val world = yard(kind)
            val body = FoeBody(1, seed)
            val foe = world.foe(1)!!
            var worst = 0.0
            var at = 0
            repeat(90) { tick ->
                val since = tick % (interrupt + 9)
                val began = world.tick + 1 - since
                // Every man turns and crouches at other moments.
                foe.heading = PI + 1.6 * sin((tick + seed * 5) / 9.0)
                foe.stance = if ((tick + seed * 3) / 17 % 2 == 0L) Stance.STAND else Stance.CROUCH
                world.play(body, if (since < interrupt) warning(began, weapon = kind.weapon) else watch(began, kind.weapon))
                val off = body.sample(1.0)!!.palms()
                if (off > worst) { worst = off; at = tick }
            }
            if (worst >= 1.0) wrong += "$kind, man $seed, $interrupt: %.1f mm at tick $at".format(worst)
        }
        assertTrue(wrong.isEmpty(), "${wrong.size}: " + wrong.take(12).joinToString("; "))
    }

    /** He turns as fast as the rules let him, in both directions, standing and crouching, and warns meanwhile. */
    @Test
    fun `Living · both hands stay on the gun and nothing jumps, whatever interrupts what`() {
        for (kind in kinds) for (interrupt in 1..WARNING + 6 step 2) {
            val world = yard(kind)
            val body = FoeBody(1)
            val foe = world.foe(1)!!
            var last: FoeMoment? = null
            repeat(90) { tick ->
                val since = tick % (interrupt + 9)
                val began = world.tick + 1 - since
                foe.heading = PI + 1.6 * sin(tick / 9.0)
                foe.stance = if (tick / 17 % 2 == 0) Stance.STAND else Stance.CROUCH
                world.play(body, if (since < interrupt) warning(began, weapon = kind.weapon) else watch(began, kind.weapon))
                for (part in 1..4) {
                    val now = body.sample(part / 4.0)!!
                    assertTrue(now.palms() < 1.0, "$kind lets go: ${now.palms()} mm at tick $tick, $interrupt")
                    last?.let {
                        val hand = (solve(now.pose, now.placement)[Bone.HAND_R].at - solve(it.pose, it.placement)[Bone.HAND_R].at).length
                        assertTrue(hand < 0.06, "$kind jumps ${hand * 100} cm at tick $tick, $interrupt")
                        val turned = degrees(now.barrel(), it.barrel())
                        assertTrue(turned < 6, "$kind swings $turned degrees at tick $tick, $interrupt")
                    }
                    last = now
                }
            }
        }
    }

    @Test
    fun `Living · his boots stay where the walk put them when his hips turn for the gun`() {
        val world = yard(FoeKind.entries.first { it.weapon == Weapon.INSAS || it.weapon == Weapon.SNIPER })
        val (body, bare) = FoeBody(1) to Walker(1)
        repeat(60) { tick ->
            world.foe(1)!!.heading = PI + 1.4 * sin(tick / 6.0)
            world.play(body, warning(3))
            bare.observe(world)
            val (drawn, legs) = body.sample(1.0)!! to bare.sample(1.0)
            for (bone in listOf(Bone.FOOT_R, Bone.FOOT_L)) {
                val gap = (solve(drawn.pose, drawn.placement)[bone].at - solve(legs.pose, legs.placement)[bone].at).length
                assertTrue(gap < 0.004, "$bone slides ${gap * 1000} mm at tick $tick")
            }
        }
    }

    @Test
    fun `Living · a man who gave up holds no gun`() {
        val world = yard()
        val body = FoeBody(1)
        world.play(body, Doing(Deed.SURRENDER, 1, weapon = null))
        assertEquals(null, body.sample(1.0)!!.gun)
    }

    @Test
    fun `Living · he holds the gun he has picked up, and without word of it the one of his kind`() {
        val world = yard()
        val body = FoeBody(1)
        world.play(body, watch(weapon = Weapon.SMG))
        assertEquals(Weapon.SMG, body.sample(1.0)!!.gun!!.weapon)
        world.play(body, null)
        assertEquals(FoeKind.BANDOOKCHI.weapon, body.sample(1.0)!!.gun!!.weapon)
    }

    @Test
    fun `Living · raising and lowering the gun passes the common measures`() {
        for (kind in kinds) {
            val world = yard(kind)
            val body = FoeBody(1)
            val take = List(80) { tick ->
                world.play(body, if (tick in 20..44) warning(21, weapon = kind.weapon) else watch(0, kind.weapon))
                listOf(body.sample(0.5)!!, body.sample(1.0)!!)
            }.flatten()
            val measure = Measure(take)
            // The far end of a long gun swings through a metre in nine ticks, so it may change its speed a little more than a body.
            val kick = measure.kick()
            for ((worst, most) in listOf(measure.pastLimits() to 0.1, measure.sunk() to 1.0, measure.slide() to 1.0, kick to if (kick.part == "MUZZLE") 2.0 else 1.5, measure.twitch() to 3.0)) {
                assertTrue(worst.value <= most, "$kind: $worst, at most $most")
            }
        }
    }

    @Test
    fun `Living · looking leaves the world as it was`() {
        val (seen, alone) = yard() to yard()
        val body = FoeBody(1)
        repeat(30) {
            Rules.EMPTY.step(alone, Input())
            seen.play(body, warning(4))
        }
        assertEquals(alone.fingerprint(), seen.fingerprint())
    }
}
