package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.blockGun
import app.sherdil.actors.hold.tools.corners
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.HELMET
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Action
import app.sherdil.rules.CoverKind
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
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.guard
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The side of the wall that he stands at. */
private const val FACE = 50.0

/** The soldier with this gun and spare rounds, so far south of a wall. */
private fun beside(weapon: Weapon, distance: Double, kind: CoverKind?, foe: Boolean, terrain: Terrain? = null): World {
    val world = Scenario(
        "wall", Size(100.0, 100.0), Vec2(50.0, FACE + distance), cover = listOfNotNull(kind?.let { ScenarioCover(it, Shape.Box(40.0, FACE - 0.6, 20.0, 0.6)) }),
        foes = if (foe) listOf(ScenarioFoe(9, FoeKind.PEHREDAR, Vec2(50.0, 40.0))) else emptyList(),
    ).world(7, Options(autoReload = false)).let { flat -> terrain?.let { World(7, flat.size, flat.soldier, nextId = 100, terrain = it, options = flat.options) } ?: flat }
    world.foes.forEach { it.hp = 1e9 }
    world.soldier.hp = 1e9
    if (weapon == Weapon.KHUKRI) world.soldier.hand = Slot.KHUKRI else world.arm(weapon, weapon.magazine / 2)
    return world
}

/** Plays with the real walk and gives every half tick. */
private fun World.play(weapon: Weapon, ticks: Int, input: (Int) -> Input, each: (Double, Pose, Hold, List<Vec3>, Recent, Double) -> Unit) {
    val rules = Rules.BASE.with(Stage.AI) { }
    val walker = Walker(soldier.id).also { it.observe(this) }
    val recent = Recent(soldier.id)
    for (tick in 1..ticks) {
        rules.step(this, input(tick))
        walker.observe(this)
        recent.observe(this)
        for (fraction in listOf(0.5, 1.0)) {
            val (pose, placement) = walker.sample(fraction).let { it.pose to it.placement }
            val aim = recent.aim(fraction)!!
            val bearing = Math.IEEEremainder(aim.heading - Math.toDegrees(placement.heading) - pose.hips, 360.0)
            val held = hold(weapon, pose, if (soldier.stance == Stance.STAND) 0.0 else 1.0, aim.pitch, bearing, recent.raised(fraction), recent.dip(fraction), recent.kick(fraction), recent.front(this, placement, fraction))
            each(tick - 1 + fraction, pose, held, blockGun(weapon, placement.frame * held.gun).flatMap { it.corners() }, recent, bearing)
        }
    }
}

class FrontTest {
    @Test
    fun `beside a wall no gun goes into it, whether he hides, stands or crouches, at rest or while he loads`() {
        for (weapon in Weapon.entries) for (kind in listOf(CoverKind.SANDBAG_WALL, CoverKind.HUT_WALL)) for (distance in listOf(0.35, 0.5, 0.8)) for (how in listOf("hides", "stands", "crouches")) {
            val play = beside(weapon, distance, kind, foe = false)
            var loaded = 0
            play.play(weapon, 200, { Input(aad = how == "hides", stance = if (it == 1 && how == "crouches") Stance.CROUCH else null, reload = it == 60) }) { tick, _, hold, gun, _, _ ->
                val at = "$weapon, $kind, $distance m, he $how, tick $tick"
                val deep = gun.maxOf { min(FACE - it.z, kind.height.metres - it.y) }
                // As he goes down into the crouch right at the bags, the edge comes up past the pistol for a tick and a half.
                assertTrue(deep < if (weapon == Weapon.PISTOL && distance < 0.4) 0.035 else 0.007, "$at: the gun is $deep m in the wall")
                assertTrue(hold.palmGap < 0.001, "$at: a palm is ${hold.palmGap} m off")
                if (play.soldier.action is Action.Reload) loaded++
            }
            assertTrue(loaded > 0 || weapon == Weapon.KHUKRI, "$weapon was not loaded")
        }
    }

    private val helmet = HELMET.places.toList().chunked(3).map { (x, y, z) -> Vec3(x.toDouble(), y.toDouble(), z.toDouble()) - Bone.HEAD.rest }

    private fun top(pose: Pose) = pose.frame(Bone.HEAD).let { head -> helmet.maxOf { (head * it).y } }

