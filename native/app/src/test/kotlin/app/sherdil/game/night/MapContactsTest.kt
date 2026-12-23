package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class MapContactsTest {
    private data class Dot(val id: Long, val at: Vec2, val ageTicks: Long, val cone: MapCone?) {
        val visible get() = ageTicks == 0L
    }

    private val MapContacts.foes get() = buildList { forEachFoe { id, at, age, cone -> add(Dot(id, at, age, cone)) } }
    private val MapContacts.ripples get() = buildList { forEachRipple { at, progress -> add(at to progress) } }

    private class Lane {
        val player = Soldier(0L, Vec2(10.0, 10.0), 100.0)
        val guard = Foe(1L, FoeKind.PEHREDAR, Vec2(15.0, 10.0), 80.0, Routine.Stand)
        val other = Foe(2L, FoeKind.PEHREDAR, Vec2(16.0, 13.0), 80.0, Routine.Stand)
        val hidden = Foe(3L, FoeKind.PEHREDAR, Vec2(25.0, 11.0), 80.0, Routine.Stand)
        val world = World(7L, Size(100.0, 100.0), player, 5L, listOf(guard, other, hidden), cover = listOf(
            Cover(4L, CoverKind.BRICK_WALL, Shape.Box(20.0, 4.0, .5, 20.0), 0.0)))
        val contacts = MapContacts()

        fun step(input: Input = Input(), end: (World) -> Unit = {}) {
            Rules.BASE.with(Stage.END) { end(it) }.step(world, input)
            contacts.observe(world)
        }
    }

    @Test fun `Hud · map shows only what the soldier knows`() {
        val lane = Lane()
        val lastSeen = lane.guard.pos
        lane.guard.heading = .7
        lane.step(Input(tap = lane.guard.id, holdFire = true))
        assertEquals(listOf(lane.guard.id, lane.other.id), lane.contacts.foes.map { it.id })
        val tagged = lane.contacts.foes.first()
        assertEquals(lastSeen, tagged.at)
        assertTrue(tagged.visible)
        assertEquals(.7, requireNotNull(tagged.cone).heading, .0)
        assertNull(lane.contacts.foes.last().cone)

        // Visibility was computed earlier in the tick. A moved guard can be
        // behind the wall before the map observes the completed tick.
        lane.step {
            lane.guard.pos = Vec2(26.0, 11.0)
            lane.guard.heading = -1.4
        }
        assertTrue(lane.guard.id in lane.world.visible)
        val remembered = lane.contacts.foes.first()
        assertEquals(lastSeen, remembered.at)
        assertFalse(remembered.visible)
        assertNull(remembered.cone)
        assertEquals(1L, remembered.ageTicks)
        repeat(5 * TICKS_PER_SECOND - 2) { lane.step() }
        assertEquals(lastSeen, lane.contacts.foes.first { it.id == lane.guard.id }.at)
        lane.step()
        assertEquals(listOf(lane.other.id), lane.contacts.foes.map { it.id })
    }

    @Test fun onlyAudibleNoiseLeavesAnonymousRipplesAndRetryClearsThem() {
        val lane = Lane()
        lane.step {
            it.events += Event.Step(lane.hidden.id, lane.hidden.pos, Surface.WOOD, 25.0)
            it.events += Event.Noise(lane.hidden.id, lane.hidden.pos, 25.0)
            it.events += Event.Noise(lane.other.id, Vec2(85.0, 85.0), 10.0)
            it.events += Event.Noise(lane.player.id, lane.player.pos, 25.0)
            it.events += Event.Shot(lane.hidden.id, Weapon.AK, Vec2(87.0, 88.0), lane.player.pos, lane.player.id)
        }
        assertEquals(listOf(Vec2(27.0, 9.0) to 0f), lane.contacts.ripples)
        assertTrue(lane.contacts.foes.none { it.id == lane.hidden.id })
        lane.contacts.observe(lane.world)
        assertEquals(1, lane.contacts.ripples.size)
        repeat(44) { lane.step() }
        assertEquals(44f / 45, lane.contacts.ripples.single().second, .0001f)
        lane.step()
        assertTrue(lane.contacts.ripples.isEmpty())

        lane.step { it.events += Event.Noise(lane.hidden.id, lane.hidden.pos, 25.0) }
        assertEquals(1, lane.contacts.ripples.size)
        lane.contacts.observe(Lane().world)
        assertTrue(lane.contacts.ripples.isEmpty())
        assertTrue(lane.contacts.foes.isEmpty())
    }

    @Test fun aFallenGuardOnlyClearsFromTheMapWhenTheSoldierCanSeeHim() {
        val lane = Lane()
        lane.step()
        val seen = lane.guard.pos
        lane.step { world ->
            lane.guard.pos = Vec2(25.0, 10.0)
            for (foe in listOf(lane.guard, lane.other)) {
                applyHit(world, Hit(foe.id, 200.0, Cause.BULLET, lane.player.pos, lane.player.id, Weapon.AK))
            }
        }
        assertTrue(lane.world.visible.isEmpty())
        assertEquals(listOf(Dot(lane.guard.id, seen, 1L, null)), lane.contacts.foes)
    }
}
