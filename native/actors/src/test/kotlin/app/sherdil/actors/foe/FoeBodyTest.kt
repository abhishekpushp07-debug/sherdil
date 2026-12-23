package app.sherdil.actors.foe

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.solve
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
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class FoeBodyTest {
    private fun yard() = World(
        seed = 5, size = Size(60.0, 60.0), soldier = Soldier(0, Vec2(30.0, 50.0), 100.0), nextId = 10,
        foes = listOf(Foe(1, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0), 100.0, Routine.Stand)),
    )

    @Test
    fun `Foe body · looking at him leaves the world as it was`() {
        val (seen, alone) = yard() to yard()
        val body = FoeBody(1)
        repeat(30) {
            for (world in listOf(seen, alone)) Rules.EMPTY.step(world, Input())
            body.observe(seen)
            assertNotNull(body.sample(0.5)?.gun)
        }
        assertEquals(alone.fingerprint(), seen.fingerprint())
    }

    @Test
    fun `Foe body · nobody is drawn for a foe who was never there`() {
        assertNull(FoeBody(9).also { it.observe(yard()) }.sample(1.0))
    }

    /** Every joint and the gun, to compare two moments. */
    private fun FoeMoment.places() = solve(pose, placement).let { man -> Bone.entries.map { man[it] } } + gun?.frame

    /** One tick in which he goes a step north, and dies if asked to. */
    private fun World.step(dies: Boolean = false) = Rules.EMPTY.with(Stage.FIRE) {
        val foe = it.foes[0]
        if (foe.hp > 0) foe.pos = Vec2(foe.pos.x, foe.pos.y - 1.4 * DT)
        if (dies) foe.hp = 0.0
    }.step(this, Input())

    @Test
    fun `Foe body · he falls from where he was drawn last and then lies still`() {
        // At every point of his stride, also with a boot in the air.
        for (ticks in 20..34) {
            val world = yard()
            val body = FoeBody(1)
            repeat(ticks) { world.step(); body.observe(world) }
            val last = body.sample(1.0)!!.places()
            world.step(dies = true)
            body.observe(world)
            assertEquals(last, body.sample(0.0)!!.places())
            for ((a, b) in last.zip(body.sample(0.01)!!.places())) assertTrue((a!!.at - b!!.at).length < 0.005, "After $ticks ticks $a jumps to $b")
            repeat(50) { world.step(); body.observe(world); body.observe(world) }
            val lies = body.sample(0.5)!!
            assertTrue(solve(lies.pose, lies.placement)[Bone.HEAD].at.y < 0.35)
            assertNotNull(lies.gun)
            world.step()
            body.observe(world)
            assertSame(lies, body.sample(1.0))
        }
    }

    @Test
    fun `Foe body · a man first seen dead already lies still`() {
        val world = yard()
        repeat(5) { world.step() }
        world.step(dies = true)
        val body = FoeBody(1).also { it.observe(world) }
        val first = body.sample(0.0)!!
        assertTrue(solve(first.pose, first.placement)[Bone.HEAD].at.y < 0.35)
        world.step()
        body.observe(world)
        assertSame(first, body.sample(1.0))
    }

    @Test
    fun `Foe body · a game loaded from before his death shows him alive`() {
        val world = yard()
        val body = FoeBody(1)
        repeat(5) { world.step(); body.observe(world) }
        val saved = world.copy()
        repeat(9) { world.step(dies = true); body.observe(world) }
        body.observe(saved)
        assertTrue(body.sample(1.0)!!.let { solve(it.pose, it.placement) }[Bone.HEAD].at.y > 1.4)
    }
}
