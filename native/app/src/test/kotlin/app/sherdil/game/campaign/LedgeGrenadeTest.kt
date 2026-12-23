package app.sherdil.game.campaign

import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class LedgeGrenadeTest {
    private data class Mark(val x: Double, val y: Double, val size: Double, val lift: Double)

    private fun Rasad.drawn(label: String): Mark? {
        var mark: Mark? = null
        scene(object : SceneSink {
            override fun put(kind: Feature, x: Double, y: Double, scale: Double) = elevated(kind, x, y, scale, .0, .0)
            override fun elevated(kind: Feature, x: Double, y: Double, scale: Double, lift: Double, roll: Double) {
                if (kind.name == label) mark = Mark(x, y, scale, lift)
            }
        })
        return mark
    }

    private fun Rasad.walk(east: Double, north: Double) {
        repeat(180) {
            val dx = east - x
            val dy = north - y
            val gap = hypot(dx, dy)
            if (gap < .14) return
            tick(Orders(east = dx / gap, north = dy / gap))
        }
        fail("Unable to reach $east, $north")
    }

    private fun Rasad.awaitMark(): Mark {
        repeat(150) {
            drawn("LANDING")?.let { return it }
            tick(Orders(low = true))
        }
        error("No locked landing zone on the slide apron")
    }

    private fun bend(): Rasad = Rasad().apply {
        walk(.0, 31.0)
        repeat(240) { if (step == 0) tick(Orders(low = true)) }
        assertEquals(1, step)
    }

    private fun apron() = bend().apply { walk(-3.65, 34.75) }

    @Test fun aLockedLandingRingPrecedesTheArcAndDamageThenClearsDuringRecovery() {
        val game = apron()
        val mark = game.awaitMark()
        assertEquals(58, game.grenadeIn)
        assertNull(game.drawn("THROWN"))
        assertTrue(game.cue.contains("east ledge", ignoreCase = true))
        assertTrue(game.risk > 0f)
        val airborne = mutableListOf<Mark>()
        val before = game.hp
        var ticks = 0
        while (game.drawn("BLAST") == null && ticks++ < 80) {
            assertEquals(before, game.hp)
            assertEquals(mark, game.drawn("LANDING"))
            game.drawn("THROWN")?.let(airborne::add)
            game.tick(Orders(low = true))
        }
        assertTrue("Projectile did not travel visibly", airborne.size >= 20)
        assertTrue("Projectile did not leave the ledge", airborne.first().x >= 8.0 && airborne.first().lift > 3.0)
        assertTrue("Projectile did not arc", airborne.maxOf { it.lift } > airborne.first().lift)
        for (i in 1 until airborne.lastIndex) {
            val gravity = (airborne[i+1].lift - 2*airborne[i].lift + airborne[i-1].lift) * 30 * 30
            assertEquals(-9.81, gravity, .001)
        }
        assertTrue("Projectile did not fall toward the mark", airborne.last().lift < 1.0 && airborne.last().x < 0.0)
        val impact = requireNotNull(game.drawn("BLAST"))
        assertEquals(mark.x, impact.x, .0)
        assertEquals(mark.y, impact.y, .0)
        assertEquals(mark.x, game.grenadeX, .0)
        assertEquals(mark.y, game.grenadeY, .0)
        assertTrue(game.grenadeImpact)
        assertEquals(0, game.grenadeIn)
        assertNull(game.drawn("LANDING"))
        assertEquals(28, before - game.hp)
        repeat(36) { game.tick(Orders(low = true)) }
        assertNull(game.drawn("BLAST"))
        assertNull(game.drawn("LANDING"))
        assertEquals(before - 28, game.hp)
    }

    @Test fun runningOutOrTakingLowRockCoverAvoidsTheImpact() {
        val escaping = apron()
        val mark = escaping.awaitMark()
        escaping.walk(-3.65, 29.8)
        assertEquals("CLEAR", escaping.throwSafety)
        assertTrue(hypot(mark.x - escaping.x, mark.y - escaping.y) > mark.size)
        repeat(70) { escaping.tick(Orders(low = true)) }
        assertEquals(100, escaping.hp)

        for (low in listOf(true, false)) {
            val behind = apron()
            val locked = behind.awaitMark()
            behind.walk(-4.0, 33.5)
            behind.walk(-6.7, 33.5)
            behind.walk(-6.85, 34.75)
            assertTrue(hypot(locked.x - behind.x, locked.y - behind.y) < locked.size)
            behind.tick(Orders(low = low))
            assertTrue(behind.grenadeIn > 0)
            assertEquals(if (low) "COVER" else "MOVE", behind.throwSafety)
            repeat(71) { behind.tick(Orders(low = low)) }
            assertEquals(if (low) 100 else 72, behind.hp)
        }
    }

    @Test fun walkingStraightAtTheOnlyProtectingRockCannotPassThroughIt() {
        val player = apron()
        repeat(18) {
            player.tick(Orders(east = -1.0))
            assertTrue("The escort went through a solid rock at ${player.x}, ${player.y}",
                hypot(player.x + 5.45, player.y - 34.75) >= 1.099)
        }
        assertTrue(player.x > -5.45)
        player.walk(-4.0, 33.5)
        player.walk(-6.7, 33.5)
        player.walk(-6.85, 34.75)
        assertTrue(player.x < -6.6)
    }

    @Test fun aThrowDuringPlantingDoesNotOpenTheRouteUntilTheBlast() {
        val game = bend()
        game.walk(-8.0, 32.0)
        repeat(12) { game.tick(Orders(act = true)) }
        repeat((82 - game.slideTick).coerceAtLeast(0)) { game.tick(Orders(low = true)) }
        game.walk(.0, 36.0)
        val mark = game.drawn("LANDING")
        assertNotNull(mark)
        repeat(35) { game.tick(Orders(act = true, low = true)) }
        assertEquals(1, game.step)
        assertTrue(game.grenadeIn > 0)
        assertNotNull(game.drawn("THROWN"))
        game.tick(Orders(act = true, low = true))
        assertTrue(game.cue.startsWith("Fuse lit."))
        game.walk(-9.0, 35.0)
        assertEquals(1, game.step)
        repeat(100) { if (game.step == 1) game.tick(Orders(low = true)) }
        assertEquals(2, game.step)
        assertNull(game.drawn("LANDING"))
        assertNull(game.drawn("THROWN"))
        assertNotNull(game.drawn("BLAST"))
        game.walk(.0, 43.0)
        assertTrue(game.y > 42.5)
        assertEquals(Result.LIVE, game.result)
    }

    @Test fun theProjectileAndTheSoldierStayInTheSameFrameAtTheWestApproach() {
        for (width in listOf(960, 540)) {
            val run = ChapterRun(3)
            val game = run.chapter as Rasad
            val lens = run.lens
            lens.resize(width, 540)
            var clock = 0L
            val normalHeight = lens.eyeHeight
            var tracked = 0
            var escaped = false
            repeat(630) {
                val input = when {
                    game.y < 31 && game.step == 0 -> Orders(north = 1.0)
                    game.step == 1 && game.slideTick in 118..129 -> Orders(north = 1.0)
                    game.grenadeIn in 3..25 -> Orders(east = -.35, north = -1.0)
                    else -> Orders(low = true)
                }
                run.frame(clock, { input }) {}
                clock += 33_333_334
                if (game.grenadeIn in 1..38) {
                    val item = requireNotNull(game.drawn("THROWN"))
                    val px = lens.elevatedX(item.x, item.y, item.lift)
                    val py = lens.elevatedY(item.y, item.lift)
                    assertTrue("Projectile at $px $py with ${game.grenadeIn} ticks left",
                        px in .05f*width.. .95f*width && py in .30f*540.. .85f*540)
                    tracked++
                }
                if (game.grenadeImpact) {
                    escaped = true
                    assertEquals(100, game.hp)
                    assertTrue(lens.screenX(game.grenadeX, game.grenadeY) in .08f*width.. .92f*width)
                    assertTrue(lens.screenY(game.y) in .5f*540.. .85f*540)
                }
            }
            assertEquals(38, tracked)
            assertTrue(escaped)
            assertEquals(normalHeight, lens.eyeHeight, 1e-6)
        }
    }

    @Test fun theRifleBeatAndC4RouteStayPlayableAlongsideTheNewThreat() {
        val rifle = bend()
        val shots = buildList {
            for (i in 1..180) {
                rifle.tick(Orders())
                if (rifle.ledgeShot) add(i)
                assertEquals(0, rifle.grenadeIn)
            }
        }
        assertEquals(listOf(29, 150), shots)
        assertEquals(82, rifle.hp)

        val engineer = bend()
        engineer.walk(-8.0, 32.0)
        repeat(12) { engineer.tick(Orders(act = true)) }
        engineer.walk(.0, 36.0)
        repeat(36) { engineer.tick(Orders(act = true, low = true)) }
        assertTrue(engineer.cue.startsWith("Fuse lit."))
        assertEquals(1, engineer.step)
        engineer.walk(-9.0, 35.0)
        repeat(90) { if (engineer.step == 1) engineer.tick(Orders(low = true)) }
        assertEquals(2, engineer.step)
        assertEquals(Result.LIVE, engineer.result)
        assertNull(engineer.drawn("LANDING"))
    }
}
