package app.sherdil.game.bake

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NightPostsTest {
    private data class Corner(
        val x: Double, val y: Double, val z: Double, val r: Int, val g: Int, val b: Int, val u: Int,
    ) {
        val finish get() = (u + 3277) / 6554
    }

    private fun Geometry.triangles(): List<List<Corner>> {
        val data = ByteBuffer.wrap(encode()).order(ByteOrder.LITTLE_ENDIAN)
        val count = data.int
        val indices = data.int
        val points = List(count) {
            val x = data.float.toDouble()
            val y = data.float.toDouble()
            val z = data.float.toDouble()
            val rgb = data.int
            val u = data.int and 65535
            Corner(x, y - nightLevel(z), z, rgb and 255, rgb shr 8 and 255, rgb shr 16 and 255, u)
        }
        return List(indices / 3) { List(3) { points[data.short.toInt() and 65535] } }
    }

    @Test fun signalSlateHasOneLowLandingAndThreeStaggeredCourses() {
        val world = chowki7().withArmouryDoor().start(7L)
        val floor = nightPosts(world).getValue(-1L).triangles()
        val tops = floor.filter { face ->
            face.all { it.finish == 3 && it.x in 81.34..82.56 && it.z in 91.09..92.78 && it.y > .0 }
        }
        assertEquals("Eight bevelled flags", 8 * 6, tops.size)
        val points = tops.flatten()
        assertTrue("Slate is flush below the worn sill", points.all { it.y in 0.0079..0.0161 })
        val landing = points.filter { it.z > 92.46 }
        assertTrue("One full-width landing", landing.maxOf { it.x } - landing.minOf { it.x } > 1.04)
        val area = tops.sumOf { (a, b, c) ->
            ((b.x - a.x) * (c.z - a.z) - (b.z - a.z) * (c.x - a.x)) / -2
        }
        assertTrue("Stone covers the landing, leaving narrow earth joints", area in 1.45..1.70)
    }

    @Test fun perimeterStoneContinuesAroundBothEndsAndDownToTheSoil() {
        val world = chowki7().withArmouryDoor().start(7L)
        val posts = nightPosts(world)
        for (wall in world.cover.filter { it.kind == CoverKind.STONE_WALL_HIGH }) {
            val shape = wall.shape as Shape.Box
            val faces = posts.getValue(wall.id).triangles()
            // Long faces carry a 12 mm facing. The two short ends expose the core.
            for (alongX in listOf(true, false)) {
                val start = if (alongX) shape.x else shape.y
                val span = if (alongX) shape.w else shape.h
                val facing = if (span < maxOf(shape.w, shape.h)) .012 else .0
                for (edge in listOf(start - facing, start + span + facing)) {
                    val side = faces.filter { face ->
                        face.all { kotlin.math.abs((if (alongX) it.x else it.z) - edge) < .00002 } &&
                            face.minOf { it.y } < .0 && face.maxOf { it.y } > 2.0
                    }
                    assertTrue("Full-height stone on ${wall.id} at $edge", side.size >= 2 &&
                        side.flatten().all { it.finish == 3 })
                }
            }
        }
    }

    @Test fun eachStoneWallHasOneExposedCapAboveTheMasonry() {
        val world = chowki7().withArmouryDoor().start(7L)
        val posts = nightPosts(world)
        val walls = world.cover.filter { it.kind == CoverKind.STONE_WALL_HIGH }
        assertEquals(setOf(204L, 205L, 210L, 216L), walls.map { it.id }.toSet())
        for (wall in walls) {
            val shape = wall.shape as Shape.Box
            val height = wall.kind.height.metres
            val faces = posts.getValue(wall.id).triangles()
            val crest = faces.filter { face -> face.all { kotlin.math.abs(it.y - height) < .00001 } }
            val stone = faces.filter { face -> face.all { it.finish == 3 } }
            assertEquals("Masonry meets the coping on ${wall.id}", height - .14,
                stone.flatten().maxOf { it.y }, .00001)
            // Project each section onto the map to remove the slope. A second
            // coplanar face would have the right silhouette but count twice.
            val area = crest.sumOf { (a, b, c) ->
                kotlin.math.abs((b.x - a.x) * (c.z - a.z) - (b.z - a.z) * (c.x - a.x)) / 2
            }
            val length = maxOf(shape.w, shape.h)
            val width = minOf(shape.w, shape.h) + .05
            val across = crest.flatten().map { if (shape.w > shape.h) it.z else it.x }
            assertEquals("Keep both 25 mm overhangs on ${wall.id}", width, across.max() - across.min(), .00002)
            assertEquals("Exactly one top surface on ${wall.id}", length * width, area, .0001)
        }
    }

    @Test fun zincCoversThePressedTankAndPitchedCrownOnly() {
        val world = chowki7().withArmouryDoor().start(7L)
        val site = world.cover.single { it.id == ChowkiId.TANK }.shape as Shape.Circle
        val faces = nightPosts(world).getValue(ChowkiId.TANK).triangles()
        fun radius(p: Corner) = kotlin.math.hypot(p.x - site.x, p.z - site.y)
        var sides = 0
        var caps = 0
        for (face in faces) {
            val panel = face.all { it.y in .499..1.826 && radius(it) > 1.47 }
            val crown = face.all { it.y in 1.824..2.111 } && face.any { radius(it) < .01 }
            if (panel) sides++
            if (crown) caps++
            for (point in face) assertEquals("Zinc finish at $point", panel || crown, point.u == 53739)
        }
        assertEquals("Seven folds and the two rim faces", 9 * 16 * 2, sides)
        assertEquals("Sloped cover", 16, caps)
    }

    @Test fun tankRestsOnFourBuriedFeetAndKeepsItsFoldedShellInsideSteelCover() {
        val world = chowki7().withArmouryDoor().start(7L)
        val tank = world.cover.single { it.id == ChowkiId.TANK }
        val site = tank.shape as Shape.Circle
        val faces = nightPosts(world).getValue(tank.id).triangles()
        val points = faces.flatten()
        fun radius(p: Corner) = kotlin.math.hypot(p.x - site.x, p.z - site.y)
        assertTrue("Keep the walk around the tank clear", points.all { radius(it) <= site.r + .00001 })
        assertEquals(tank.kind.height.metres, points.maxOf { it.y }, .00001)

        val base = points.filter { radius(it) > site.r - .12 }.minOf { it.y }
        assertTrue("Room for the outlet below the vessel", base in .30.. .49)
        for (east in listOf(-1, 1)) for (south in listOf(-1, 1)) {
            val leg = faces.filter { face -> face.all {
                (it.x - site.x) * east in .48..1.06 && (it.z - site.y) * south in .48..1.06
            } }.flatten()
            val foot = leg.filter { it.y < -.04 }
            val seat = leg.filter { it.y >= base && it.y < base + .08 }
            for (end in listOf(foot, seat)) {
                assertTrue("Bearing at ($east, $south) from soil to tank floor", end.isNotEmpty() &&
                    end.maxOf { it.x } - end.minOf { it.x } > .14 &&
                    end.maxOf { it.z } - end.minOf { it.z } > .14)
            }
        }

        // Sample every meridian of the pressed sheet. Painted stripes on a straight
        // cylinder should fail even if it has a lid, support legs and a rolled edge.
        val sheet = points.filter { it.y in .60..1.70 && radius(it) > site.r - .15 }
        val profiles = sheet.groupBy {
            kotlin.math.round(1000 * (it.x - site.x) / radius(it)) to
                kotlin.math.round(1000 * (it.z - site.y) / radius(it))
        }
        assertTrue("Continuous metal around the vessel", profiles.size >= 16)
        for (profile in profiles.values) {
            val radii = profile.distinctBy { it.y }.sortedBy { it.y }.map(::radius)
            assertTrue("Three pressed ribs", radii.windowed(3).count { (a, b, c) ->
                b - maxOf(a, c) > .025
            } >= 3)
        }
        val lip = points.filter { it.y in 1.71..1.91 && radius(it) > site.r - .016 }
        assertTrue("Rolled rim projects beyond the steel", lip.isNotEmpty() &&
            lip.maxOf { it.y } - lip.minOf { it.y } > .04)
        val hatch = points.filter { it.y > 2.12 && radius(it) < .46 }
        assertTrue("Raised access lid", hatch.distinctBy { it.x to it.z }.size >= 8)
    }

    @Test fun tankHasASealedFloorAndABuriedServiceLineWithAMetalStopcock() {
        val world = chowki7().withArmouryDoor().start(7L)
        val site = world.cover.single { it.id == ChowkiId.TANK }.shape as Shape.Circle
        val faces = nightPosts(world).getValue(ChowkiId.TANK).triangles()
        val line = faces.filter { face -> face.all {
            kotlin.math.abs(it.x - site.x) < .2 && it.z - site.y in 1.1..1.48 && it.y < .46
        } }.flatten()
        assertTrue("Pipe overlaps the floor and sinks into the ground",
            line.any { it.y < -.04 } && line.any { it.y > .38 })
        val handle = line.filter { it.r - it.b > 40 }
        assertTrue("Brass handle catches the light", handle.isNotEmpty() && handle.all { it.finish == 8 } &&
            handle.maxOf { it.x } - handle.minOf { it.x } > .21)

        // Follow the outer shell by position. The material changes at the hoops
        // duplicate vertices, but the two halves of every seam still have to meet.
        fun point(p: Corner) = Triple(p.x, p.y, p.z)
        val adjacent = faces.flatMap { face -> face.map { point(it) to face } }.groupBy({ it.first }, { it.second })
        val rim = faces.flatten().maxBy { it.x }
        val shell = mutableSetOf<List<Corner>>()
        val queue = ArrayDeque(adjacent.getValue(point(rim)))
        while (queue.isNotEmpty()) {
            val face = queue.removeFirst()
            if (shell.add(face)) for (p in face) queue.addAll(adjacent.getValue(point(p)))
        }
        assertTrue("The roof and underside join the rim", shell.flatten().let { points ->
            points.any { it.y > 2.0 } && points.any { it.y < .45 }
        })
        val edges = shell.flatMap { face ->
            face.indices.map { i -> point(face[i]) to point(face[(i + 1) % 3]) }
        }.toSet()
        assertTrue("Gap or inverted panel", edges.all { (a, b) -> (b to a) in edges })
    }

    @Test fun onlyTheCacheHasASlippedUpperBoardWithOneEndStillNailedToThePost() {
        val scene = chowki7().scenario
        val crate = scene.cover.single { it.id == ChowkiId.CACHE }
        val cache = nightPosts(scene.world(1L)).getValue(ChowkiId.CACHE).triangles()
        val control = Scenario("plain-crate", scene.size, scene.soldier, listOf(crate.copy(id = 299L)))
        val plain = nightPosts(control.world(1L)).getValue(299L).triangles()
        assertEquals(132, cache.size)
        assertEquals(plain.size, cache.size)
        val removed = plain.filterNot { it in cache }
        assertEquals("Replace only the upper south rail", 12, removed.size)
        assertTrue(removed.flatten().all { it.y >= .86 && it.z in 118.69..118.81 })
        val board = cache.filterNot { it in plain }
        assertEquals("Six solid timber faces", 12, board.size)
        val corners = board.flatten()
        assertTrue(corners.all { it.finish == 2 && it.r > it.g && it.g > it.b })
        val ends = corners.distinctBy { Triple(it.x, it.y, it.z) }
        val (loose, fixed) = ends.partition { it.x < 112.5 }
        assertEquals(4, loose.size)
        assertEquals(4, fixed.size)
        assertTrue("Free end hangs clear of the crate", loose.all {
            it.x < 112.1 && it.y in .39.. .64 && it.z in 118.82..118.92
        })
        assertTrue("Nailed end overlaps the eastern upright", fixed.any {
            it.x in 112.9..113.0 && it.y in .80..1.0 && it.z in 118.7..118.8
        })
        assertTrue("Visible face, not just a line", board.count { face ->
            face.all { it.z > 118.81 && it.r > 125 } && face.maxOf { it.x } - face.minOf { it.x } > .8
        } >= 2)
    }

    @Test fun southWindowsHaveRecessedGlassAndAnUnlitStripBehindTheShutter() {
        val posts = nightPosts(chowki7().withArmouryDoor().start(7L))
        for ((id, north, spacing) in listOf(Triple(232L, 99.0, 3.0), Triple(237L, 100.0, 4.5))) {
            val faces = posts.getValue(id).triangles()
            val middle = if (id == 232L) 84.0 else 54.0
            for (direction in listOf(-1.0, 1.0)) {
                // Probe the foremost triangle. A timber brace poking through the glass must fail.
                fun visible(offset: Double, y: Double): Pair<Double, Double> {
                    val x = middle + direction * (offset - spacing * .5)
                    fun area(a: Corner, b: Corner) = (a.x - x) * (b.y - y) - (a.y - y) * (b.x - x)
                    return faces.mapNotNull { (a, b, c) ->
                        val total = area(a, b) + area(b, c) + area(c, a)
                        if (kotlin.math.abs(total) < 1e-9) return@mapNotNull null
                        val u = area(b, c) / total
                        val v = area(c, a) / total
                        val w = 1.0 - u - v
                        if (minOf(u, v, w) < 0.0) return@mapNotNull null
                        (u * a.z + v * b.z + w * c.z - north) to (u * a.r + v * b.r + w * c.r)
                    }.maxBy { it.first }
                }
                val glow = visible(.065, 1.645)
                val strip = visible(-.31, 1.41)
                val shutter = visible(-.40, 1.41)
                val jamb = visible(.52, 1.66)
                assertTrue("Window is set back from its casing", jamb.first - glow.first in 0.046..0.065)
                assertTrue("Warm pane falls off at its upper corner", glow.second > 225 &&
                    visible(.44, 2.16).second < glow.second - 70)
                assertTrue("Window crossbar masks the glow", visible(.065, 1.70).second < 40)
                assertTrue("Dark rebate behind the shutter", strip.second < 40 &&
                    shutter.first - strip.first > .022 && shutter.second > strip.second + 25)
            }
        }
    }

    @Test fun noDaylightOrSnowLeaksThroughTheJointsBetweenFloorboards() {
        val floor = nightPosts(chowki7().withArmouryDoor().start(7L)).getValue(-1L).triangles()
        for ((west, start, count) in listOf(Triple(49.79, 92.29, 29), Triple(81.29, 93.29, 21))) {
            val planks = floor.filter { t ->
                t.all { it.y in 0.014..0.016 } && kotlin.math.abs(t.minOf { it.x } - west) < .001
            }.map { t -> t.minOf { it.z } to t.maxOf { it.z } }.distinct().sortedBy { it.first }
            assertEquals(count, planks.size)
            assertEquals(start, planks.first().first, .00001)
            for ((a,b) in planks.zipWithNext()) assertEquals("Shared board edge", a.second, b.first, 0.0)
        }
    }

    @Test fun bothYardLightsHaveASeatedFootGuardedGlassAndShadingHood() {
        val world = chowki7().withArmouryDoor().start(7L)
        val parts = nightPosts(world).getValue(-1L).triangles().flatten()
        assertEquals(2, world.lamps.size)
        for (lamp in world.lamps) {
            fun radius(it: Corner) = kotlin.math.hypot(it.x - lamp.x, it.z - lamp.y)
            val lampPoints = parts.filter { radius(it) < .35 }
            val glass = lampPoints.filter { it.y in 2.47..2.86 && it.r > 200 && it.g > it.b }
            val guard = lampPoints.filter { it.y in 2.47..2.86 && it.r < 90 }
            val hood = lampPoints.filter { it.y > 2.86 && it.r < 115 }
            assertTrue("Socket contacts the ground", lampPoints.any { it.y < 0 && radius(it) > .14 })
            assertTrue("Faceted lantern", glass.map { it.x to it.z }.distinct().size >= 8)
            assertTrue("Guard outside the glass", guard.maxOf(::radius) > glass.maxOf(::radius))
            assertTrue("Hood shelters the cage", hood.maxOf(::radius) > guard.maxOf(::radius) + .035)
        }
    }

    @Test fun bothLintelsCarryAShieldedLampOverALowWornSill() {
        val posts = nightPosts(chowki7().withArmouryDoor().start(7L))
        val floor = posts.getValue(-1L).triangles().flatten()
        for ((id, x, z) in listOf(Triple(-2L, 81.95, 93.0), Triple(-3L, 54.3, 92.0))) {
            val light = posts.getValue(id).triangles().flatten().filter {
                kotlin.math.abs(it.x - x) < .25 && it.z < z && it.y in 2.48..2.83
            }
            val amber = light.filter { it.r >= 245 && it.r > it.g && it.g > it.b }
            val hood = light.filter { it.r < 100 && it.y > 2.68 }
            assertTrue("Glass lit beneath the metal hood", amber.isNotEmpty() && hood.isNotEmpty())
            assertTrue("Shade extends beyond the glass", hood.minOf { it.z } < amber.minOf { it.z } - .06)
            val sill = floor.filter { kotlin.math.abs(it.x - x) < .82 && it.z in (z - .23)..z }
            assertTrue("Worn edge at boot level", sill.isNotEmpty() && sill.maxOf { it.y } in 0.025..0.05)
            val centre = sill.filter { kotlin.math.abs(it.x - x) < .10 }.maxOf { it.r }
            val shade = sill.filter { kotlin.math.abs(it.x - x) > .60 }.maxOf { it.r }
            assertTrue("Light falls away towards both jambs", centre > 220 && centre - shade > 65)
        }
    }

    @Test fun eachSandbagCoursePressesIntoItsSupportAcrossBothFacesOfTheTrench() {
        val world = chowki7().withArmouryDoor().start(1L)
        val posts = nightPosts(world)
        for (piece in world.cover.filter { it.kind == CoverKind.SANDBAG_WALL }) {
            val s = piece.shape as Shape.Box
            val data = ByteBuffer.wrap(posts.getValue(piece.id).encode()).order(ByteOrder.LITTLE_ENDIAN)
            val count = data.int
            val indices = data.int
            val x = DoubleArray(count)
            val y = DoubleArray(count)
            val z = DoubleArray(count)
            repeat(count) { i ->
                x[i] = data.float.toDouble() - s.x
                y[i] = data.float.toDouble()
                z[i] = data.float.toDouble() - s.y
                data.long
                assertTrue("Keep the approach gaps clear", x[i] in 0.0..s.w && z[i] in 0.0..s.h + .00001)
            }
            val corners = IntArray(indices) { data.short.toInt() and 65535 }
            // Vertical probes through the loaded part of each bag, including its end seams.
            // Shrink each interval by 4 mm at both ends to reject bags merely touching.
            for (side in listOf(.23, .77)) for (sample in 0..92) {
                val px = s.w * (sample + .361) / 93
                val pz = s.h * side
                fun area(i: Int, j: Int) = (x[i] - px) * (z[j] - pz) - (x[j] - px) * (z[i] - pz)
                val crossings = mutableListOf<Pair<Double, Int>>()
                for (i in corners.indices step 3) {
                    val a = corners[i]
                    val b = corners[i + 1]
                    val c = corners[i + 2]
                    val total = area(a, b) + area(b, c) + area(c, a)
                    if (kotlin.math.abs(total) < 1e-9) continue
                    val u = area(b, c) / total
                    val v = area(c, a) / total
                    val w = area(a, b) / total
                    if (minOf(u, v, w) < 0.0) continue
                    val entering = if (total > 0) 1 else -1
                    val height = y[a] * u + y[b] * v + y[c] * w - nightLevel(pz + s.y)
                    crossings.add((height + entering * .004) to entering)
                }
                crossings.sortBy { it.first }
                assertTrue("Buried lowest seam", crossings.first().first < -.015)
                var depth = 0
                for ((height, change) in crossings) {
                    depth += change
                    if (height < .92) assertTrue("Gap at x=$px, y=$height on wall ${piece.id}", depth > 0)
                }
                assertEquals(0, depth)
            }
        }
    }

    @Test fun signalTagRequiresBothWallKindAndIdentityEvenAtTheSameSite() {
        val scene = chowki7().scenario
        val wall = scene.cover.single { it.id == 230L }
        val rock = scene.cover.single { it.id == 214L }
        val moved = Scenario("wall-tags", scene.size, scene.soldier, listOf(
            wall.copy(id = 229L), rock.copy(id = 230L),
        ))
        val batches = nightPosts(moved.world(1L))
        for (id in listOf(229L, 230L)) {
            val data = ByteBuffer.wrap(batches.getValue(id).encode()).order(ByteOrder.LITTLE_ENDIAN)
            val count = data.int
            assertTrue(count > 0)
            for (i in 0 until count) {
                assertEquals("Unexpected signal tag on $id", 0, data.getShort(8 + i * 20 + 18).toInt())
            }
        }
    }

    @Test fun armouryLeafFillsTheOpeningOnBothFacesAndClearsTheJambsThroughoutItsSwing() {
        val posts = nightPosts(chowki7().withArmouryDoor().start(7L))
        val leaf = posts.getValue(ARMOURY_DOOR).triangles()
        val corners = leaf.flatten()
        val header = posts.getValue(-3L).triangles().filter { face ->
            face.minOf { it.x } < 54.3 && face.maxOf { it.x } > 54.3 &&
                face.minOf { it.z } < 92.15 && face.maxOf { it.z } > 92.15
        }.minOf { face -> face.minOf { it.y } }
        assertEquals("Underside of the fixed lintel", 2.52, header, .001)
        assertTrue("Moving leaf budget", leaf.size in 1..500)
        assertTrue("Hardware stays within the swing envelope",
            corners.all { it.x in 53.51..55.09 && it.z in 92.085..92.215 })
        // The greatest radius must miss the west jamb. At the east jamb the
        // nearest corner must pass the far wall edge before swinging east.
        // Mirroring across the wall centre gives the other direction of entry.
        val west = 55.27 - corners.minOf { it.x }
        val east = 55.27 - corners.maxOf { it.x }
        val depth = corners.maxOf { kotlin.math.abs(it.z - 92.15) }
        assertTrue(kotlin.math.hypot(west, .10 + depth) < 55.27 - 53.50)
        assertTrue(kotlin.math.hypot(east, .10 - depth) > kotlin.math.hypot(55.27 - 55.10, 92.30 - 92.25))

        for (side in listOf(-1, 1)) {
            val face = leaf.filter { triangle -> triangle.all { (it.z - 92.15) * side > .015 } }
            assertTrue("Bright brass latch near the free end on face $side", face.flatten().any {
                it.x in 53.60..54.0 && it.y in .85..1.30 && it.r >= 190 && it.g >= 130 && it.b < it.g * .75
            })
            // Intersect vertical probe lines with actual triangles. A cracked
            // board or missing rail must fail even if the bounds look correct.
            for (column in 0..48) {
                val x = 53.525 + 1.55 * column / 48
                val spans = face.mapNotNull { triangle ->
                    val hits = triangle.indices.mapNotNull { i ->
                        val a = triangle[i]
                        val b = triangle[(i + 1) % 3]
                        if (a.x == b.x || x !in minOf(a.x, b.x)..maxOf(a.x, b.x)) null
                        else a.y + (b.y - a.y) * (x - a.x) / (b.x - a.x)
                    }
                    if (hits.isEmpty()) null else hits.min() to hits.max()
                }.sortedBy { it.first }
                var covered = .045
                for ((bottom, top) in spans) {
                    assertTrue("Daylight at $x, $covered on face $side", bottom <= covered + .0001)
                    covered = maxOf(covered, top)
                }
                assertTrue("Excess gap below lintel at $x", header - covered in 0.019..0.041)
            }
        }
    }

    @Test fun windScouredBankKeepsCrouchCoverWithUnevenShouldersAndBuriedSeams() {
        val world = chowki7().withArmouryDoor().start(7L)
        val bank = world.cover.single { it.id == 203L }
        val box = bank.shape as Shape.Box
        val faces = nightPosts(world).getValue(bank.id).triangles()
        val points = faces.flatten()
        assertTrue("Bank triangle budget", faces.size in 1..448)
        assertTrue("Keep snow inside collision and below its crest", points.all {
            it.x in box.x..(box.x + box.w) && it.z in box.y..(box.y + box.h + .00001) && it.y <= 1.0
        })
        // A triangle edge above grade must have a neighbour. Each loose
        // snow clod must be sealed or merge into the ground too.
        val edges = faces.flatMap { triangle ->
            triangle.indices.map { i -> setOf(triangle[i], triangle[(i + 1) % 3]) }
        }.groupingBy { it }.eachCount()
        assertTrue("A crack in the snow", edges.all { (edge, count) -> count == 2 || edge.all { it.y < .0 } })

        fun surface(x: Double, z: Double): Double {
            fun area(a: Corner, b: Corner) = (a.x - x) * (b.z - z) - (a.z - z) * (b.x - x)
            return faces.mapNotNull { (a, b, c) ->
                val total = area(a, b) + area(b, c) + area(c, a)
                if (kotlin.math.abs(total) < 1e-9) return@mapNotNull null
                val u = area(b, c) / total
                val v = area(c, a) / total
                val w = 1 - u - v
                if (minOf(u, v, w) < -1e-7) null else u * a.y + v * b.y + w * c.y
            }.maxOrNull() ?: error("Missing bank at $x, $z")
        }
        val mid = box.y + box.h / 2
        assertEquals(1.0, surface(box.x + box.w / 2, mid), .0001)
        for (x in listOf(box.x + .12, box.x + box.w - .12)) {
            assertTrue("Scoured end at $x", surface(x, mid) in 0.08..0.65)
        }
        val run = (0..88).map { box.x + 1.0 + .25 * it }
        assertTrue("Continuous crouch cover", run.all { surface(it, mid) >= .78 })
        for (side in listOf(-1, 1)) {
            val shoulder = run.map { surface(it, mid + side * .35) }
            assertTrue("Straight flank $side", shoulder.max() - shoulder.min() > .30)
        }
    }

    @Test fun everyBlockerHasItsOwnGroundedMeshAndDoorsRemainPassable() {
        val world = chowki7().withArmouryDoor().start(1L)
        val ruleHeight = world.terrain.height(Vec2(78.0, 131.0))
        val batches = nightPosts(world)
        val signalWalls = setOf(230L, 231L, 232L, 233L)
        assertTrue(batches.keys.containsAll(signalWalls))
        assertEquals(ruleHeight, world.terrain.height(Vec2(78.0, 131.0)), 0.0)
        assertEquals(world.cover.map { it.id }.toSet() + setOf(-1L, -2L, -3L), batches.keys)
        var triangles = 0
        for ((id, mesh) in batches) {
            val data = ByteBuffer.wrap(mesh.encode()).order(ByteOrder.LITTLE_ENDIAN)
            val n = data.int
            val count = data.int
            assertTrue(n in 3..65535 && count > 0 && count % 3 == 0)
            triangles += count / 3
            val x = FloatArray(n)
            val y = FloatArray(n)
            val z = FloatArray(n)
            val rgb = IntArray(n)
            val finishes = mutableSetOf<Int>()
            val treadVertices = IntArray(12)
            val kind = world.cover.find { it.id == id }?.kind
            val layer = when (kind) {
                CoverKind.ROCK, CoverKind.BOULDER -> 216
                CoverKind.BERM -> 219
                else -> 205
            }
            for (i in 0 until n) {
                x[i] = data.float
                y[i] = data.float
                z[i] = data.float
                rgb[i] = data.int
                assertEquals("Material for cover $id", layer, rgb[i] ushr 24)
                val u = data.short.toInt() and 65535
                val v = data.short.toInt() and 65535
                assertEquals("Signal wall tag on $id vertex $i", if (id in signalWalls) 65535 else 0, v)
                val finish = (u + 3277) / 6554
                if (id == -1L && finish == 3 && x[i] > 75f) {
                    assertEquals("Fitted slate at the signal door", 18350, u)
                } else if (kind == CoverKind.STONE_WALL_HIGH && finish == 3) {
                    assertEquals("Fieldstone on $id", 20971, u) // .32 in normalized ushort
                } else if (id == ChowkiId.TANK && u == 53739) {
                    assertEquals("Zinc stays in the metal family", 8, finish)
                } else {
                    assertTrue("Unknown finish $u", finish in 0..9 && kotlin.math.abs(u - finish * 6553.5) <= 1)
                }
                if (finish == 9) {
                    assertEquals(-1L, id)
                    val step = ((y[i] - 4f) * 4 + .5f).toInt()
                    assertTrue("Stair finish off the flight", step in 1..12 &&
                        kotlin.math.abs(x[i] - (88.25f - .10f * step)) < .091f &&
                        kotlin.math.abs(z[i] - 98.05f) < .571f)
                    treadVertices[step - 1]++
                }
                if (layer != 205) assertEquals(0, u)
                finishes.add(finish)
            }
            if (id == -1L) for (vertices in treadVertices) {
                assertEquals("All six faces of each stair plank", 24, vertices)
            }
            if (id > 0) {
                val cover = world.cover.single { it.id == id }
                if (cover.kind == CoverKind.SANDBAG_WALL) {
                    assertTrue("Jute, retaining posts and caps on $id", finishes.containsAll(setOf(1,5,7)))
                }
                if (cover.kind == CoverKind.STONE_WALL_HIGH) assertTrue(3 in finishes)
                val box = when (val s = cover.shape) {
                    is Shape.Box -> s
                    is Shape.Circle -> Shape.Box(s.x - s.r, s.y - s.r, 2 * s.r, 2 * s.r)
                }
                val height = FloatArray(n) { y[it] - ((142.5f - z[it]) / 6f).coerceIn(0f, 4f) }
                if (id == ARMOURY_DOOR) {
                    assertTrue("Leaf clears the worn sill", height.min() in 0.040f..0.045f)
                    assertTrue("Leaf clears the fixed header", height.max() in 2.48f..2.50f)
                    assertEquals("Vertical boards, cross grain and metal", setOf(1, 2, 8), finishes)
                } else {
                    assertTrue("Buried base for $id", height.min() <= 0f)
                    assertEquals("Cover class for $id", cover.kind.height.metres, height.max().toDouble(), .06)
                }
                if (cover.kind == CoverKind.BOULDER || cover.kind == CoverKind.ROCK) {
                    val buried = height.indices.filter { height[it] < -.08f }
                    assertTrue("Embedded stone feet", buried.isNotEmpty())
                    assertTrue("Stone seated on both sides of the slope",
                        buried.maxOf { z[it] } - buried.minOf { z[it] } > box.h * .65)
                    if (box.y > 120) {
                        assertTrue("Patch of fresh snow at the crown", height.indices.any { i ->
                            height[i] > .85 * cover.kind.height.metres && (rgb[i] and 255) > 194 &&
                                (rgb[i] shr 16 and 255) > 193
                        })
                        assertTrue("Exposed dark stone", height.indices.any { height[it] > .10 && (rgb[it] and 255) < 120 })
                    }
                }
                if (cover.kind == CoverKind.STONE_WALL_HIGH) {
                    for (end in listOf(box.y, box.y + box.h)) {
                        val edge = height.indices.filter { kotlin.math.abs(z[it] - end) < .05 }
                        assertTrue("No floating stonework", edge.any { height[it] < 0 })
                        assertTrue("Maintains crest height", edge.any { height[it] > 2.18f })
                    }
                }
                assertTrue("East/west footprint for $id", x.all { it >= box.x - .12 && it <= box.x + box.w + .12 })
                assertTrue("North/south footprint for $id", z.all { it >= box.y - .12 && it <= box.y + box.h + .12 })
                if (cover.kind == CoverKind.LOG_PILE) {
                    // The cuts are at slightly different X positions. Check both ends for contact
                    // with two logs below, so a pile cannot pass by its overall height alone.
                    for (east in listOf(false, true)) {
                        val ends = x.indices.filter { (x[it] > box.x + box.w / 2) == east }.groupBy { x[it] }.values
                        assertTrue(ends.size >= 3)
                        for (end in ends) {
                            val low = end.minOf { y[it] }
                            if (low <= nightLevel(z[end.first()].toDouble())) continue
                            val supports = ends.count { base ->
                                base.minOf { y[it] } < low && end.any { a -> base.any { b ->
                                    kotlin.math.hypot(y[a] - y[b], z[a] - z[b]) < .01f
                                } }
                            }
                            assertEquals("Suspended log in pile $id", 2, supports)
                        }
                    }
                }
            }
            fun index() = (data.short.toInt() and 65535).also { assertTrue(it < n) }
            repeat(count / 3) {
                val a = index()
                val b = index()
                val c = index()
                // A lintel or door frame must not leave an invisible obstruction after opening.
                fun spans(axis: FloatArray, value: Float) =
                    value in minOf(axis[a], axis[b], axis[c])..maxOf(axis[a], axis[b], axis[c])
                if (spans(y, 5.6f)) {
                    val north = minOf(z[a], z[b], z[c])
                    val south = maxOf(z[a], z[b], z[c])
                    if (id != ARMOURY_DOOR && north < 92.4f && south > 91.9f) assertTrue(!spans(x, 54.3f))
                    if (north < 93.4f && south > 92.9f) assertTrue(!spans(x, 81.95f))
                }
            }
            assertEquals(0, data.remaining())
        }
        assertTrue("Keep the whole post within budget", triangles < 30000)
    }
}
