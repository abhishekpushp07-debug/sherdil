package app.sherdil.rules

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val STAND = 1.6
private const val CROUCH = 1.0
private const val PRONE = 0.3

class SightTest {
    private fun piece(kind: CoverKind, shape: Shape, id: Long = 1) = Cover(id, kind, shape, kind.hp)

    private fun field(vararg cover: Cover, zones: List<Zone> = emptyList()) =
        World(seed = 7, Size(60.0, 120.0), Soldier(0, Vec2(1.0, 1.0), 100.0), nextId = 1000, cover = cover.toList(), zones = zones)

    /** What the first man sees of the second, then the second of the first. */
    private fun bothWays(world: World, a: Vec2, heightA: Double, b: Vec2, heightB: Double) =
        lineOfSight(world, a, heightA, b, heightB) to lineOfSight(world, b, heightB, a, heightA)

    private data class Trace(val stoppedAt: Double?, val scale: Double, val crossed: List<Long>)

    private fun trace(path: BulletPath) = Trace(path.stoppedAt, path.scale, path.crossed.map { it.id })

    /** A strip of ground across the map, from one x to another. */
    private fun strip(left: Double, right: Double, ground: Double) = Zone(Shape.Box(left, 40.0, right - left, 20.0), Surface.GROUND, ground)

    @Test
    fun `Los · heights are as designed`() {
        assertEquals(listOf(1.0, 2.2, 3.0), listOf(CoverHeight.LOW, CoverHeight.HIGH, CoverHeight.WALL).map { it.metres })
        val soldier = Soldier(0, Vec2(1.0, 1.0), 100.0)
        val foe = Foe(1, FoeKind.BANDOOKCHI, Vec2(2.0, 1.0), 100.0, Routine.Stand)
        for ((stance, eyes) in listOf(Stance.STAND to STAND, Stance.CROUCH to CROUCH, Stance.PRONE to PRONE)) {
            for (body in listOf(soldier, foe)) {
                body.stance = stance
                assertEquals(eyes, body.eyes, "$stance")
            }
        }
        // His head is still up while he begins to crouch.
        soldier.stance = Stance.STAND
        soldier.change = StanceChange(Stance.CROUCH, 3)
        assertEquals(STAND, soldier.eyes)
    }

    @Test
    fun `Los · segments cross circles and boxes`() {
        val circle = Shape.Circle(5.0, 4.0, 1.0)
        val box = Shape.Box(4.0, 3.0, 3.0, 2.0)
        val left = Vec2(0.0, 4.0)
        val right = Vec2(10.0, 4.0)
        val centre = Vec2(5.0, 4.0)
        val edge = Vec2(4.0, 4.0)
        for (shape in listOf(circle, box)) {
            assertEquals(0.4, crossing(left, right, shape))
            assertEquals(if (shape == circle) 0.4 else 0.3, checkNotNull(crossing(right, left, shape)), 1e-12)
            assertEquals(3.0 / 8, crossing(Vec2(5.0, 8.0), Vec2(5.0, 0.0), shape))
            // It ends on the edge, or starts on it or inside.
            assertEquals(1.0, crossing(left, edge, shape))
            for (start in listOf(edge, centre)) for (end in listOf(left, start)) assertEquals(0.0, crossing(start, end, shape))
            // Grazing one side counts.
            assertEquals(if (shape == circle) 0.5 else 0.4, crossing(Vec2(0.0, 3.0), Vec2(10.0, 3.0), shape))
            // It stops short, points away, passes beside, or has no length.
            assertNull(crossing(left, Vec2(3.99, 4.0), shape))
            assertNull(crossing(Vec2(3.0, 4.0), left, shape))
            assertNull(crossing(Vec2(0.0, 2.0), Vec2(10.0, 2.0), shape))
            assertNull(crossing(Vec2(3.0, 0.0), Vec2(3.0, 8.0), shape))
            assertNull(crossing(left, left, shape))
        }
        assertEquals(0.4, checkNotNull(crossing(Vec2(0.0, 0.0), Vec2(10.0, 10.0), circle)), 1e-12)
        // This diagonal touches only the corner of the box, and the next one passes just outside it.
        assertEquals(0.5, crossing(Vec2(1.0, 6.0), Vec2(7.0, 0.0), box))
        assertNull(crossing(Vec2(1.0, 5.99), Vec2(7.0, -0.01), box))

        assertNull(crossing(Vec2(0.0, 0.0), Vec2(10.0, 10.0), Shape.Box(5.0001, 2.0, 3.0, 3.0)), "A tenth of a millimetre is a miss")

        // A very long line still tells a graze from a miss.
        fun across(y: Double) = crossing(Vec2(5 - 1e6, y), Vec2(5 + 1e6, y), circle)
        assertNull(across(3 - 1e-8))
        assertEquals(0.5, across(3.0))
        assertTrue(checkNotNull(across(3 + 1e-8)) in 0.499999999..<0.5)
    }

