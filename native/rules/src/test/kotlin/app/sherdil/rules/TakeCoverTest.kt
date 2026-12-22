package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals

class TakeCoverTest {
    private fun world(at: Vec2, vararg cover: Pair<CoverKind, Shape>, foe: Vec2? = null) = Scenario(
        id = "cover", size = Size(60.0, 60.0), soldier = at,
        cover = cover.mapIndexed { index, (kind, shape) -> ScenarioCover(kind, shape, id = 1L + index) },
        foes = listOfNotNull(foe).map { ScenarioFoe(9, FoeKind.BANDOOKCHI, it) },
    ).world(seed = 7)

    private fun World.play(input: Input, ticks: Int = 1) = apply { repeat(ticks) { Rules.BASE.step(this, input) } }

    @Test
    fun `Cover · soldier has open, ducked and peeking states`() {
        val world = world(Vec2(30.0, 30.0))
        val neutral = Input()
        for (button in listOf(neutral.aad, neutral.blind, neutral.roll, neutral.climb)) assertFalse(button)
        assertEquals(Guard.OPEN, world.play(neutral).soldier.guard)

        for (guard in listOf(Guard.DUCKED, Guard.PEEKING)) {
            world.soldier.shelter = Shelter(cover = 1, heading = 0.0, guard)
            assertEquals(guard, world.soldier.guard)
            assertEquals(guard, world.copy().soldier.guard)
        }
        val prints = Guard.entries.map { guard ->
            world.soldier.shelter = if (guard == Guard.OPEN) null else Shelter(cover = 1, heading = 0.0, guard)
            world.fingerprint()
        }
        assertEquals(3, prints.toSet().size)
        for (pressed in listOf(Input(aad = true), Input(blind = true), Input(roll = true), Input(climb = true))) {
            assertNotEquals(world().fingerprintAfter(neutral), world().fingerprintAfter(pressed), "$pressed is missing from the fingerprint")
        }
    }

    private fun world() = world(Vec2(30.0, 30.0))

    private fun World.fingerprintAfter(input: Input): String {
        Rules.EMPTY.step(this, input)
        return fingerprint()
    }
}
