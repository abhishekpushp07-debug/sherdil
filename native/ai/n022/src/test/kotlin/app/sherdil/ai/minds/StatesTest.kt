package app.sherdil.ai.minds

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

class StatesTest {
    @Test
    fun `States · every foe starts in routine`() {
        val world = field(Vec2(5.0, 5.0), Vec2(9.0, 5.0), Vec2(13.0, 5.0))
        assertEquals(State.Routine, Minds.of(world)[world.foes[0]].state, "Before the first tick")
        world.play(100)
        world.addFoe(FoeKind.DHAAVA, Vec2(17.0, 5.0))
        assertEquals(State.Routine, Minds.of(world)[world.foes[3]].state, "Before his first tick")
        world.play()
        val minds = world.foes.map { Minds.of(world)[it] }
        assertEquals(List(4) { State.Routine }, minds.map { it.state })
        assertNotSame(minds[0], minds[1], "Two men share one mind")
    }

    @Test
    fun `States · looking at a mind does not change the world`() {
        val world = field(Vec2(5.0, 5.0))
        fun look() {
            val before = world.fingerprint()
            world.foes.forEach { Minds.of(world)[it].state }
            assertEquals(before, world.fingerprint())
        }
        look()
        world.play()
        world.addFoe(FoeKind.DHAAVA, Vec2(17.0, 5.0))
        look()
    }
}