    @Test
    fun `Los · a high boulder hides, a low rock seen over`() {
        val from = Vec2(10.0, 4.0)
        val to = Vec2(20.0, 4.0)
        fun middle(kind: CoverKind) = piece(kind, Shape.Circle(15.0, 4.0, 1.0))
        assertEquals(true to true, bothWays(field(), from, STAND, to, STAND))
        assertEquals(true to true, bothWays(field(middle(CoverKind.ROCK)), from, STAND, to, STAND))
        for (kind in listOf(CoverKind.BOULDER, CoverKind.BRICK_WALL)) {
            assertEquals(false to false, bothWays(field(middle(kind)), from, STAND, to, STAND))
            val top = kind.height.metres
            assertEquals(false to false, bothWays(field(middle(kind)), from, top, to, top), "A line level with the top is blocked")
            assertEquals(true to true, bothWays(field(middle(kind)), from, top + 0.01, to, top + 0.01))
        }
        // The line clears the near face of the third wall and comes down on its far edge.
        for ((x, clear) in listOf(12.0 to true, 13.0 to false, 14.0 to false, 17.0 to false)) {
            val world = field(piece(CoverKind.STONE_WALL_LOW, Shape.Box(x, 3.0, 2.0, 2.0)))
            assertEquals(clear to clear, bothWays(world, from, 1.5, to, 0.5), "Wall at $x")
        }
        // He looks out from his own boulder, but nobody sees in. Walls behind either man do not matter.
        val own = field(
            piece(CoverKind.BOULDER, Shape.Circle(10.0, 4.0, 1.0), id = 1),
            piece(CoverKind.BRICK_WALL, Shape.Box(6.0, 3.0, 2.0, 2.0), id = 2),
            piece(CoverKind.BRICK_WALL, Shape.Box(21.0, 3.0, 2.0, 2.0), id = 3),
        )
        assertEquals(true to false, bothWays(own, from, STAND, to, PRONE))
        // A wall an arm's length away is not his own.
        val close = field(piece(CoverKind.BRICK_WALL, Shape.Box(10.3, 3.0, 1.0, 2.0)))
        assertEquals(false to false, bothWays(close, from, STAND, to, STAND))
    }

    @Test
    fun `Los · crouched behind low cover is unseen`() {
        val target = Vec2(20.0, 14.0)
        val front = Vec2(10.0, 14.0)
        val side = Vec2(20.0, 4.0)
        fun wall(kind: CoverKind) = field(piece(kind, Shape.Box(17.0, 10.0, 2.2, 8.0)))
        val low = wall(CoverKind.STONE_WALL_LOW)
        for (hidden in listOf(CROUCH, PRONE)) {
            assertEquals(false, lineOfSight(low, front, STAND, target, hidden))
            assertEquals(true, lineOfSight(low, side, STAND, target, hidden))
        }
        assertEquals(true, lineOfSight(low, front, STAND, target, STAND))
        assertEquals(true, lineOfSight(low, target, CROUCH, front, STAND), "Cover beside the viewer hides only what lies below his line")
        val high = wall(CoverKind.STONE_WALL_HIGH)
        assertEquals(false, lineOfSight(high, front, STAND, target, STAND))
        assertEquals(true, lineOfSight(high, side, STAND, target, STAND))

        // The shelter reaches a metre and a half behind the cover, and only as high as its top.
        for (gap in listOf(1.5, 1.501)) for (shape in listOf(
            Shape.Box(target.x - gap - 2, 10.0, 2.0, 8.0), Shape.Circle(target.x - gap - 1, target.y, 1.0),
        )) {
            val world = field(piece(CoverKind.ROCK, shape))
            assertEquals(gap > 1.5, lineOfSight(world, front, STAND, target, CROUCH), "$shape")
            assertEquals(true, lineOfSight(world, front, STAND, target, CROUCH + 0.001), "$shape")
        }
        // 16.1 less 14.6 rounds to a hair more than a metre and a half, yet the map says he is sheltered.
        val rounded = field(piece(CoverKind.ROCK, Shape.Box(14.1, 13.0, 0.5, 2.0)))
        assertEquals(false, lineOfSight(rounded, Vec2(11.1, 14.0), STAND, Vec2(16.1, 14.0), CROUCH))
        // A wall that stands in a ditch a metre deep reaches no higher than the ground he crouches on.
        val ditch = Shape.Box(17.5, 13.0, 1.5, 2.0)
        val sunk = field(piece(CoverKind.STONE_WALL_LOW, ditch), zones = listOf(Zone(ditch, Surface.GROUND, -1.0)))
        assertEquals(true, lineOfSight(sunk, front, STAND, target, CROUCH))
        // A high wall shelters a man who stands, from anyone less than three metres above him.
        val above = field(piece(CoverKind.STONE_WALL_HIGH, Shape.Box(18.1, 10.0, 0.5, 8.0)), zones = listOf(Zone(Shape.Circle(15.0, 14.0, 1.0), Surface.GROUND, 2.9)))
        assertEquals(false, lineOfSight(above, Vec2(15.0, 14.0), STAND, target, STAND))
        // This wall is 1.2 metres west of him but 2 metres away along the diagonal line.
        val slanted = field(piece(CoverKind.STONE_WALL_LOW, Shape.Box(17.0, 10.0, 1.8, 8.0)))
        assertEquals(true, lineOfSight(slanted, Vec2(14.0, 6.0), STAND, target, CROUCH))
    }

