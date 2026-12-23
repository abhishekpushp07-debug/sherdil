package app.sherdil.actors.foe

import app.sherdil.actors.foe.tools.aiming
import app.sherdil.actors.foe.tools.fall
import app.sherdil.actors.hold.prone
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.solve
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FallTest {
    private fun take(fall: Fall) = List((fall.seconds * 60).toInt() + 20) { fall.at(it / 60.0) }

    /** Every joint and the gun, to compare two moments. */
    private fun places(moment: FoeMoment) = solve(moment.pose, moment.placement).let { man -> Bone.entries.map { man[it] } } + moment.gun?.frame

    @Test
    fun `Fall · begins where he was drawn and goes on from there`() {
        val fall = fall(3)
        assertEquals(places(aiming()), places(fall.at(0.0)))
        val (start, next) = places(fall.at(0.0)) to places(fall.at(0.001))
        for ((a, b) in start.zip(next)) assertTrue((a!!.at - b!!.at).length < 0.002 && a.turn.degreesTo(b.turn) < 0.5, "$a jumps to $b")
    }

    @Test
    fun `Fall · any moment is the same whatever was asked before`() {
        val (forward, backward) = fall(5) to fall(5)
        val times = List(20) { it * 0.07 }
        assertEquals(times.map { places(forward.at(it)) }, times.reversed().map { places(backward.at(it)) }.reversed())
        assertEquals(places(forward.at(forward.seconds)), places(forward.at(60.0)))
    }

    @Test
    fun `Fall · he goes down clean from standing`() {
        for (seed in 1L..12L) {
            val fall = fall(seed)
            assertTrue(fall.seconds in 0.8..1.6)
            val bad = Measure(take(fall)).findings(fall.seconds).filter { it.bad }
            assertEquals(emptyList(), bad.map { it.toString() }, "Seed $seed")
        }
    }

    @Test
    fun `Fall · two men never fall alike`() {
        val takes = (1L..6L).map { take(fall(it)) }
        for (a in takes.indices) for (b in 0 until a) assertTrue(difference(takes[a], takes[b]) > 1.0, "Seeds ${a + 1} and ${b + 1} differ by ${difference(takes[a], takes[b])} cm")
    }

    @Test
    fun `Fall · a man who lies on his belly stays where he is`() {
        for (weapon in listOf(Weapon.AK, Weapon.LMG, Weapon.SNIPER, Weapon.PISTOL)) for (seed in 1L..6L) {
            val take = shotLying(weapon, seed)
            val (first, last) = listOf(take.first(), take.last()).map { solve(it.pose, it.placement) }
            for (bone in listOf(Bone.PELVIS, Bone.FOOT_R, Bone.FOOT_L)) {
                val moved = (last[bone].at - first[bone].at).length
                assertTrue(moved < 0.10, "$weapon $seed: $bone moves $moved m")
            }
            assertTrue(last[Bone.HEAD].at.y < 0.2, "$weapon $seed: his head stays up")
            // He is dragged nowhere: an elbow slips 45 cm at most along the ground, and never 7 cm in a sixtieth of a second.
            val men = take.map { solve(it.pose, it.placement) }
            for (bone in listOf(Bone.FOREARM_R, Bone.FOREARM_L)) {
                val far = (last[bone].at - first[bone].at).let { hypot(it.x, it.z) }
                assertTrue(far < 0.45, "$weapon $seed: $bone goes $far m")
                for ((a, b) in men.zipWithNext()) assertTrue((b[bone].at - a[bone].at).length < 0.07, "$weapon $seed: $bone jumps")
            }
        }
    }

    @Test
    fun `Fall · a man who aims on his belly goes down clean`() {
        // His elbows slip outward under his chest, farther than anything of a man who falls from his feet: 235 mm at the most, and the gun 8.
        val slips = mapOf("slide" to 250.0, "gun slide" to 10.0)
        for (weapon in listOf(Weapon.AK, Weapon.LMG, Weapon.SNIPER)) for (seed in 1L..5L) {
            val lying = shotLying(weapon, seed).first()
            val held = prone(weapon, lying.pose, 0.0)
            val start = FoeMoment(held.pose, lying.placement, Carried(weapon, lying.placement.frame * held.gun))
            val fall = Fall(start, Vec2(0.0, 0.0), Stance.PRONE, null, Yard({ 0.0 }, emptyList(), Size(60.0, 60.0)), seed)
            val bad = Measure(take(fall)).findings(fall.seconds).filter { if (it.name in slips) it.worst.value > slips.getValue(it.name) else it.bad }
            // A butt may lie under his shoulder, two centimetres deep in the cloth.
            assertEquals(emptyList(), bad.filterNot { it.name == "gun in him" && it.worst.value < 22 }.map { it.toString() }, "$weapon $seed")
        }
    }

    /** From the moment of his death, by half ticks. */
    private fun shotLying(weapon: Weapon, seed: Long): List<FoeMoment> {
        val foe = Foe(1, FoeKind.BANDOOKCHI, Vec2(30.0, 40.0), 100.0, Routine.Stand).also { it.stance = Stance.PRONE }
        val world = World(seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 10, foes = listOf(foe))
        val body = FoeBody(1, seed)
        val take = ArrayList<FoeMoment>()
        for (tick in 0..60) {
            if (tick == 12) world.foes[0].hp = 0.0
            Rules.EMPTY.step(world, Input())
            body.observe(world, Doing(Deed.WATCH, 0, 1, null, weapon))
            if (tick == 12) take += body.sample(0.0)!!
            if (tick >= 12) for (part in listOf(0.5, 1.0)) take += body.sample(part)!!
        }
        return take
    }
}
