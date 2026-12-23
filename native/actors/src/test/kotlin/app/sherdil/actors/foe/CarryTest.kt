package app.sherdil.actors.foe

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.proneSupport
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.palm
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.solve
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.acos
import kotlin.test.Test
import kotlin.test.assertTrue

private val GUNS = Weapon.entries - Weapon.KHUKRI - Weapon.ROCKET - Weapon.UBGL

class CarryTest {
    private fun play(id: Long, weapon: Weapon, ticks: Int, stance: Stance = Stance.STAND, aimsFrom: Int = Int.MAX_VALUE, target: Vec3? = null, wall: Double? = null, ducks: Int = Int.MAX_VALUE): List<FoeMoment> {
        val world = World(
            seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 1000,
            cover = listOfNotNull(wall?.let { Cover(500, CoverKind.SANDBAG_WALL, Shape.Box(26.0, 30.0 + it, 8.0, 0.6), 1.0) }),
            foes = listOf(Foe(id, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0), 100.0, Routine.Stand).also { it.heading = PI; it.stance = stance }),
        )
        val body = FoeBody(id)
        return List(ticks) { tick ->
            if (tick >= ducks) world.foes[0].stance = Stance.CROUCH
            Rules.EMPTY.step(world, Input())
            // The warning lingers for some ticks after the last shot, as the cues have it.
            val doing = if (tick < aimsFrom || tick > ducks.toLong() + 3) Doing(Deed.WATCH, 0, target = target, weapon = weapon) else Doing(Deed.AIM, aimsFrom + 1L, 15, Vec3(30.0, 1.6, 50.0), weapon)
            body.observe(world, doing)
            body.sample(1.0)!!
        }
    }

    private fun degrees(a: Vec3, b: Vec3) = Math.toDegrees(acos((a.unit() dot b.unit()).coerceIn(-1.0, 1.0)))
    private fun FoeMoment.barrel() = gun!!.frame.turn * Vec3.FORWARD
    private fun FoeMoment.nose() = solve(pose, placement)[Bone.HEAD].turn * Vec3.FORWARD

    @Test
    fun `Carry · every man has both hands on every gun, low, on the way up and on the sights`() {
        for (weapon in GUNS) for (id in 1L..60L) for (stance in Stance.entries) for ((tick, man) in play(id, weapon, 18, stance, aimsFrom = 1).withIndex()) {
            val bones = solve(man.pose, man.placement)
            val sockets = SOCKETS.getValue(weapon)
            // On his belly the left hand holds a gun with a stock a little farther back, as the soldier's does.
            val support = if (stance == Stance.PRONE && weapon != Weapon.PISTOL) proneSupport(weapon) else sockets.support!!
            for ((side, grip) in listOf(Side.RIGHT to sockets.grip, Side.LEFT to support)) {
                val hand = bones[palm(side)]
                val place = man.gun!!.frame * grip
                assertTrue((hand.at - place.at).length < 0.001, "$weapon, man $id, $stance, tick $tick: $side is ${(hand.at - place.at).length * 1000} mm off")
                if (stance != Stance.PRONE) assertTrue(hand.turn.degreesTo(place.turn) < 35, "$weapon, man $id, $stance, tick $tick: $side is bent ${hand.turn.degreesTo(place.turn)}")
            }
        }
    }

    @Test
    fun `Carry · no two men in a squad carry their guns alike, and none points at the soldier`() {
        val men = (1L..12L).map { play(it, Weapon.AK, 2).last() }
        for (i in men.indices) {
            assertTrue(degrees(men[i].barrel(), Vec3(0.0, 0.0, 1.0)) > 15, "man ${i + 1}")
            for (j in 0 until i) assertTrue(degrees(men[i].barrel(), men[j].barrel()) > 1.5 || (men[i].gun!!.frame.at - men[j].gun!!.frame.at).length > 0.02, "men ${j + 1} and ${i + 1}")
        }
    }

    @Test
    fun `Carry · a man who watches breathes and looks round, and all that ends when he aims`() {
        val calm = play(2, Weapon.AK, 400)
        val guns = calm.drop(60).map { it.gun!!.frame.at.y }
        assertTrue(guns.max() - guns.min() in 0.006..0.05, "The gun goes ${guns.max() - guns.min()} m with his breath")
        assertTrue(calm.maxOf { degrees(it.nose(), calm[0].nose()) } > 20, "He looks round")
        val aims = play(2, Weapon.AK, 400, aimsFrom = 20).drop(40)
        assertTrue(aims.maxOf { degrees(it.barrel(), aims[0].barrel()) } < 0.01 && aims.maxOf { degrees(it.nose(), aims[0].nose()) } < 2.5, "${aims.maxOf { degrees(it.nose(), aims[0].nose()) }}")
        val knows = play(2, Weapon.AK, 400, target = Vec3(30.0, 1.6, 50.0)).drop(20)
        assertTrue(knows.all { degrees(it.nose(), Vec3(0.0, 0.0, 1.0)) < 12 }, "He keeps his eyes on the place he knows: ${knows.maxOf { degrees(it.nose(), Vec3(0.0, 0.0, 1.0)) }}")
    }

    @Test
    fun `Carry · from the front the raise changes his outline`() {
        for (weapon in listOf(Weapon.AK, Weapon.LMG, Weapon.SMG, Weapon.SNIPER, Weapon.CARBINE)) for (id in 1L..12L) {
            val take = play(id, weapon, 40, aimsFrom = 20)
            val (before, after) = listOf(take[19], take[31]).map { solve(it.pose, it.placement) }
            val head = before[Socket.EYES].at.y - after[Socket.EYES].at.y
            val elbow = after[Bone.FOREARM_R].at.y - before[Bone.FOREARM_R].at.y
            assertTrue(head > 0.08 && elbow > 0.12, "$weapon, man $id: his head goes down by $head and his elbow up by $elbow")
            // From the front: seen against his hips, an elbow at rest stays within his shoulders.
            val (rest, out) = listOf(before, after).map { it[Bone.PELVIS].at.x - it[Bone.FOREARM_R].at.x }
            assertTrue(rest < 0.27 && out - rest > 0.1, "$weapon, man $id: his elbow is $rest m out while he watches and $out m when he aims")
        }
    }

    @Test
    fun `Carry · the warning shows within its first three ticks`() {
        for (weapon in listOf(Weapon.AK, Weapon.LMG, Weapon.SMG, Weapon.SNIPER, Weapon.CARBINE)) for (id in 1L..12L) {
            val take = play(id, weapon, 30, aimsFrom = 20).map { solve(it.pose, it.placement) }
            val moved = (take[22][Bone.FOREARM_R].at - take[19][Bone.FOREARM_R].at).length
            assertTrue(moved > 0.035, "$weapon, man $id: his elbow has moved $moved m")
        }
    }

    @Test
    fun `Carry · behind cover the gun and both hands stay out of it, low, on the way up, over the top and down again`() {
        for (weapon in GUNS) for (id in 1L..12L) for (far in listOf(0.4, 0.5, 0.7)) for (stance in listOf(Stance.STAND, Stance.CROUCH)) {
            val take = play(id, weapon, 70, stance, aimsFrom = if (stance == Stance.STAND) 20 else Int.MAX_VALUE, wall = far, ducks = 40)
            for ((tick, man) in take.withIndex()) {
                val bones = solve(man.pose, man.placement)
                val sockets = SOCKETS.getValue(weapon)
                val points = List(5) { man.gun!!.frame * (sockets.muzzle * (it / 4.0)) } + listOf(Socket.PALM_L, Socket.PALM_R).map { bones[it].at }
                val deep = points.maxOf { p -> minOf(1.0 - p.y, p.z - 30.0 - far) }
                assertTrue(deep < 0.02, "$weapon, man $id, $stance, $far m from the wall, tick $tick: $deep m inside")
                assertTrue((bones[Socket.PALM_L].at - man.gun!!.frame * sockets.support!!.at).length < 0.001, "$weapon, man $id, $stance, tick $tick: his left hand")
            }
        }
    }
}
