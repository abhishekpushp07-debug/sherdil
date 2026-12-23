package app.sherdil.ai.fight

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import java.util.Random
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

/** N022 sends the men to search and the routes of N023 lead them. Both together have to look right. */
class SearchPartyTest {
    @Test
    fun `Search party · five men go through a gap of one metre and never walk inside each other for long`() {
        val rules = Rules.BASE.withFighting()
        val chance = Random(5)
        repeat(12) { start ->
            val world = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
            repeat(5) { world.addFoe(FoeKind.BANDOOKCHI, Vec2(22 + 16 * chance.nextDouble(), 6 + 10 * chance.nextDouble())) }
            // The soldier crouches behind two walls in the corner, and the men are told of the place only once, at the start.
            for (shape in listOf(Shape.Box(5.0, 20.0, 24.5, 0.4), Shape.Box(30.5, 20.0, 24.5, 0.4), Shape.Box(56.0, 56.0, 4.0, 0.4), Shape.Box(56.0, 56.0, 0.4, 4.0))) {
                world.addCover(CoverKind.BRICK_WALL, shape)
            }
            for (at in listOf(Vec2(33.0, 30.0), Vec2(27.0, 34.0))) world.addCover(CoverKind.CRATE, Shape.Box(at.x - 0.5, at.y - 0.5, 1.0, 1.0))
            val place = Vec2(30.0, 30.0)
            for (foe in world.foes) {
                Senses.of(world)[foe].heard = Heard(place, world.tick, 60.0, blur = 0.0)
                raise(world, foe, Notice.ALERT, place)
            }
            val touching = mutableMapOf<Pair<Long, Long>, Int>()
            var longest = 0
            val beyond = mutableSetOf<Long>()
            repeat(900) {
                rules.step(world, Input(holdFire = true))
                for (a in world.foes) for (b in world.foes) if (a.id < b.id) {
                    val ticks = if (distance(a.pos, b.pos) < 0.7) (touching[a.id to b.id] ?: 0) + 1 else 0
                    touching[a.id to b.id] = ticks
                    longest = max(longest, ticks)
                }
                for (foe in world.foes) if (foe.pos.y > 21.0) beyond += foe.id
            }
            assertTrue(longest <= 90, "Start $start: two men are inside each other for $longest ticks")
            assertTrue(beyond.size == 5, "Start $start: only $beyond came through the gap")
        }
    }
}
