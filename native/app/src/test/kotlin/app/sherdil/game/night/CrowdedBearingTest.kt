package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class CrowdedBearingTest {
    @Test fun sixAlignedWarningsKeepTheirOwnTargetsAndTheLastTapWins() {
        val post = chowki7()
        val start = Vec2(15.0, 183.0)
        val patrol = (0L..5L).map {
            ScenarioFoe(9101L + it, FoeKind.NISHANCHI, Vec2(35.0 + 9 * it, start.y))
        }
        val lane = post.scenario.copy(soldier = start, foes = patrol)
        val rules = Rules.BASE.with(Stage.DAMAGE) { world ->
            if (world.tick == 0L) for (foe in world.foes) {
                world.events += Event.Shot(foe.id, foe.kind.weapon, foe.pos, start, world.soldier.id)
            }
        }
        for (width in listOf(720, 1280)) {
            val game = NightSession(Attempt(post.copy(scenario = lane), rules, 7L))
            val world = game.world
            val step = 33_333_334L
            game.frame(0L)
            game.frame(step)
            assertEquals(6, game.warnings.size)
            val camera = ChaseCamera().apply { resize(width, 720); follow(world) }
            val edge = EdgeWarnings()
            fun place() {
                edge.clear()
                world.visible.clear()
                for (foe in world.foes.asReversed()) {
                    world.visible.add(foe.id)
                    edge.offer(foe, start)
                }
                edge.place(start, 270.0, width.toFloat(), 720f)
                assertEquals(6, edge.size)
            }
            fun press(index: Int) {
                val mark = edge[index]
                val id = requireNotNull(edge.idAt(mark.x, mark.y))
                assertEquals(9101L + index, id)
                game.faceWarning(id, camera)
                assertEquals(90.0, camera.yawDegrees, .001)
            }
            for (i in 0..5) {
                place()
                press(i)
                game.frame((i + 2L) * step)
                assertEquals(9101L + i, world.controls.tap)
            }
            // Before the next simulation tick, a second tap points past the rifle's reach.
            // It should turn the view without sending the previous guard's id to the game.
            world.foes.last().pos = Vec2(115.0, start.y)
            place()
            press(0)
            press(5)
            game.frame(8L * step)
            assertNull(world.controls.tap)
        }
    }
}