    @Test
    fun `Los · height lets the viewer see over`() {
        val from = Vec2(10.0, 10.0)
        val to = Vec2(30.0, 10.0)
        val shape = Shape.Box(19.0, 8.0, 2.0, 4.0)
        val wall = piece(CoverKind.STONE_WALL_LOW, shape)
        fun hill(x: Double, ground: Double) = Zone(Shape.Circle(x, 10.0, 0.5), Surface.GRASS, ground)
        fun seen(vararg zones: Zone, eye: Double = STAND, target: Double = PRONE) =
            lineOfSight(field(wall, zones = zones.toList()), from, eye, to, target)

        assertEquals(false, seen())
        assertEquals(true, seen(hill(from.x, 6.0)))
        assertEquals(true, seen(hill(to.x, 6.0)))
        assertEquals(false, seen(hill(from.x, 6.0), hill(to.x, 6.0), Zone(shape, Surface.GROUND, 6.0)))
        assertEquals(true, seen(target = STAND))
        assertEquals(false, seen(Zone(shape, Surface.GROUND, 6.0), target = STAND), "The wall stands on the hill too")
        for (face in listOf(19.0, 21.0)) assertEquals(false, seen(hill(face, 6.0), target = STAND), "Only the face at $face is raised")

        assertEquals(false, seen(hill(from.x, -2.0), target = STAND), "He looks out of a pit")
        assertEquals(false, seen(Zone(Shape.Box(5.0, 5.0, 30.0, 10.0), Surface.GROUND, -2.0)), "Level ground is level at any height")

        // From three metres up he looks down behind the wall that shelters a crouched man.
        val close = piece(CoverKind.STONE_WALL_LOW, Shape.Box(27.0, 8.0, 2.0, 4.0))
        for ((above, low) in listOf(2.99 to 4.0, 3.0 to 4.0, 3.0 to 1.1)) {
            val world = field(close, zones = listOf(hill(from.x, low + above), hill(to.x, low), hill(29.0, low)))
            assertEquals(above == 3.0, lineOfSight(world, from, STAND, to, CROUCH), "$above metres above $low")
        }
    }

    @Test
    fun `Los · stone and sandbags stop every round`() {
        val from = Vec2(10.0, 10.0)
        val to = Vec2(20.0, 10.0)
        fun wall(kind: CoverKind, x: Double, id: Long) = piece(kind, Shape.Box(x, 9.0, 1.0, 2.0), id)
        val classes = (Weapon.entries.map { it.penetration } + 4).toSet()
        assertEquals((0..4).toSet(), classes)
        val solid = CoverKind.entries.filter { it.material == CoverMaterial.STONE || it.material == CoverMaterial.SANDBAG }
        assertEquals(6, solid.size)
        for (kind in solid) for (penetration in classes) {
            val top = kind.height.metres
            val world = field(wall(kind, 15.0, 8))
            val stopped = bulletPath(world, from, top, to, top, penetration)
            assertEquals(Trace(0.5, 0.0, listOf(8)), trace(stopped), "Class $penetration against $kind")
            assertEquals(Trace(null, 1.0, emptyList()), trace(bulletPath(world, from, top + 0.1, to, top + 0.1, penetration)))
        }

        // It stops at the first solid piece it meets, whatever order they were built in.
        val row = field(
            wall(CoverKind.BRICK_WALL, 18.0, 5), wall(CoverKind.SANDBAG_WALL, 15.0, 9),
            wall(CoverKind.CRATE, 12.0, 7), wall(CoverKind.BRICK_WALL, 15.0, 4),
        )
        assertEquals(Trace(0.5, 0.0, listOf(7, 4)), trace(bulletPath(row, from, 1.0, to, 1.0, 4)))
        // A share met from the east is what is left of the share from the west.
        assertEquals(Trace(1 - 0.9, 0.0, listOf(5)), trace(bulletPath(row, to, 1.0, from, 1.0, 4)))

        // Sandbags that shelter a crouched man stop the round too, until the shooter is high enough.
        for ((ground, blocked) in listOf(0.0 to true, 3.0 to false)) {
            val world = field(wall(CoverKind.SANDBAG_WALL, 18.0, 1), zones = listOf(Zone(Shape.Circle(10.0, 10.0, 1.0), Surface.GROUND, ground)))
            assertEquals(blocked, bulletPath(world, from, STAND, to, CROUCH, 4).blocked)
        }
    }

    @Test
    fun `Los · wood halves a round, thin wall needs class two`() {
        val from = Vec2(10.0, 10.0)
        val to = Vec2(30.0, 10.0)
        fun wall(kind: CoverKind, x: Double, id: Long) = piece(kind, Shape.Box(x, 9.0, 1.0, 2.0), id)
        val crate = wall(CoverKind.CRATE, 12.0, 8)
        val hut = wall(CoverKind.HUT_WALL, 16.0, 4)
        val brick = wall(CoverKind.BRICK_WALL, 20.0, 3)
        val farCrate = piece(CoverKind.CRATE, Shape.Circle(24.0, 10.0, 1.0), id = 2)
        fun shot(penetration: Int, vararg cover: Cover) = trace(bulletPath(field(*cover), from, 1.0, to, 1.0, penetration))

        assertEquals(Trace(null, 0.5, listOf(8)), shot(1, crate))
        assertEquals(Trace(0.1, 0.0, listOf(8)), shot(0, crate))
        assertEquals(Trace(0.3, 0.0, listOf(4)), shot(1, hut))
        assertEquals(Trace(null, 0.5, listOf(4)), shot(2, hut))
        // Every piece halves what is left, in the order the round meets them.
        assertEquals(Trace(null, 0.25, listOf(8, 2)), shot(1, farCrate, crate))
        assertEquals(Trace(null, 0.125, listOf(8, 4, 2)), shot(3, farCrate, hut, crate))
        // The near crate lets it by, then the first piece that is too strong ends it.
        assertEquals(Trace(0.3, 0.0, listOf(8, 4)), shot(1, farCrate, brick, hut, crate))
        assertEquals(Trace(0.5, 0.0, listOf(8, 4, 3)), shot(2, farCrate, brick, hut, crate))
        // The near face decides, however far the piece runs to the side.
        val fence = piece(CoverKind.CRATE, Shape.Box(12.0, 9.0, 1.0, 40.0), id = 8)
        assertEquals(Trace(0.3, 0.0, listOf(8, 4)), shot(1, fence, hut))
        val back = bulletPath(field(crate, hut, brick, farCrate), to, 1.0, from, 1.0, 2)
        assertEquals(listOf(2L, 3L), back.crossed.map { it.id })
    }

