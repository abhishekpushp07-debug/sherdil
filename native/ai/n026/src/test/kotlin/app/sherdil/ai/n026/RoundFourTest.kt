package app.sherdil.ai.n026

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals

/** The breaker's fourth round. */
class RoundFourTest {
    private val rules = Rules.BASE.withMorale()

    @Test
    fun `Morale · a door in the corner of two walls lets men out`() {
        val door = Vec2(50.0, 20.0)
        val world = field(door)
        // The gap is 30 cm wide. South-east of it a man has room to stand, but between two of the directions that are tried.
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(49.5, 18.6, 0.4, 3.4))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(50.2, 19.8, 2.6, 0.4))
        world.soldier.pos = Vec2(50.0, 95.0)
        val start = Vec2(50.0, 45.0)
        val room = Vec2(50.65, 20.75)
        assertEquals(true, gridOf(world).clear(room, room) && isThere(world, room, door) && findPath(gridOf(world), start, room) != null)

        val man = world.bringIn(FoeKind.BANDOOKCHI to start).single()
        world.civilians += Civilian(500, start)
        free(world, 500, door)
        rules.step(world, Input())
        Morale.of(world)[world.squadOf(man)]!!.morale = 10.0
        val events = (1..1200).flatMap<Int, Event> {
            rules.step(world, Input())
            world.events.toList()
        }
        assertEquals(listOf(true, true), listOf(Escaped(man) in events, Sheltered(500) in events), "The runner and the freed person got there")
    }
}
