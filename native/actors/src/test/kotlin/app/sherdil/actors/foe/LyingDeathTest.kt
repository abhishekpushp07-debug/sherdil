package app.sherdil.actors.foe

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.solve
import app.sherdil.rules.*
import kotlin.test.Test
import kotlin.test.assertTrue

class LyingDeathTest {
    /** He lies on level ground, with his gun low, and is hit. His hips are down already, so nothing of him has far to go. */
    @Test
    fun `Fall · a man who dies on his belly does not kick and stays above the ground`() {
        var fastest = 0.0
        var deepest = 0.0
        for (id in 1L..12L) {
            val world = World(
                seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 20,
                foes = listOf(Foe(id, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0), 100.0, Routine.Stand)),
            )
            val body = FoeBody(id)
            fun tick(change: (Foe) -> Unit = {}) {
                Rules.EMPTY.with(Stage.FIRE) { change(it.foes[0]) }.step(world, Input())
                body.observe(world)
            }
            tick()
            tick { it.stance = Stance.PRONE }
            repeat(60) { tick() }
            var before = body.sample(1.0)!!.let { solve(it.pose, it.placement) }
            tick { it.hp = 0.0 }
            repeat(40) {
                for (fraction in listOf(0.5, 1.0)) {
                    val man = body.sample(fraction)!!.let { solve(it.pose, it.placement) }
                    for (bone in listOf(Bone.FOOT_R, Bone.FOOT_L, Bone.SHIN_R, Bone.SHIN_L)) fastest = maxOf(fastest, (man[bone].at - before[bone].at).length * 60)
                    for (toe in listOf(Socket.TOE_R, Socket.TOE_L)) deepest = maxOf(deepest, -man[toe].at.y)
                    before = man
                }
                tick()
            }
        }
        assertTrue(fastest < 13.0 && deepest < 0.03, "A leg goes $fastest m/s and the toes are $deepest m under the ground")
    }

    /** The same men on their way down or up again, hit at every tick of it. */
    @Test
    fun `Fall · a man who dies on his way to his belly or up again does not kick, stays above the ground and does not fold back`() {
        val ways = listOf(Stance.STAND to Stance.PRONE, Stance.CROUCH to Stance.PRONE, Stance.PRONE to Stance.CROUCH, Stance.PRONE to Stance.STAND)
        for ((first, then) in ways) for (after in 1..22) for (id in 1L..12L) {
            val world = World(
                seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 20,
                foes = listOf(Foe(id, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0), 100.0, Routine.Stand).also { it.stance = first }),
            )
            val body = FoeBody(id)
            fun tick(change: (Foe) -> Unit = {}) {
                Rules.EMPTY.with(Stage.FIRE) { change(it.foes[0]) }.step(world, Input())
                body.observe(world)
            }
            repeat(3) { tick() }
            tick { it.stance = then }
            repeat(after - 1) { tick() }
            tick { it.hp = 0.0 }
            val who = "$first to $then, man $id after $after ticks"
            val start = body.sample(0.0)!!.let { solve(it.pose, it.placement) }
            var before = start
            repeat(40) {
                for (fraction in listOf(0.5, 1.0)) {
                    val man = body.sample(fraction)!!.let { solve(it.pose, it.placement) }
                    for (bone in listOf(Bone.FOOT_R, Bone.FOOT_L, Bone.SHIN_R, Bone.SHIN_L)) (man[bone].at - before[bone].at).length.let { assertTrue(it * 60 < 13, "$who: $bone goes ${it * 60} m/s") }
                    for (toe in listOf(Socket.TOE_R, Socket.TOE_L)) assertTrue(man[toe].at.y > -0.03, "$who: $toe is ${-man[toe].at.y} m under the ground")
                    before = man
                }
                tick()
            }
            // His back is level already: he goes on the way his head points.
            val along = start[Bone.CHEST].at - start[Bone.PELVIS].at
            if (along.y < 0.6 * along.length) assertTrue((before[Bone.PELVIS].at - start[Bone.PELVIS].at) dot along > -0.01, "$who: his hips go back to his boots")
        }
    }
}