    @Test
    fun `Los · grid and brute force agree`() {
        val rng = Rng(7)
        val cover = (1L..150L).map { id ->
            val x = rng.between(3.0, 57.0)
            val y = rng.between(3.0, 117.0)
            if (id % 2 == 0L) piece(CoverKind.HUT_WALL, Shape.Box(x, y, rng.between(0.5, 3.0), rng.between(0.5, 3.0)), id)
            else piece(CoverKind.CRATE, Shape.Circle(x, y, rng.between(0.5, 2.0)), id)
        }
        val world = field(*cover.toTypedArray())
        fun clearRays(): Int {
            val rays = Rng(19)
            fun point() = Vec2(rays.between(0.0, 60.0), rays.between(0.0, 120.0))
            return (1..2000).count { ray ->
                val from = point()
                val to = point()
                val eye = rays.between(0.3, 2.5)
                val target = rays.between(0.3, 2.5)
                val clear = lineOfSight(world, from, eye, to, target)
                assertEquals(lineOfSightByHand(world, from, eye, to, target), clear, "Ray $ray")
                clear
            }
        }
        val before = clearRays()
        assertTrue(before in 200..1800, "$before clear rays prove little")
        for (piece in world.cover.take(10)) damageCover(world, piece.id, piece.hp)
        assertEquals(140, world.cover.size)
        assertTrue(clearRays() > before)

        // The grid follows every change, even one that leaves as many pieces as before.
        val from = Vec2(10.0, 10.0)
        val to = Vec2(20.0, 10.0)
        fun closed(world: World) = !lineOfSight(world, from, CROUCH, to, CROUCH)
        fun crate(y: Double) = Shape.Box(14.0, y, 1.0, 2.0)
        val yard = field(piece(CoverKind.CRATE, crate(9.0), id = 1), piece(CoverKind.CRATE, crate(60.0), id = 2))
        assertEquals(true, closed(yard))
        damageCover(yard, 1, 120.0)
        assertEquals(false, closed(yard))
        val again = yard.addCover(CoverKind.CRATE, crate(9.0))
        assertEquals(true, closed(yard))
        yard.removeCover(again)
        yard.addCover(CoverKind.CRATE, crate(30.0))
        assertEquals(false, closed(yard))
        assertEquals(false, lineOfSight(yard, Vec2(10.0, 31.0), CROUCH, Vec2(20.0, 31.0), CROUCH))
        // A round piece belongs to every cell it reaches into, not only the one with its centre.
        val round = field(piece(CoverKind.BRICK_WALL, Shape.Circle(9.0, 5.0, 2.0)))
        assertEquals(false to false, bothWays(round, Vec2(10.5, 1.0), STAND, Vec2(10.5, 9.0), STAND))

        // A long wall lies in several cells, but a round goes through it once.
        val long = field(piece(CoverKind.CRATE, Shape.Box(10.0, 8.0, 30.0, 2.0)))
        assertEquals(Trace(null, 0.5, listOf(1)), trace(bulletPath(long, Vec2(1.0, 9.0), 1.0, Vec2(55.0, 9.0), 1.0, 1)))
        // Each of these lines leaves a column so close to a corner that rounding once put it in the wrong row.
        for ((shape, from, to) in listOf(
            Triple(Shape.Box(20.0, 10.0, 0.5, 0.6), Vec2(26.9, 4.7), Vec2(6.199999999999999, 20.6)),
            Triple(Shape.Box(10.0, 10.0, 1.0, 0.5), Vec2(8.8, 21.8), Vec2(10.6, 4.1)),
            Triple(Shape.Box(10.0, 10.0, 0.3, 0.2), Vec2(1.6, 18.4), Vec2(16.3, 3.7)),
        )) {
            val corner = field(piece(CoverKind.BRICK_WALL, shape))
            val byHand = lineOfSightByHand(corner, from, STAND, to, STAND) to lineOfSightByHand(corner, to, STAND, from, STAND)
            assertTrue(byHand != true to true, "$shape is not in the way, so it proves nothing")
            assertEquals(byHand, bothWays(corner, from, STAND, to, STAND), "$shape")
        }
        // The grid saves work only if it leaves out what is far from the line.
        val far = field(piece(CoverKind.BRICK_WALL, Shape.Circle(4.0, 46.0, 1.0)))
        assertEquals(emptyList(), far.grid.along(Vec2(1.0, 1.0), Vec2(55.0, 55.0)))
    }

