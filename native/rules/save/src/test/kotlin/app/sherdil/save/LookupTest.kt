package app.sherdil.save

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.coverInReach
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.scenarios.range
import app.sherdil.rules.slide
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Lookups are not saved. They must follow from the pieces that are there now. */
class LookupTest {
    private val wall = ScenarioCover(CoverKind.HUT_WALL, Shape.Box(27.0, 104.0, 6.0, 0.5), id = 1)
    private val hut = ScenarioCover(CoverKind.HUT_WALL, Shape.Box(40.0, 100.0, 4.0, 0.3), id = 2)
    private val authored = range().copy(cover = listOf(wall, hut), items = emptyList())
    private val crate = Shape.Box(20.0, 108.0, 1.0, 1.0)

    /** What everybody can see, walk through and hide behind, asked from places all over that part of the map. */
    private fun answers(world: World): List<Any?> {
        val places = (18..46 step 2).flatMap { x -> (96..112 step 2).map { y -> Vec2(x + 0.5, y + 0.5) } }
        return places.flatMap { at ->
            val to = Vec2(at.x + 3.0, at.y - 6.0)
            val moved = slide(world, at, to - at)
            listOf(lineOfSight(world, at, 1.6, to, 1.6), moved.end, moved.bumped, coverInReach(world, at)?.piece?.kind)
        }
    }

    private fun World.pieces() = cover.map { Triple(it.kind, it.shape, it.hp) }

    @Test
    fun `Lookup · after loading, a piece that is gone hides and stops nobody, and a new one does`() {
        val live = authored.world(seed = 7)
        Rules.BASE.step(live, Input())
        val before = answers(live) // so the live world has built its lookups before the scene changes
        live.removeCover(1)
        live.addCover(CoverKind.CRATE, crate)
        val records = records(scenario = authored)
        val loaded = records.opened(records.save(live)).world

        val never = authored.copy(cover = listOf(hut, ScenarioCover(CoverKind.CRATE, crate)))
        val expected = never.world(seed = 7)
        assertEquals(expected.pieces(), loaded.pieces())
        assertEquals(answers(expected), answers(loaded))
        assertNotEquals(before, answers(loaded))
    }
}
