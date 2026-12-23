package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.solve
import app.sherdil.rules.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What the other crouch tests let pass when a line of Lowering is broken on purpose. */
class CrouchGuardTest {
    private fun wall() = Scenario(
        "wall", Size(100.0, 100.0), Vec2(50.0, 50.5), cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(40.0, 49.4, 20.0, 0.6))),
    ).world(seed = 7)

    @Test
    fun `Crouch · a man who is first seen low is low at once`() {
        fun head(world: World) = Walker(world.soldier.id).also { it.observe(world) }.sample(1.0).let { solve(it.pose, it.placement)[Bone.HEAD].at.y }
        val crouched = field().also { it.soldier.stance = Stance.CROUCH }
        assertTrue(head(field()) > 1.35 && head(crouched) < 1.15, "${head(field())} ${head(crouched)}")
        val ducked = wall().also { for (tick in 1..20) Rules.BASE.step(it, Input(aad = true)) }
        assertEquals(Guard.DUCKED, ducked.soldier.guard)
        assertTrue(head(ducked) < 0.9, "${head(ducked)}")
        for ((stance, low) in listOf(Stance.STAND to 0.0, Stance.CROUCH to 1.0, Stance.PRONE to 1.0)) {
            assertEquals(low, Lowering().also { it.observe(field().soldier.also { man -> man.stance = stance }) }.at, "$stance")
        }
    }

    @Test
    fun `Cover · he is neither down nor up a tick before the rules say so`() {
        val world = wall()
        val lowering = Lowering().also { it.observe(world.soldier) }
        val seen = mutableListOf(world.soldier.guard to lowering.at)
        for (tick in 1..60) {
            Rules.BASE.step(world, Input(aad = tick <= 20 || tick > 40))
            lowering.observe(world.soldier)
            seen += world.soldier.guard to lowering.at
        }
        val rises = seen.zipWithNext().single { (a, b) -> a.first == Guard.DUCKED && b.first == Guard.PEEKING }
        assertEquals(1.85, rises.first.second, 1e-9)
        assertTrue(rises.second.second in 1.40..1.60, "$rises")
        val ducks = seen.zipWithNext().single { (a, b) -> a.first == Guard.PEEKING && b.first == Guard.DUCKED }
        assertTrue(ducks.first.second < 1.95 && ducks.second.second == 2.0, "$ducks")
    }
}
