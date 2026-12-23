package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class FieldMapTest {
    @Test fun `Hud · map shows cover north up`() {
        val dial = MapDial()
        val origin = Vec2(45.0, 51.0)
        dial.objective(origin, origin)
        assertTrue(dial.hasGoal)
        assertEquals(0f, dial.goalX, 0f)
        assertEquals(0f, dial.goalY, 0f)
        dial.objective(origin, Vec2(55.0, 31.0))
        assertEquals(20f, dial.goalX, 0f)
        assertEquals(-40f, dial.goalY, 0f)
        assertFalse(dial.distant)
        dial.objective(origin, Vec2(15.0, 91.0))
        assertTrue(dial.distant)
        assertEquals(-42f, dial.goalX, .001f)
        assertEquals(56f, dial.goalY, .001f)
        dial.objective(origin, null)
        assertFalse(dial.hasGoal)
    }

    @Test fun `Hud · map shows only what the soldier knows`() {
        val rules = Rules.EMPTY.with(Stage.DAMAGE) { w ->
            if (w.tick == 0L) w.events += Event.Step(700L, w.soldier.pos, Surface.WOOD, 10.0)
        }
        val session = NightSession(Attempt(chowki7(), rules, 7L))
        session.frame(0L)
        assertEquals(5, session.frame(166_666_667L))
        fun rings() = mutableListOf<Float>().apply { session.mapContacts.forEachRipple { _, p -> add(p) } }
        assertEquals(listOf(4f / 45), rings())
        session.world.status = Status.LOST
        session.retry()
        assertTrue(rings().isEmpty())
    }

    @Test fun `Hud · nothing covers soldier or target on map`() {
        val dial = MapDial()
        assertTrue(dial.place(720f, 720f, EdgeWarnings()))
        dial.protect(dial.x + 80, dial.y + 80, 8f, 8f)
        assertEquals(1f, dial.opacity, 0f)
        dial.protect(dial.x + 90, dial.y, 12f, 4f)
        assertEquals(.15f, dial.opacity, 0f)
        dial.protect(dial.x + 200, dial.y, 1f, 1f)
        assertEquals(.15f, dial.opacity, 0f)
        dial.place(720f, 720f, EdgeWarnings())
        assertEquals(1f, dial.opacity, 0f)
    }

    @Test fun mapLeavesCreaseButtonsAndWarningTapsFreeAtEveryCrowdLevel() {
        val origin = Vec2(0.0, 0.0)
        val dial = MapDial()
        val edges = EdgeWarnings()
        var crowded = false
        for ((w, h) in listOf(720f to 720f, 720f to 864f, 864f to 720f, 1149f to 720f,
            1150f to 720f, 1280f to 720f, 1440f to 720f)) {
            val controls = FieldControls(w, h)
            for (left in 0..6) for (right in 0..6 - left) {
                edges.clear()
                for (i in 0 until left + right) {
                    val pos = Vec2(if (i < left) -1.0 else 1.0, -4.0)
                    edges.offer(Foe(i + 10L, FoeKind.BANDOOKCHI, pos, 80.0, Routine.Stand),
                        origin, EdgeWarnings.halfWidth(133f, 68f))
                }
                edges.place(origin, 0.0, w, h)
                if (!dial.place(w, h, edges)) {
                    assertTrue(left > 0 && right > 0 && w < 1150f)
                    crowded = true
                    continue
                }
                assertTrue(abs(dial.x - w / 2) >= MapDial.RIM + 24f)
                assertTrue(dial.x in MapDial.RIM..w - MapDial.RIM)
                assertTrue(dial.y in 129f + MapDial.RIM..h - MapDial.RIM)
                with(controls) {
                    for (area in listOf(sprint, heal, crouch, shelter, reload, roll, use, fire, swap)) {
                        assertFalse(dial.overlaps(area.x, area.y, area.right - area.x, area.radius))
                    }
                }
                for (i in 0 until edges.size) {
                    val m = edges[i]
                    assertFalse(dial.overlaps(m.x, m.y, m.halfWidth, m.halfHeight))
                }
            }
        }
        assertTrue(crowded)
    }
}
