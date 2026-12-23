package app.sherdil.actors.foe

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clamp
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.acos
import kotlin.test.Test
import kotlin.test.assertTrue

class LowGunTest {
    /**
     * He walks west with his gun low and looks all the way round, once to each side, as foes do who search. Answers with how far
     * an ankle goes past the limit of the rig, and how far the gun swings in half a tick, both in degrees.
     */
    private fun looksRound(): Pair<Double, Double> {
        var ankle = 0.0
        var swing = 0.0
        for (side in listOf(8.0, -8.0)) {
            val world = World(
                seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 55.0), 100.0), nextId = 10,
                foes = listOf(Foe(1, FoeKind.BANDOOKCHI, Vec2(40.0, 30.0), 100.0, Routine.Stand)),
            )
            val body = FoeBody(1)
            var before: Vec3? = null
            repeat(150) { tick ->
                Rules.EMPTY.with(Stage.FIRE) {
                    val foe = it.foes[0]
                    foe.pos = Vec2(foe.pos.x - 1.4 * DT, foe.pos.y)
                    foe.heading = Math.toRadians(-90 + side * maxOf(0, tick - 30))
                }.step(world, Input())
                body.observe(world)
                for (fraction in listOf(0.5, 1.0)) {
                    val seen = body.sample(fraction)!!
                    val held = seen.pose.copy().apply { clamp() }
                    for (foot in listOf(Bone.FOOT_R, Bone.FOOT_L)) ankle = maxOf(ankle, seen.pose[foot].degreesTo(held[foot]))
                    val points = seen.gun!!.frame.turn * Vec3.FORWARD
                    before?.let { swing = maxOf(swing, Math.toDegrees(acos((it dot points).coerceIn(-1.0, 1.0)))) }
                    before = points
                }
            }
        }
        return ankle to swing
    }

    @Test
    fun `Living · a man who looks round while he walks keeps his ankles whole`() {
        val ankle = looksRound().first
        assertTrue(ankle < 2.0, "An ankle is $ankle degrees past its limit")
    }

    @Test
    fun `Living · a man who looks round while he walks never swings his gun across`() {
        val swing = looksRound().second
        assertTrue(swing < 30.0, "The gun swings $swing degrees in half a tick")
    }
}