    @Test
    fun `Los · a corner clips the same line both ways`() {
        val rng = Rng(26)
        fun size() = (1 + rng.below(20)) * 0.1
        var graze = 0
        var hits = 0
        fun check(shape: Shape, from: Vec2, to: Vec2) {
            val wall = field(piece(CoverKind.BRICK_WALL, shape))
            val ways = bothWays(wall, from, STAND, to, STAND)
            assertEquals(ways.first, ways.second, "$from to $to past $shape")
            assertEquals(ways.first, lineOfSightByHand(wall, from, STAND, to, STAND), "$from to $to past $shape by hand")
            assertEquals(!ways.first, bulletPath(wall, from, STAND, to, STAND, 4).blocked)
            assertEquals(!ways.first, bulletPath(wall, to, STAND, from, STAND, 4).blocked)
            if (!ways.first) hits++
        }
        repeat(4000) {
            val box = Shape.Box(10.0 * (1 + rng.below(4)), 10.0 * (1 + rng.below(4)), size(), size())
            val corner = Vec2(if (rng.below(2) == 0) box.x else box.x + box.w, if (rng.below(2) == 0) box.y else box.y + box.h)
            val step = Vec2(1.0 + rng.below(9), rng.below(19) - 9.0)
            fun neat(value: Double) = StrictMath.rint(value * 10) / 10
            // Every third line meets the corner. The others pass a hair to one side of it.
            val aside = (rng.below(3) - 1) * 0.01
            val from = Vec2(neat(corner.x - step.x), neat(corner.y - step.y) + aside)
            val to = Vec2(neat(corner.x + step.x), neat(corner.y + step.y) + aside)
            if (from in box || to in box) return@repeat
            check(box, from, to)
            if (aside == 0.0) assertEquals(false, lineOfSight(field(piece(CoverKind.BRICK_WALL, box)), from, STAND, to, STAND), "$from to $to past $box")
            graze++
        }
        assertTrue(graze > 3000 && hits in 1000..graze - 500, "$hits of $graze lines were blocked")

        // Each of these touches one corner. Rounding once let the soldier see his foe while the foe could not see him.
        for ((shape, from, to) in listOf(
            Triple(Shape.Box(3.0, 2.6, 0.2, 10.0), Vec2(0.2, 1.6), Vec2(15.2, 6.6)),
            Triple(Shape.Box(0.1, 3.0, 5.0, 0.3), Vec2(3.1, 5.3), Vec2(6.1, 2.3)),
            Triple(Shape.Box(20.0, 10.0, 0.5, 0.6), Vec2(26.9, 4.7), Vec2(6.199999999999999, 20.6)),
        )) {
            check(shape, from, to)
            assertEquals(false, lineOfSight(field(piece(CoverKind.BRICK_WALL, shape)), from, STAND, to, STAND), "A touched corner of $shape blocks")
            // Lift the line until it just clears, then look at every number round that height.
            fun lifted(by: Double) = Vec2(from.x, from.y + by) to Vec2(to.x, to.y + by)
            fun blocks(by: Double) = lifted(by).let { (a, b) -> crossing(a, b, shape) != null }
            var clear = listOf(-0.01, 0.01).first { !blocks(it) }
            var blocked = 0.0
            repeat(60) { ((clear + blocked) / 2).let { if (blocks(it)) blocked = it else clear = it } }
            for (hair in -300..300) lifted(clear + hair * 1e-16).let { (a, b) -> check(shape, a, b) }
        }
        // A low rock that is only grazed hides the prone man and his watcher from each other, or neither.
        val rock = field(piece(CoverKind.ROCK, Shape.Circle(39.24166843033705, 31.508233191381176, 1.1)))
        assertEquals(false to false, bothWays(rock, Vec2(31.5, 39.0), STAND, Vec2(45.3, 22.6), PRONE))
        var stopped = 0
        repeat(4000) {
            val from = Vec2(rng.between(5.0, 55.0), rng.between(5.0, 55.0))
            val heading = rng.between(0.0, 2 * PI)
            val to = from + forward(heading) * rng.between(12.0, 30.0)
            // The rock touches the line from one side, well away from both men. Some lie a hair nearer or farther.
            val radius = 0.5 + rng.below(20) * 0.1
            val hair = (rng.below(5) - 2) * 1e-15
            val middle = between(from, to, rng.between(0.4, 0.6)) + forward(heading + PI / 2) * (radius + hair)
            val world = field(piece(CoverKind.ROCK, Shape.Circle(middle.x, middle.y, radius)))
            val ways = bothWays(world, from, STAND, to, PRONE)
            assertEquals(ways.first, ways.second, "$from to $to past ${world.cover[0].shape}")
            val rounds = bulletPath(world, from, STAND, to, PRONE, 4) to bulletPath(world, to, PRONE, from, STAND, 4)
            assertEquals(!ways.first to !ways.first, rounds.first.blocked to rounds.second.blocked)
            if (!ways.first) {
                stopped++
                assertEquals(1.0, checkNotNull(rounds.first.stoppedAt) + checkNotNull(rounds.second.stoppedAt), 1e-6, "Both stop where they touch")
            }
        }
        assertTrue(stopped in 300..3700, "$stopped of 4000 grazes stopped the line")

        // Two walls that meet at a corner leave no gap to look through.
        val joined = field(
            piece(CoverKind.BRICK_WALL, Shape.Box(10.1, 10.1, 0.3, 0.7), id = 1), piece(CoverKind.BRICK_WALL, Shape.Box(10.4, 10.8, 5.0, 5.0), id = 2),
        )
        for (run in 1..9) assertEquals(false to false, bothWays(joined, Vec2(10.4 - run, 11.8), STAND, Vec2(10.4 + run, 9.8), STAND), "$run")
    }

