package app.sherdil.firstnight

import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import kotlin.test.Test
import kotlin.test.assertEquals

class RoofSightTest {
    /** The soldier is at the signal hut and a man on the shelf south of it faces him. */
    private fun chowki(): Pair<World, Foe> {
        val world = chowki7().scenario.world(seed = 7)
        world.soldier.pos = Vec2(84.0, 96.0)
        return world to checkNotNull(world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(84.0, 110.0))))
    }

    @Test
    fun `Roof sight · on the signal roof he and a man in the yard see each other`() {
        val (world, man) = chowki()
        assertEquals(listOf(false, false), listOf(canSee(world, world.soldier, man), canSee(world, man, world.soldier)), "in the room")
        world.soldier.raised = 3.0
        assertEquals(listOf(true, true), listOf(canSee(world, world.soldier, man), canSee(world, man, world.soldier)), "on the roof")
    }
}