    /** He hides, comes up to fire, hides again and shuffles along the bags, or walks beside them while he is up. */
    @Test
    fun `he ducks and rises without a jerk, his helmet stays down and the gun comes with him`() {
        for (weapon in Weapon.entries) for (distance in listOf(0.35, 0.5, 0.8)) for (foe in listOf(false, true)) for (walk in listOf(0.0, 0.5)) {
            val play = beside(weapon, distance, CoverKind.SANDBAG_WALL, foe)
            var last: Pair<Pose, Hold>? = null
            var hidden = 0
            play.play(weapon, 130, { Input(aad = it !in 40..80, mx = if (it % 40 < 20) walk else -walk) }) { tick, legs, hold, gun, _, bearing ->
                val at = "$weapon, $distance m, ${if (foe) "a foe" else "nobody"} there, walk $walk, tick $tick"
                last?.let { (legsBefore, before) ->
                    // What the hold adds to the way the legs move him.
                    for ((bone, most) in listOf(Bone.CHEST to 10.0, Bone.HEAD to 17.0)) {
                        val turned = before.pose.frame(bone).turn.degreesTo(hold.pose.frame(bone).turn) - legsBefore.frame(bone).turn.degreesTo(legs.frame(bone).turn)
                        assertTrue(turned < most, "$at: the $bone turns $turned degrees in half a tick")
                    }
                    val head = (hold.pose.frame(Bone.HEAD).at - before.pose.frame(Bone.HEAD).at - (legs.frame(Bone.HEAD).at - legsBefore.frame(Bone.HEAD).at)).length
                    assertTrue(head < 0.045, "$at: his head goes $head m in half a tick")
                    val muzzle = SOCKETS.getValue(weapon).muzzle
                    val way = gap(before.gun * muzzle, hold.gun * muzzle)
                    assertTrue(way < if (weapon == Weapon.PISTOL) 0.2 else 0.3, "$at: the muzzle goes $way m in half a tick")
                    assertTrue(before.gun.turn.degreesTo(hold.gun.turn) < 25, "$at: the gun turns ${before.gun.turn.degreesTo(hold.gun.turn)} degrees in half a tick")
                }
                last = legs to hold
                if (play.soldier.guard == Guard.DUCKED) {
                    hidden++
                    val higher = top(hold.pose) - top(legs)
                    assertTrue(higher < 0.018, "$at: the helmet is $higher m higher")
                }
                if (bearing in AIM_RANGES.getValue(weapon)) assertTrue(hold.palmGap < 0.001, "$at: a palm is ${hold.palmGap} m off")
                // From so near he cannot pull a long gun back as fast as he drops, so for two ticks its end cuts the edge.
                val deep = gun.maxOf { min(FACE - it.z, 1.0 - it.y) }
                assertTrue(deep < if (distance < 0.4) 0.10 else 0.05, "$at: the gun is $deep m in the bags")
            }
            assertTrue(hidden > 100, "$weapon: hidden $hidden half ticks")
        }
    }

    /** Uphill is ahead of him. */
    private fun hill(rise: Double) = object : Terrain {
        override fun height(at: Vec2) = (100.0 - at.y) * rise
        override fun surface(at: Vec2) = Surface.GROUND
    }

    @Test
    fun `facing up a slope the lowered gun stays clear of the ground`() {
        for (weapon in Weapon.entries) for (rise in listOf(0.0, 0.25, 0.4)) for (crouch in listOf(false, true)) {
            var least = 1.0
            beside(weapon, 5.0, null, foe = false, hill(rise)).play(weapon, 120, { Input(stance = if (it == 1 && crouch) Stance.CROUCH else null, my = if (it in 30..60) -0.4 else 0.0, reload = it == 70) }) { _, _, hold, gun, _, _ ->
                least = min(least, gun.minOf { it.y - (100.0 - it.z) * rise })
                assertTrue(hold.palmGap < 0.001, "$weapon, rise $rise, crouched $crouch: a palm is ${hold.palmGap} m off")
            }
            assertTrue(least > 0.03, "$weapon, rise $rise, crouched $crouch: only $least m above the ground")
        }
    }

    @Test
    fun `whoever asks twice for one moment sees the same gun`() {
        val drawn = Drawn()
        assertEquals(0.0, drawn.toward(0.0, 1.0))
        val once = drawn.toward(1.0, 1.5)
        assertTrue(once > 0 && once < 0.2)
        assertEquals(once, drawn.toward(1.0, 1.5))
        assertEquals(once, drawn.toward(1.0, 1.2))
    }
}