    @Test
    fun `Los · a ridge hides what lies below its lip`() {
        fun at(x: Double) = Vec2(x, 50.0)
        /** Sight and a heavy round must agree both ways, whether the ground or a wall is in the way. */
        fun seen(world: World, from: Double, eye: Double, to: Double, target: Double): Boolean {
            val ways = bothWays(world, at(from), eye, at(to), target)
            val rounds = !bulletPath(world, at(from), eye, at(to), target, 4).blocked to !bulletPath(world, at(to), target, at(from), eye, 4).blocked
            assertEquals(ways.first to ways.first, ways, "Sight from $from to $to")
            assertEquals(ways, rounds, "Rounds from $from to $to")
            return ways.first
        }

        // A man on a plateau looks over a ridge at open ground. One metre of height opens the far place and not the near one.
        fun ridge(plateau: Double) = field(zones = listOf(strip(0.0, 20.0, plateau), strip(40.0, 60.0, 6.0)))
        assertEquals(listOf(false, false), listOf(90.0, 65.0).map { seen(ridge(11.0), 10.0, STAND, it, STAND) })
        assertEquals(listOf(true, false), listOf(90.0, 65.0).map { seen(ridge(12.0), 10.0, STAND, it, STAND) })
        assertEquals(false, seen(ridge(12.0), 10.0, STAND, 90.0, CROUCH))
        // A steep shot digs into the plateau before its lip. A level one stops in the face of the ridge.
        assertEquals(STAND / 12, checkNotNull(bulletPath(ridge(12.0), at(10.0), STAND, at(65.0), STAND, 3).stoppedAt), 1e-9)
        val face = bulletPath(ridge(0.0), at(10.0), STAND, at(90.0), STAND, 3)
        assertEquals(Trace(0.375, 0.0, emptyList()), trace(face))
        assertNull(face.stoppedBy)

        // A ridge narrower than a stride, a dip that hides a prone man, and level ground that lies high.
        assertEquals(false, seen(field(zones = listOf(strip(50.0, 50.2, 2.0))), 10.0, STAND, 90.0, STAND))
        assertEquals(true, seen(field(zones = listOf(strip(50.0, 50.2, 1.5))), 10.0, STAND, 90.0, STAND))
        val dip = field(zones = listOf(strip(40.0, 60.0, -2.0)))
        assertEquals(true, seen(dip, 10.0, STAND, 90.0, STAND))
        assertEquals(false, seen(dip, 10.0, STAND, 50.0, PRONE))
        assertEquals(true, seen(dip, 45.0, STAND, 55.0, PRONE))
        val high = field(piece(CoverKind.STONE_WALL_LOW, Shape.Box(50.0, 45.0, 1.0, 10.0)), zones = listOf(strip(0.0, 100.0, 5.0)))
        assertEquals(listOf(true, false), listOf(STAND, PRONE).map { seen(high, 10.0, STAND, 90.0, it) })

        // A thing that lies on the ground is seen and hit there, whether or not the map has a hill elsewhere.
        val faraway = Zone(Shape.Box(0.0, 0.0, 5.0, 5.0), Surface.GROUND, 6.0)
        for (world in listOf(field(), field(zones = listOf(faraway)), field(zones = listOf(strip(0.0, 100.0, 5.0))))) {
            for ((eye, target) in listOf(STAND to 0.0, 0.0 to STAND, 0.0 to 0.0)) assertEquals(true, seen(world, 10.0, eye, 90.0, target), "$eye to $target")
        }

        // The first zone that holds a place gives its height, so a cutting listed first opens the hill.
        val hill = strip(40.0, 60.0, 6.0)
        val cutting = strip(35.0, 65.0, 0.0)
        assertEquals(true, seen(field(zones = listOf(cutting, hill)), 10.0, STAND, 90.0, STAND))
        assertEquals(false, seen(field(zones = listOf(hill, cutting)), 10.0, STAND, 90.0, STAND))
        assertEquals(false, seen(field(zones = listOf(strip(40.0, 59.0, 0.0), hill)), 10.0, STAND, 90.0, STAND), "A metre of the hill is left")
    }

    @Test
    fun `Los · a man leans over the ledge he stands on`() {
        val standing = 1.6
        // A roof 3 m up that ends 0.5 m before him. The other man stands below.
        fun roof(edge: Double = 20.5, vararg more: Zone) = field(zones = listOf(*more, strip(10.0, edge, 3.0)))
        fun at(x: Double) = Vec2(x, 50.0)
        for (height in Stance.entries.map { it.row.eyes }) for (below in listOf(20.8, 21.5, 24.0, 50.0)) {
            assertEquals(true to true, bothWays(roof(), at(20.0), height, at(below), standing), "$height up, a man at $below")
            assertEquals(null, trace(bulletPath(roof(), at(20.0), height, at(below), standing, penetration = 0)).stoppedAt)
        }
        // From further back the roof hides whoever stands under its edge, and his own reach does not help the lower man.
        assertEquals(false to false, bothWays(roof(), at(18.0), standing, at(21.0), standing))
        assertEquals(true to true, bothWays(roof(edge = 20.999), at(20.0), 0.3, at(22.0), standing))
        assertEquals(false to false, bothWays(roof(edge = 21.01), at(20.0), 0.3, at(22.0), standing))
        // Within his reach a rise above his feet still stops the line, but one no higher than his feet does not.
        assertEquals(false to false, bothWays(roof(20.5, strip(20.6, 20.7, 3.5)), at(20.0), 0.3, at(22.0), 0.3))
        assertEquals(true to true, bothWays(roof(20.5, strip(20.6, 20.7, 3.0)), at(20.0), 0.3, at(22.0), 0.3))
        // From a high roof he looks over a kerb at its edge.
        assertEquals(true to true, bothWays(field(zones = listOf(strip(20.1, 20.2, 3.8), strip(10.0, 20.9, 3.0))), at(20.0), standing, at(21.1), standing))
        // Two men exactly a metre apart at the rim of a pit both see each other, though rounding leaves a hair beyond his reach.
        val rim = field(zones = listOf(Zone(Shape.Box(20.9, 20.6, 5.0, 1.0), Surface.GROUND, -3.0)))
        assertEquals(true to true, bothWays(rim, Vec2(21.5, 20.3), CROUCH, Vec2(20.9, 21.1), PRONE))
        // Two men on the same level get no such help, and neither does a ridge beyond his reach.
        assertEquals(false to false, bothWays(field(zones = listOf(strip(20.3, 20.7, 2.0))), at(20.0), standing, at(21.0), standing))
        assertEquals(false to false, bothWays(roof(20.5, strip(22.0, 22.5, 3.0)), at(20.0), standing, at(23.0), standing))
    }

