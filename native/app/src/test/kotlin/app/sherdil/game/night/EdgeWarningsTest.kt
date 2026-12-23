package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class EdgeWarningsTest {
    private val origin = Vec2(0.0, 0.0)
    private fun foe(id: Long, x: Double, y: Double) =
        Foe(id, FoeKind.PEHREDAR, Vec2(x, y), 80.0, Routine.Stand)

    @Test fun warningTextFitsAtTheMinimumSizeWithoutShrinkingTheTapTarget() {
        assertTrue(EdgeWarnings.TEXT_SIZE >= 24f)
        // Roboto Medium at 24 units, rounded up. The live HUD measures the installed font.
        val range = 68f // 888 m
        val edges = EdgeWarnings()
        for (name in listOf(70f, 133f)) for (side in listOf(1.0, -1.0)) {
            val span = EdgeWarnings.halfWidth(name, range)
            edges.clear()
            edges.offer(foe(101L, side, 0.0), origin, span)
            for (width in listOf(720f, 864f, 1440f)) {
                edges.place(origin, 0.0, width, 720f)
                val mark = edges[0]
                val left = side < 0
                assertTrue(mark.rangeX(left) - range >= mark.nameX(left) + name + 8f)
                assertTrue(mark.halfWidth >= 106f)
                assertTrue(abs(mark.x - width / 2) - mark.halfWidth >= 72f)
                val oldInnerEdge = if (left) 223f else width - 223f
                assertEquals(101L, edges.idAt(oldInnerEdge, mark.y))
                assertEquals(101L, edges.idAt(mark.x + mark.rangeX(left) - range / 2, mark.y))
            }
        }
    }

    @Test fun theNearestSixKeepDistanceOrderAndIdTiesOnBothSidesOfTheCamera() {
        val men = listOf(
            foe(8, -24.0, -7.0), foe(7, 24.0, -7.0), foe(6, 24.0, 7.0), foe(5, -24.0, 7.0),
            foe(4, -3.0, 4.0), foe(3, 3.0, 4.0), foe(2, -2.0, 0.0), foe(1, 2.0, 0.0),
        )
        val edges = EdgeWarnings()
        for (order in listOf(men, men.reversed())) {
            edges.clear()
            for (man in order) edges.offer(man, origin)
            edges.place(origin, 0.0, 1280f, 720f)
            assertEquals(6, edges.size)
            assertEquals((1L..6L).toList(), (0 until edges.size).map { edges[it].foe.id })
            assertEquals(listOf(2, 2, 5, 5, 25, 25), (0 until edges.size).map { edges[it].metres.toInt() })
            assertTrue(edges[2].x > 640f && edges[3].x < 640f)
            edges.place(origin, 180.0, 1280f, 720f)
            assertTrue(edges[2].x < 640f && edges[3].x > 640f)
        }
    }

    @Test fun evenSixBehindOneShoulderClearReloadSprintSwitchAndTheClock() {
        for (width in listOf(720f, 864f, 1280f, 1600f)) for (side in listOf(1.0, -1.0)) {
            val edges = EdgeWarnings()
            for (id in 1L..6L) edges.offer(foe(id, side, id * 10.0), origin)
            edges.place(origin, 0.0, width, 720f)
            for (i in 0 until edges.size) {
                val mark = edges[i]
                val top = mark.y - mark.halfHeight
                val bottom = mark.y + mark.halfHeight
                assertEquals(mark.foe.id, edges.idAt(mark.x, mark.y))
                assertNull(edges.idAt(width / 2f, mark.y))
                val left = mark.x - mark.halfWidth
                val right = mark.x + mark.halfWidth
                assertTrue(left >= 0f && right <= width)
                if (side < 0) {
                    assertTrue("clock at $top", top > 117)
                    assertTrue("Sprint at $bottom", right < 79 || bottom < 366)
                } else {
                    assertTrue("Reload at $top..$bottom", left > width - 21 || bottom < 430)
                    if (width < 1150f) assertTrue("Switch at $top", left > width - 80 || top > 173)
                }
                for (j in 0 until i) assertTrue(abs(edges[j].y - mark.y) > 2 * mark.halfHeight)
            }
        }
    }

    @Test fun aReusedLaneCannotRetargetThePressAndExpiredWarningsCannotTurnTheCamera() {
        val game = warned()
        val camera = ChaseCamera().apply { resize(1280, 720); follow(game.world) }
        val edges = EdgeWarnings()
        val soldier = game.world.soldier
        val first = game.world.foes.first()
        val second = game.world.foes.last()
        second.pos = first.pos
        edges.offer(first, soldier.pos)
        edges.place(soldier.pos, 0.0, 1280f, 720f)
        val down = requireNotNull(edges.idAt(edges[0].x, edges[0].y))
        edges.clear()
        first.surrendered = true
        edges.offer(second, soldier.pos)
        edges.place(soldier.pos, 0.0, 1280f, 720f)
        assertNotEquals(down, edges.idAt(edges[0].x, edges[0].y))
        game.faceWarning(down, camera)
        game.faceWarning(second.id, camera) // This guard never shot.
        assertEquals(0L, camera.revision)
        first.surrendered = false
        repeat(31) { game.frame((it + 2) * 33_333_334L) }
        assertTrue(game.warnings.isEmpty())
        game.faceWarning(down, camera)
        assertEquals(0L, camera.revision)
    }

    private fun warned(): NightSession {
        val rules = Rules.BASE.with(Stage.DAMAGE) { world ->
            val foe = world.foes.first()
            val man = world.soldier
            if (world.tick == 0L) world.events += Event.Shot(foe.id, Weapon.AK, foe.pos, man.pos, man.id)
        }
        return NightSession(Attempt(chowki7(), rules, 7L)).apply {
            frame(0L)
            frame(33_333_334L)
        }
    }

    @Test fun aTapTurnsTowardTheWarningButOnlyRequestsAimForAVisibleInRangeThreat() {
        for ((metres, visible) in listOf(60 to true, 100 to true, 60 to false)) {
            val game = warned()
            val world = game.world
            val man = world.soldier
            val foe = world.foes.first()
            man.pos = Vec2(15.0, 100.0)
            foe.pos = Vec2(15.0, 100.0 + metres)
            world.visible.clear()
            if (visible) world.visible.add(foe.id)
            val camera = ChaseCamera().apply { resize(864, 720); follow(world) }
            game.faceWarning(foe.id, camera)
            assertEquals(180.0, camera.yawDegrees, .0001)
            game.frame(66_666_668L)
            assertEquals(if (visible && metres <= 80) foe.id else null, world.controls.tap)
        }
    }
}
