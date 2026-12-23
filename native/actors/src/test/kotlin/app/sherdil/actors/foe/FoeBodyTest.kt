package app.sherdil.actors.foe

import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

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
}
