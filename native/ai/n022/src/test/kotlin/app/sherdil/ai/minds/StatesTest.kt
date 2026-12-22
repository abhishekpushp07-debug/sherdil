package app.sherdil.ai.minds

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rules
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
        world.play(100, Rules.BASE.withMinds())
        world.addFoe(FoeKind.DHAAVA, Vec2(17.0, 5.0))
        assertEquals(State.Routine, Minds.of(world)[world.foes[3]].state, "Before his first tick")
        world.play(1, Rules.BASE.withMinds())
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

    @Test
    fun `States · thresholds move him up`() {
        fun after(aware: Double, from: State = State.Routine): State {
            val world = field(Vec2(20.0, 20.0))
            world.play()
            world.mind().state = from
            world.sense().aware = aware
            world.sense().hear(world, Vec2(5.0, 5.0))
            world.sense().see(world, Vec2(6.0, 6.0), tick = 0, now = true)
            val changes = world.play().filterIsInstance<Changed>()
            val state = world.mind().state
            assertEquals(if (state == from) emptyList() else listOf(from to state), changes.map { it.from to it.to })
            return state
        }

        val spot = Vec2(5.0, 5.0)
        val seen = Vec2(6.0, 6.0)
        assertEquals(State.Routine, after(34.999))
        assertEquals(State.Suspicious(spot), after(35.0))
        assertEquals(State.Suspicious(spot), after(69.999))
        assertEquals(State.Alert(spot), after(70.0))
        assertEquals(State.Alert(spot), after(99.999))
        assertEquals(State.Combat(seen), after(100.0), "A noise never tells him whom to fight")
        assertEquals(State.Alert(spot), after(70.0, from = State.Suspicious(seen)))
        assertEquals(State.Combat(seen), after(100.0, from = State.Suspicious(spot)))
        assertEquals(State.Combat(seen), after(100.0, from = State.Alert(spot)))
        assertEquals(State.Alert(seen), after(50.0, from = State.Alert(seen)), "He does not calm down by himself")
        assertEquals(State.Combat(spot), after(100.0, from = State.Combat(spot)), "He is in the fight already")
        assertEquals(State.Combat(spot), after(70.0, from = State.Combat(spot)))
    }

    @Test
    fun `States · the newer of ear and eye gives the spot`() {
        val eye = Vec2(6.0, 6.0)
        val ear = Vec2(5.0, 5.0)
        fun after(aware: Double, seen: Long?, heard: Long?, now: Boolean = false): Changed? {
            val world = field(Vec2(20.0, 20.0))
            world.sense().aware = aware
            if (seen != null) world.sense().see(world, eye, seen, now)
            if (heard != null) world.sense().hear(world, ear, heard)
            return world.play().filterIsInstance<Changed>().singleOrNull()
        }

        assertEquals(Changed(1, State.Routine, State.Suspicious(ear), Why.HEARD), after(35.0, seen = 40, heard = 50))
        assertEquals(Changed(1, State.Routine, State.Suspicious(eye), Why.SAW), after(35.0, seen = 50, heard = 40))
        assertEquals(Changed(1, State.Routine, State.Alert(eye), Why.SAW), after(70.0, seen = 50, heard = 50))
        assertEquals(Changed(1, State.Routine, State.Suspicious(eye), Why.SAW), after(35.0, seen = 50, heard = null))
        assertEquals(Changed(1, State.Routine, State.Suspicious(ear), Why.HEARD), after(35.0, seen = null, heard = 50))
        assertEquals(Changed(1, State.Routine, State.Combat(eye), Why.CONFIRMED), after(100.0, seen = 40, heard = 50, now = true))
        assertEquals(
            Changed(1, State.Routine, State.Alert(ear), Why.HEARD), after(100.0, seen = 40, heard = 50),
            "A shout makes him sure, but he fights only a man he sees",
        )
        assertEquals(Changed(1, State.Routine, State.Alert(ear), Why.HEARD), after(100.0, seen = null, heard = 50))
        assertEquals(null, after(100.0, seen = null, heard = null), "He knows of no place at all")
    }

    @Test
    fun `States · a man who lost sight fights again only when he sees`() {
        val old = Vec2(6.0, 6.0)
        val new = Vec2(8.0, 6.0)
        val world = field(Vec2(20.0, 20.0))
        world.mind().state = State.Lost(old)
        world.sense().see(world, old)
        world.sense().aware = 100.0
        world.play(45)
        assertEquals(State.Lost(old), world.mind().state, "Awareness left over from the fight is not sight")
        world.sense().see(world, new, now = true)
        assertEquals(listOf(Changed(1, State.Lost(old), State.Combat(new), Why.SAW)), world.play().filterIsInstance<Changed>())
    }
}
