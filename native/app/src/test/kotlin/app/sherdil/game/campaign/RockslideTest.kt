package app.sherdil.game.campaign

import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.tan
import org.junit.Assert.*
import org.junit.Test

class RockslideTest {
    private data class Rock(val x: Double, val north: Double, val scale: Double, val lift: Double, val roll: Double)

    private fun collect(draw: (SceneSink) -> Unit): List<Rock> = buildList {
        draw(object : SceneSink {
            override fun put(kind: Feature, x: Double, y: Double, scale: Double) =
                elevated(kind, x, y, scale, .0, .0)

            override fun elevated(kind: Feature, x: Double, y: Double, scale: Double, lift: Double, roll: Double) {
                assertEquals(Feature.ROCK, kind)
                add(Rock(x, y, scale, lift, roll))
            }
        })
    }

    private fun frame(ticks: Int) = collect { Rockslide.scene(ticks, it) }

    @Test fun theRoadIsOpenBeforeTheCliffFallsAndBothMainRocksStayOnTheRoadAfterwards() {
        val attached = frame(-1)
        assertEquals(attached, frame(-128))
        assertEquals(attached, frame(0))
        assertTrue("Rocks entered the road before the trigger", attached.all { it.x - it.scale > 5.0 })
        assertTrue(attached.single { it.scale == 3.1 }.lift >= 4.0)

        val falling = frame(Rockslide.IMPACT - 8).single { it.scale == 3.1 }
        assertTrue(falling.x in 2.55..8.0 && falling.roll > .5)
        assertTrue(falling.lift > frame(Rockslide.IMPACT).single { it.scale == 3.1 }.lift)

        val landed = frame(75)
        assertEquals(landed, frame(240))
        assertEquals(Rock(.0, 39.0, 3.1, .0, .0), landed.single { it.scale == 3.1 })
        assertEquals(Rock(3.0, 40.0, 1.8, .0, .0), landed.single { it.scale == 1.8 })
        assertTrue(landed.all { it.lift == .0 && it.roll == .0 })
        for ((a, b) in (0..75).map { frame(it).single { rock -> rock.scale == 3.1 } }.zipWithNext()) {
            assertTrue("Jump in the rock trajectory", hypot(a.x - b.x, a.north - b.north) < .65)
            assertTrue("Jump in the rock lift", abs(a.lift - b.lift) < .65)
        }
    }

    @Test fun theLedgeIsIndependentOfTheRoadBlockageAndSupportsTheGuard() {
        val cliff = collect(Rockslide::cliff)
        assertEquals(6, cliff.size)
        assertTrue(cliff.all { it.lift == .0 && it.roll == .0 })
        assertEquals(cliff, frame(-1).take(cliff.size))
        assertEquals(cliff, frame(75).take(cliff.size))
        val summit = requireNotNull(routeProp(Feature.ROCK)).bounds.let { it[1] + it[4] }
        val support = cliff.minBy { hypot(it.x - 9.0, it.north - 44.0) }
        assertEquals(Rockslide.LEDGE, support.scale * summit, .15)
        for (rock in frame(75).filter { it.north in 31.0..43.0 }) {
            val along = (rock.north - 31.0) / 13.0
            val sightX = 9.0 * along
            val sightHeight = 1.6 + Rockslide.LEDGE * along
            if (abs(rock.x - sightX) < rock.scale) assertTrue(rock.scale * summit < sightHeight)
        }
    }

    @Test fun theFallMovesAcrossTheViewFromTheLeadMuleApproach() {
        val lens = RouteLens().apply { follow(.0, 31.0) }
        val slope = tan(Math.toRadians(lens.fov / 2))
        for ((width, height) in listOf(960 to 540, 800 to 800)) {
            lens.resize(width, height)
            val visible = (3 until Rockslide.IMPACT).map { frame(it).single { rock -> rock.scale == 3.1 } }
                .filter { rock ->
                    val east = 80 + rock.x - lens.eyeX
                    val elevation = rock.lift + .58 * rock.scale - lens.eyeY
                    val south = 430 - rock.north - lens.eyeZ
                    val depth = elevation * lens.forwardY + south * lens.forwardZ
                    val screenUp = -elevation * lens.forwardZ + south * lens.forwardY
                    depth > .0 && abs(screenUp) < depth * slope && abs(east) < depth * slope * width / height
                }
            assertTrue("The main fall was mostly offscreen at ${width}×$height", visible.size >= 14)
            assertTrue(visible.first().x - visible.last().x >= 2.5)
        }
    }

    @Test fun theAirborneMeshOmitsTheContactShadowAndKeepsItsRotationPivot() {
        val grounded = requireNotNull(routeProp(Feature.ROCK))
        val airborne = airborneRock()
        assertTrue(grounded.count > airborne.count)
        assertTrue((0 until grounded.count).any { grounded.vertices.get(it * 20 + 15).toInt() == 10 })
        assertTrue((0 until airborne.count).all { airborne.vertices.get(it * 20 + 15).toInt() == 80 })

        val rock = frame(28).single { it.scale == 3.1 }
        val matrix = FloatArray(16)
        rockTransform(matrix, rock.x, rock.north, rock.scale, rock.lift, rock.roll)
        assertEquals(80 + rock.x, matrix[12] + .58 * matrix[4], .00002)
        assertEquals(rock.lift + .58 * rock.scale, matrix[13] + .58 * matrix[5], .00002)
        assertEquals(430 - rock.north, matrix[14].toDouble(), .00002)

        val vertices = airborne.vertices.duplicate().order(ByteOrder.nativeOrder())
        fun lowest(tick: Int, scale: Double): Float {
            val part = frame(tick).single { it.scale == scale }
            rockTransform(matrix, part.x, part.north, part.scale, part.lift, part.roll)
            return (0 until airborne.count).minOf { i ->
                matrix[13] + matrix[1] * vertices.getFloat(i * 20) + matrix[5] * vertices.getFloat(i * 20 + 4)
            }
        }
        assertTrue(lowest(Rockslide.IMPACT - 1, 3.1) > .14f)
        assertEquals(0f, lowest(Rockslide.IMPACT, 3.1), .00002f)
        assertEquals(0f, lowest(43, 1.8), .00002f)
    }
}