    @Test
    fun `Los · cover follows the ground under all of it`() {
        fun at(x: Double) = Vec2(x, 50.0)
        // Neither face of these sandbags stands on the hump between them.
        val sandbags = piece(CoverKind.SANDBAG_WALL, Shape.Box(45.0, 49.0, 10.0, 2.0))
        val hump = field(sandbags, zones = listOf(strip(49.0, 51.0, 5.0)))
        val bare = field(zones = listOf(strip(49.0, 51.0, 5.0)))
        assertEquals(false to false, bothWays(hump, at(10.0), STAND, at(90.0), STAND))
        assertEquals(true to true, bothWays(bare, at(10.0), 5.5, at(90.0), 5.5))
        assertEquals(false to false, bothWays(hump, at(10.0), 5.5, at(90.0), 5.5), "The line clears the hump but not the sandbags on it")
        assertEquals(true to true, bothWays(hump, at(10.0), 6.1, at(90.0), 6.1))
        val stopped = bulletPath(hump, at(10.0), 5.5, at(90.0), 5.5, 3)
        assertEquals(sandbags.id, stopped.stoppedBy?.id)
        assertEquals(39.0 / 80, checkNotNull(stopped.stoppedAt), 1e-9)

        // A wall that ends where a cliff begins does not grow as high as the cliff.
        val cliff = field(piece(CoverKind.STONE_WALL_LOW, Shape.Box(48.0, 45.0, 2.0, 10.0)), zones = listOf(strip(50.0, 60.0, 5.0)))
        assertEquals(true to true, bothWays(cliff, at(10.0), 5.5, at(90.0), 5.5))

        // The same holds when rounding parts the two edges: 1.1 and 2.2 come to a hair more than 3.3.
        val sunk = field(piece(CoverKind.BRICK_WALL, Shape.Box(1.1, 45.0, 2.2, 10.0)), zones = listOf(strip(1.0, 1.0 + 2.3, -2.0)))
        assertEquals(true to true, bothWays(sunk, at(0.2), STAND, at(5.0), STAND))
        // Nor does it shelter a man who crouches on that cliff, or beside the pit it stands in.
        val foot = field(piece(CoverKind.STONE_WALL_LOW, Shape.Box(48.0, 45.0, 2.0, 10.0)), zones = listOf(strip(0.0, 20.0, 5.0), strip(50.0, 60.0, 5.0)))
        assertEquals(true, lineOfSight(foot, at(10.0), STAND, at(51.0), CROUCH))
        val pit = field(piece(CoverKind.STONE_WALL_LOW, Shape.Box(48.0, 45.0, 1.5, 10.0)), zones = listOf(strip(47.0, 49.8, -1.0)))
        assertEquals(true, lineOfSight(pit, at(30.0), STAND, at(50.5), CROUCH))
        // A round meant for a man behind sandbags hits their near face.
        val sheltered = field(piece(CoverKind.SANDBAG_WALL, Shape.Box(17.0, 45.0, 2.0, 10.0)))
        assertEquals(0.7, checkNotNull(bulletPath(sheltered, at(10.0), STAND, at(20.0), CROUCH, 3).stoppedAt), 1e-9)

        // A round that comes down on a deep piece stops where it lands, not at the near face.
        val deep = field(piece(CoverKind.SANDBAG_WALL, Shape.Box(20.0, 40.0, 20.0, 20.0)))
        val landed = bulletPath(deep, at(10.0), STAND, at(45.0), PRONE, 3)
        assertEquals(26.1538, 10 + 35 * checkNotNull(landed.stoppedAt), 1e-4)
        // Wood behind the place where the ground stops a round is never reached, and wood before it is.
        val crates = field(
            piece(CoverKind.CRATE, Shape.Box(30.0, 45.0, 1.0, 10.0), id = 1), piece(CoverKind.CRATE, Shape.Box(70.0, 45.0, 1.0, 10.0), id = 2),
            zones = listOf(strip(50.0, 60.0, 6.0)),
        )
        val path = bulletPath(crates, at(10.0), CROUCH, at(90.0), CROUCH, 3)
        assertEquals(Trace(0.5, 0.0, listOf(1)), trace(path))
        assertNull(path.stoppedBy)
    }

