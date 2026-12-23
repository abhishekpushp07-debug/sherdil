package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.ulp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SightTwinTest {
    /** Half of the worlds stand on a half metre grid, so corners, edges and zone borders often meet exactly. */
    private fun Rng.metres(low: Double, high: Double, snapped: Boolean) =
        between(low, high).let { if (snapped) (it * 2).toInt() / 2.0 else it }

    /** Somewhere in a yard 60 metres wide. */
    private fun Rng.place(corner: Double, snapped: Boolean) =
        Vec2(corner + metres(0.0, 60.0, snapped), corner + metres(0.0, 60.0, snapped))

    private fun Rng.shape(corner: Double, most: Double, snapped: Boolean): Shape {
        val at = place(corner, snapped)
        return if (next() < 0.4) Shape.Circle(at.x, at.y, metres(0.5, most / 2, snapped))
        else Shape.Box(at.x, at.y, metres(0.5, most, snapped), metres(0.5, most, snapped))
    }

    private fun yard(seed: Long): World {
        val rng = Rng(seed)
        val snapped = seed % 2 == 0L
        // One yard in four lies across 640 metres, where the grid starts again from its first cell.
        val corner = if (seed % 4 == 1L) 610.0 else 0.0
        val zones = List(if (seed % 3 == 0L) 0 else 1 + rng.below(8)) {
            Zone(rng.shape(corner, 25.0, snapped), Surface.GROUND, if (seed % 3 == 1L) (rng.below(13) - 4) * 0.5 else rng.between(-2.0, 5.0))
        }
        // One yard in ten has a slope, which answers by sampling.
        val slope = object : Terrain {
            override fun height(at: Vec2) = (at.x + at.y) / 20
            override fun surface(at: Vec2) = Surface.GROUND
        }
        val foes = List(12) { id ->
            Foe(id + 1L, rng.pick(FoeKind.entries), rng.place(corner, snapped), 100.0, Routine.Stand).also {
                it.stance = rng.pick(Stance.entries)
                it.heading = rng.between(-PI, PI)
            }
        }
        val cover = List(rng.below(30)) { id ->
            val kind = rng.pick(CoverKind.entries)
            Cover(id + 100L, kind, rng.shape(corner, 8.0, snapped), kind.hp)
        }
        return World(
            seed, Size(700.0, 700.0), Soldier(0, rng.place(corner, snapped), 100.0).also { it.stance = rng.pick(Stance.entries) }, nextId = 1000, foes = foes,
            cover = cover, zones = zones, weather = rng.pick(Weather.entries), lamps = List(rng.below(4)) { rng.place(corner, snapped) },
            terrain = if (seed % 10 == 0L) slope else ZoneTerrain(zones),
        )
    }

    private data class Path(val crossed: List<Long>, val stoppedAt: Double?, val stoppedBy: Long?, val scale: Double)

    private fun BulletPath.plain() = Path(crossed.map { it.id }, stoppedAt, stoppedBy?.id, scale)

    @Test
    fun `Los · the fast answer is the plain answer`() {
        var clear = 0
        var ground = 0
        var pieces = 0
        var through = 0
        var seen = 0
        var turnedAway = 0
        for (seed in 1L..400L) {
            val world = yard(seed)
            val plain = PlainSight(world)
            val rng = Rng(seed + 1000)
            fun check(viewer: Body, target: Body) {
                val name = "Yard $seed, ${viewer.id} at ${viewer.pos} to ${target.id} at ${target.pos}"
                val sight = plain.lineOfSight(viewer.pos, viewer.eyes, target.pos, target.eyes)
                assertEquals(sight, lineOfSight(world, viewer.pos, viewer.eyes, target.pos, target.eyes), name)
                // Some enemies look for open ground at height 0.
                assertEquals(plain.lineOfSight(viewer.pos, viewer.eyes, target.pos, 0.0), lineOfSight(world, viewer.pos, viewer.eyes, target.pos, 0.0), name)
                assertEquals(plain.visionRange(viewer, target.pos), visionRange(world, viewer, target.pos), name)
                val penetration = rng.below(5)
                val path = plain.bulletPath(viewer.pos, viewer.eyes, target.pos, target.eyes, penetration)
                assertEquals(path.plain(), bulletPath(world, viewer.pos, viewer.eyes, target.pos, target.eyes, penetration).plain(), name)
                if (sight) clear++
                if (path.stoppedBy != null) pieces++ else if (path.blocked) ground++ else if (path.scale < 1.0) through++

                assertEquals(plain.canSee(viewer, target), canSee(world, viewer, target), name)
                if (viewer !is Foe) return
                // The very edge of the cone, and a few bits to either side of it, on both sides and after whole turns.
                val before = viewer.heading
                val edge = headingOf(target.pos - viewer.pos) + (if (rng.next() < 0.5) 1 else -1) * viewer.kind.cone * PI / 360 + (rng.below(5) - 2) * 2 * PI
                for (hair in listOf(0.0, edge.ulp, -edge.ulp, 1e-13, -1e-13, 1e-7, -1e-7, 0.01, -0.01)) {
                    viewer.heading = edge + hair
                    val sees = plain.canSee(viewer, target)
                    assertEquals(sees, canSee(world, viewer, target), "$name, heading ${viewer.heading}")
                    if (sees) seen++ else if (sight) turnedAway++
                }
                viewer.heading = before
            }
            for (foe in world.foes) {
                check(foe, world.soldier)
                check(world.soldier, foe)
                check(foe, rng.pick(world.foes))
            }
        }
        val counts = listOf(clear, ground, pieces, through, seen, turnedAway)
        assertTrue(counts.all { it > 300 }, "Clear, ground, pieces, through, seen, turned away: $counts")
    }
}
