package app.sherdil.ai.n027

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Player
import app.sherdil.rules.Rng
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.lineOfSight
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The parts that the arena runs trust. */
class ArenaDirectorTest {
    private val size = Size(160.0, 220.0)

    @Test
    fun `Director · the arena's own sight agrees with the game's sight on level ground`() {
        var blocked = 0
        var open = 0
        for (seed in 1L..100L) {
            val rng = Rng(seed)
            val world = World(seed, size, Soldier(0, Vec2(1.0, 1.0), Player.HP), nextId = 1)
            repeat(12) {
                val kind = CoverKind.entries[rng.below(CoverKind.entries.size)]
                world.addCover(kind, Shape.Box(rng.between(5.0, 140.0), rng.between(5.0, 200.0), rng.between(0.4, 14.0), rng.between(0.4, 14.0)))
            }
            repeat(200) {
                val a = Vec2(rng.between(0.0, 160.0), rng.between(0.0, 220.0))
                val b = Vec2(rng.between(0.0, 160.0), rng.between(0.0, 220.0))
                fun inside(at: Vec2) = world.cover.any { (it.shape as Shape.Box).let { box -> at.x in box.x - 0.35..box.x + box.w + 0.35 && at.y in box.y - 0.35..box.y + box.h + 0.35 } }
                if (inside(a) || inside(b)) return@repeat
                val game = lineOfSight(world, a, 1.6, b, 1.6) || lineOfSight(world, b, 1.6, a, 1.6)
                assertEquals(game, plainSight(world, a, b), "Seed $seed: $a to $b")
                if (game) open++ else blocked++
            }
        }
        assertTrue(open > 1_000 && blocked > 1_000, "open $open, blocked $blocked")
    }

    @Test
    fun `Director · every seed is run once, in order, and a failure in one is not lost`() {
        assertEquals((1L..500L).toList(), eachSeed(1L..500L) { it })
        assertFailsWith<Exception> { eachSeed(1L..500L) { if (it == 377L) error("seed 377") else it } }
    }
}
