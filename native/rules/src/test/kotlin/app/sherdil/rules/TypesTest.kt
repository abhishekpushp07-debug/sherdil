package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotSame

class TypesTest {
    @Test
    fun `Types · a typed world holds every kind of thing`() {
        val soldier = Soldier(id = 0, pos = Vec2(30.0, 110.0), hp = 100.0)
        val foe = Foe(id = 5, kind = FoeKind.BANDOOKCHI, pos = Vec2(30.0, 95.0), hp = 100.0, routine = Routine.Stand)
        val item = Item(id = 3, itemId = "bandage", pos = Vec2(31.0, 110.0), count = 1)
        val cover = Cover(id = 1, kind = CoverKind.SANDBAG_WALL, shape = Shape.Box(27.0, 107.0, 2.0, 0.6), hp = 0.0)
        val zone = Zone(Shape.Circle(10.0, 10.0, 2.0), Surface.SNOW, ground = 1.5)
        val input = Input(mx = 1.0, my = 0.0, stance = Stance.CROUCH, holdFire = true, tap = foe.id)
        val world = World(
            seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 6,
            foes = listOf(foe), items = listOf(item), cover = listOf(cover), zones = listOf(zone),
        )
        world.controls = input
        world.events += Event.Lost()

        assertEquals(0, world.tick)
        assertEquals(Status.PLAYING, world.status)
        assertEquals(listOf(5L, 3L, 1L), listOf(world.foes[0].id, world.items[0].id, world.cover[0].id))
        assertEquals(CoverHeight.LOW to CoverMaterial.SANDBAG, cover.kind.height to cover.kind.material)
        assertEquals(1.5, world.zones[0].ground)
        assertEquals(foe.id, world.controls.tap)
        assertEquals(listOf<Event>(Event.Lost()), world.events)

        val other = World(seed = 7, size = Size(60.0, 120.0), soldier = Soldier(0, Vec2(1.0, 1.0), 100.0), nextId = 1)
        assertNotSame(world.events, other.events)
        assertEquals(emptyList(), other.events)
    }
}
