package app.sherdil.game.night

import app.sherdil.actors.rig.PALETTE_FLOATS
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class GuardReadyTest {
    @Test fun riflemanSearchesWithTheStockRaised() = search(FoeKind.BANDOOKCHI)
    @Test fun sentrySearchesWithThePistolBelowTheSightline() = search(FoeKind.PEHREDAR)

    private fun search(kind: FoeKind) {
        val guard = Foe(1, kind, Vec2(40.0, 48.0), kind.hp, Routine.Stand)
        val man = Soldier(0, Vec2(40.0, 40.0), 100.0)
        val world = World(7, Size(80.0, 80.0), man, 2, listOf(guard))
        val mind = mindOf(world, guard)
        val actor = PatrolPose(guard.id, false)

        fun draw(): FloatArray {
            val before = world.fingerprint()
            actor.observe(world)
            val data = FloatArray(PALETTE_FLOATS + 16)
            actor.matrices(world).get(data)
            assertEquals(before, world.fingerprint())
            return data
        }

        // In weapon space the muzzle points along -Z. Read the vertical
        // component of that direction directly from the GPU palette.
        fun up(data: FloatArray) = -data[PALETTE_FLOATS + 9]
        val rest = draw()
        mind.pose = Pose.AIM // N022 search. He has a clue, no firing solution.
        val alert = draw()
        man.raised = 3.0
        assertArrayEquals("An unseen player changed the search", alert, draw(), 0f)
        guard.aiming = true
        assertEquals("Acquired player on roof", 3.0 / kotlin.math.sqrt(73.0), up(draw()).toDouble(), .001)
        man.raised = 0.0
        val aimed = draw()
        assertEquals(0f, up(aimed), .001f)
        assertTrue("$kind rest=${up(rest)} alert=${up(alert)} aimed=${up(aimed)}",
            up(alert) > up(rest) + .12f && up(alert) < up(aimed) - .12f)

        // A stale aim instruction must not put a surrendered guard's gun back.
        guard.surrendered = true
        val empty = draw()
        assertNull(actor.muzzle(world))
        assertTrue((0..11).all { empty[PALETTE_FLOATS + it] == 0f })
        guard.surrendered = false
        guard.aiming = false
        mind.pose = Pose.STAND
        assertArrayEquals(rest, draw(), 0f)
    }
}
