package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.rules.Weapon
import org.junit.Assert.*
import org.junit.Test

class InsasBadgeTest {
    @Test fun stockGripMagazineAndSightPostsMatchTheFieldRifle() {
        val points = mutableListOf<Pair<Float, Float>>()
        InsasBadge.outline { x, y -> points += x to y }
        assertTrue("missing silhouette", points.isNotEmpty())
        val left = points.minOf { it.first }
        val width = points.maxOf { it.first } - left
        val gun = SOCKETS.getValue(Weapon.INSAS)
        val butt = gun.butt!!.z
        fun x(z: Double) = left + width * (butt - z) / (butt - gun.muzzle.z)
        fun landmark(z: Double, y: Float) = points.any { kotlin.math.abs(it.first - x(z)) <= 3 && it.second == y }
        assertTrue("heel", landmark(butt, 18f))
        assertTrue("grip", landmark(.0, 21f))
        assertTrue("magazine", landmark(gun.feed!!.z, 23f))
        assertTrue("rear sight", landmark(gun.sight!!.rear.z, 4f))
        assertTrue("front sight", landmark(gun.sight!!.front.z, 4f))
        assertTrue("muzzle", landmark(gun.muzzle.z, 11f))
    }

    @Test fun badgeKeepsTheNameRoundsAndLowStripInsideTheirOriginalBounds() {
        val points = mutableListOf<Pair<Float, Float>>()
        InsasBadge.outline { x, y -> points += x to y }
        assertTrue(points.isNotEmpty())
        assertTrue(points.all { (x, y) -> x >= 8f && x <= InsasBadge.titleLeft - 5f &&
            y >= 3f && y <= AmmoText.warningTop - 3f })
        assertTrue(points.maxOf { it.first } - points.minOf { it.first } >= 41f)
        assertTrue(InsasBadge.titleLeft + InsasBadge.titleWidth <= AmmoText.divider - 8f)
        assertEquals("INSAS", InsasBadge.title)
        assertEquals(1f, InsasBadge.titleScale(62f), 0f)
        assertEquals(InsasBadge.titleWidth, 77f * InsasBadge.titleScale(77f), .001f)
        val supply = NightSession().world.soldier.readAmmo(0)
        assertEquals("5.56 Ball", supply.detail)
        assertTrue(supply.countLabel.startsWith("20 / "))
    }
}
