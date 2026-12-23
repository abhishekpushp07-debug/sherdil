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
            repeat(72) { behind.tick(Orders(low = low)) }
            assertEquals(if (low) 100 else 72, behind.hp)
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