    @Test
    fun `Los · a sloping mountain hides the far side`() {
        // Any terrain works without a line test of its own. This one rises to six metres at 50 and falls again.
        fun shaped(vararg cover: Cover, rise: (Double) -> Double) = World(
            seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(1.0, 1.0), 100.0), nextId = 9, cover = cover.toList(),
            terrain = object : Terrain {
                override fun height(at: Vec2) = rise(at.x)
                override fun surface(at: Vec2) = Surface.GROUND
            },
        )
        fun at(x: Double) = Vec2(x, 50.0)
        val world = shaped { maxOf(0.0, 6 - StrictMath.abs(it - 50) / 5) }
        assertEquals(false to false, bothWays(world, at(10.0), STAND, at(90.0), STAND))
        assertEquals(true to true, bothWays(world, at(10.0), STAND, at(48.0), STAND))
        assertEquals(true to true, bothWays(world, at(50.0), STAND, at(90.0), STAND))
        val stop = 10 + 80 * checkNotNull(bulletPath(world, at(10.0), STAND, at(90.0), STAND, 3).stoppedAt)
        assertEquals(28.0, stop, 0.5)
        // A crest a metre wide at its foot is not stepped over.
        assertEquals(false to false, bothWays(shaped { maxOf(0.0, 3 - 6 * StrictMath.abs(it - 49.5)) }, at(10.0), STAND, at(90.0), STAND))

        // Cover rises with the slope under it, and counts only where it stands.
        val boulder = piece(CoverKind.BOULDER, Shape.Box(50.0, 45.0, 1.0, 10.0))
        assertEquals(true to true, bothWays(shaped { it / 10 }, at(30.0), STAND, at(70.0), STAND))
        assertEquals(false to false, bothWays(shaped(boulder) { it / 10 }, at(30.0), STAND, at(70.0), STAND))
        val low = piece(CoverKind.STONE_WALL_LOW, Shape.Box(50.0, 45.0, 1.0, 10.0))
        assertEquals(true to true, bothWays(shaped(low) { 0.001 }, at(30.0), STAND, at(70.0), 0.9))
    }

    @Test
    fun `Los · one panel moved opens one gap and closes the other`() {
        val shapes = List(5) { Shape.Box(20.0, 10.0 * it + 8.0, 1.0, 4.0) }
        val world = field(*shapes.mapIndexed { index, shape -> piece(CoverKind.HUT_WALL, shape, id = index + 1L) }.toTypedArray())
        val gate = Shape.Box(20.0, 58.0, 1.0, 4.0)
        fun open(world: World) = (shapes + gate).map { panel ->
            val west = Vec2(12.0, panel.y + 2)
            val east = Vec2(29.0, panel.y + 2)
            val ways = bothWays(world, west, STAND, east, STAND)
            assertEquals(ways.first, ways.second)
            assertEquals(!ways.first, bulletPath(world, west, STAND, east, STAND, 1).blocked, "The eye and a light round share the gap at ${panel.y}")
            ways.first
        }
        // This look files the old panels, so a stale answer would show.
        assertEquals(listOf(false, false, false, false, false, true), open(world))
        val before = world.copy()
        world.removeCover(3)
        world.addCover(CoverKind.HUT_WALL, gate)
        assertEquals(5, world.cover.size)
        assertEquals(listOf(false, false, true, false, false, false), open(world))
        assertEquals(listOf(false, false, false, false, false, true), open(before), "The copy keeps its own panels")
    }

    @Test
    fun `Los · a panel that is gone stays gone`() {
        val from = Vec2(12.0, 10.0)
        val to = Vec2(29.0, 10.0)
        fun crate(x: Double) = Shape.Box(x, 8.0, 1.0, 4.0)
        val world = field(piece(CoverKind.CRATE, crate(15.0), id = 1), piece(CoverKind.CRATE, crate(25.0), id = 2))
        fun met(world: World) = bulletPath(world, from, CROUCH, to, CROUCH, 1).crossed.map { it.id }
        assertEquals(listOf(1L, 2L), met(world))

        damageCover(world, 1, 120.0)
        assertEquals(listOf(2L), met(world))
        val copy = world.copy()
        // A rock far away comes and goes, and each time the grid sorts every piece again.
        val rock = world.addCover(CoverKind.ROCK, Shape.Circle(50.0, 100.0, 1.0))
        assertEquals(listOf(2L), met(world))
        world.removeCover(rock)
        assertEquals(listOf(2L), met(world))

        damageCover(world, 2, 120.0)
        repeat(2) { Rules.BASE.step(world, Input()) }
        assertEquals(emptyList(), world.cover)
        assertEquals(true to true, bothWays(world, from, CROUCH, to, CROUCH))
        assertEquals(listOf(2L), met(copy), "The copy still has the panel it was made with")
        assertEquals(120.0, copy.cover[0].hp)
        // A new panel in the old place is another piece.
        val fresh = world.addCover(CoverKind.CRATE, crate(15.0))
        assertEquals(listOf(fresh), met(world))
        assertTrue(fresh > 2)
    }

    @Test
    fun `Fire · a round into a hillside strikes the ground, not the crate before it`() {
        val shooter = Vec2(10.0, 50.0)
        val crate = piece(CoverKind.CRATE, Shape.Box(20.0, 49.0, 1.0, 2.0))
        for (cover in listOf(emptyArray(), arrayOf(crate))) {
            val world = field(*cover, zones = listOf(strip(30.0, 40.0, 6.0)))
            world.soldier.pos = shooter
            // Low enough to pass through the crate.
            world.soldier.stance = Stance.PRONE
            val foe = world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 50.0)))!!
            foe.stance = Stance.PRONE
            shootAt(world, world.soldier, Weapon.INSAS, foe, chance = 1.0)
            val impact = world.events.filterIsInstance<Event.Impact>().single()
            assertEquals(30.0, impact.at.x, 1e-9)
            assertEquals(null, impact.material)
            assertEquals(FoeKind.BANDOOKCHI.hp, foe.hp)
        }
    }
}
