package app.sherdil.actors.hold

import app.sherdil.rules.Feed
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.*
import app.sherdil.rules.WeaponClass
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** How far in front of the firing grip a point is. */
private val Point.ahead get() = -z

private fun gap(a: Point, b: Point) = sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y) + (a.z - b.z) * (a.z - b.z))

class SocketsTest {
    private val guns = Weapon.entries - KHUKRI
    private val launchers = listOf(UBGL, ROCKET)
    private val shouldered = guns - PISTOL - UBGL

    private operator fun get(weapon: Weapon) = assertNotNull(SOCKETS[weapon], "$weapon has no sockets")

    private val Sockets.all get() = listOfNotNull(butt, grip, support, sight?.rear, sight?.front, muzzle, feed, bolt)

    @Test
    fun `Sockets · every weapon has a row, and every gun can be held, aimed, fed and fired`() {
        assertEquals(Weapon.entries.toSet(), SOCKETS.keys)
        for (gun in guns) {
            assertNotNull(this[gun].support, "$gun support")
            assertNotNull(this[gun].sight, "$gun sight")
            assertNotNull(this[gun].feed, "$gun feed")
        }
        for (gun in guns - launchers) {
            assertNotNull(this[gun].bolt, "$gun bolt")
        }
        for (gun in shouldered) assertNotNull(this[gun].butt, "$gun butt")
        for (gun in listOf(PISTOL, UBGL)) assertNull(this[gun].butt, "$gun has no stock")
    }

    @Test
    fun `Sockets · the khukri has a grip and a tip and nothing else`() {
        val khukri = this[KHUKRI]
        assertEquals(listOf(khukri.grip, khukri.muzzle), khukri.all)
        assertTrue(gap(khukri.grip, khukri.muzzle) in 0.25..0.40)
        assertTrue(khukri.muzzle.y < khukri.grip.y, "The blade drops forward")
    }

    @Test
    fun `Sockets · the muzzle is farthest forward and the butt farthest back`() {
        for (weapon in Weapon.entries) with(this[weapon]) {
            assertTrue((all - muzzle).all { it.ahead < muzzle.ahead }, "$weapon muzzle")
        }
        for (gun in shouldered - ROCKET) with(this[gun]) {
            val butt = assertNotNull(butt)
            assertTrue((all - butt).all { it.ahead > butt.ahead }, "$gun butt")
        }
        // The tube rests on the shoulder, so its breech and its back-blast are behind him.
        with(this[ROCKET]) { assertTrue(feed!!.ahead < butt!!.ahead - 0.2, "The breech stays clear of the shoulder") }
    }

    @Test
    fun `Sockets · each gun is as long as its kind`() {
        val lengths = mapOf(
            PISTOL to 0.18..0.23, SMG to 0.60..0.75, SHOTGUN to 0.90..1.10, INSAS to 0.90..1.00, AK to 0.84..0.94,
            CARBINE to 0.68..0.85, LMG to 1.10..1.30, DMR to 1.10..1.25, SNIPER to 1.10..1.30, UBGL to 0.25..0.40,
            ROCKET to 0.90..1.15,
        )
        assertEquals(guns.toSet(), lengths.keys)
        for ((gun, usual) in lengths) with(this[gun]) {
            val length = muzzle.ahead - all.minOf { it.ahead }
            assertTrue(length in usual, "$gun is $length m long")
        }
        assertTrue(listOf(PISTOL, SMG, CARBINE, AK, INSAS, SNIPER, LMG).map { this[it].muzzle.ahead }.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun `Sockets · both sights lie on one line that runs above the bore and along it`() {
        for (gun in guns) with(this[gun]) {
            val (rear, front) = sight!!
            assertTrue(front.ahead - rear.ahead > 0.08, "$gun needs a long enough line to aim along")
            assertEquals(rear.x, front.x, 1e-9, "$gun")
            assertEquals(rear.y, front.y, 1e-9, "$gun")
            assertEquals(grip.x, muzzle.x, 1e-9, "$gun")
            assertTrue(rear.y - muzzle.y in 0.01..0.12, "$gun sight height ${rear.y - muzzle.y}")
        }
    }

    @Test
    fun `Sockets · the shooting hand is under the bore and the stock is not above it`() {
        for (gun in guns) assertTrue(this[gun].muzzle.y - this[gun].grip.y in 0.03..0.13, "$gun")
        for (gun in shouldered - ROCKET) assertTrue(this[gun].butt!!.y <= this[gun].muzzle.y, "$gun")
    }

    @Test
    fun `Sockets · an adult reaches both grips`() {
        for (gun in shouldered) with(this[gun]) {
            assertTrue(gap(grip, support!!) in 0.12..0.45, "$gun hands ${gap(grip, support)} m apart")
            assertTrue(gap(butt!!, grip) in 0.15..0.40, "$gun stock")
            assertTrue(gap(butt, support) < 0.72, "$gun reaches ${gap(butt, support)} m from the shoulder")
            assertTrue(support.y < muzzle.y, "$gun is held from below")
        }
        // The launcher comes off the shoulder to be loaded from behind.
        for (gun in guns - ROCKET) with(this[gun]) {
            for (work in listOfNotNull(feed, bolt)) assertTrue(gap(grip, work) < 0.45, "$gun")
        }
    }

    @Test
    fun `Sockets · the support hand is between the feed and the muzzle on every long gun`() {
        for (gun in shouldered - ROCKET) with(this[gun]) {
            assertTrue(feed!!.ahead < support!!.ahead - 0.05 && support.ahead < muzzle.ahead - 0.05, "$gun")
        }
    }

    @Test
    fun `Sockets · the pistol is held by one hand on the other and fed through the grip`() = with(this[PISTOL]) {
        assertTrue(gap(grip, support!!) < 0.06, "The palm lies on the firing hand")
        assertTrue(support.x < grip.x, "The left hand comes from the left")
        assertTrue(support.y < bolt!!.y - 0.05, "It stays under the slide")
        assertTrue(feed!!.y < grip.y, "The magazine goes in from below")
        assertTrue(abs(feed.ahead - grip.ahead) < 0.03)
    }

    @Test
    fun `Sockets · his eye finds the sights and his palm finds the fore-end`() {
        for (gun in shouldered - ROCKET) with(this[gun]) {
            val rear = sight!!.rear
            assertTrue(rear.ahead - butt!!.ahead >= 0.22, "$gun rear sight is too close to his eye")
            assertTrue(rear.y - butt.y in 0.05..0.14, "$gun rear sight is ${rear.y - butt.y} m above the stock")
            assertEquals(0.0, rear.x, "$gun")
            assertEquals(0.0, support!!.x, "$gun")
        }
        // A box from below curves forward, so the palm needs room in front of it.
        for (gun in listOf(INSAS, AK, CARBINE, DMR)) with(this[gun]) {
            assertTrue(support!!.ahead - feed!!.ahead >= 0.15, "$gun")
        }
        // A rifle is above the one, a tube and a helmet are beside the other.
        assertTrue(this[UBGL].sight!!.rear.x < -0.03)
        assertTrue(this[ROCKET].sight!!.rear.x < -0.08)
    }

    @Test
    fun `Sockets · each gun is worked and fed where its kind is`() {
        for (gun in guns.filter { it.feed == Feed.CLOSED_BOLT && it.type in setOf(WeaponClass.RIFLE, WeaponClass.DMR) }) {
            assertTrue(this[gun].feed!!.y < this[gun].muzzle.y, "$gun takes its magazine from below")
        }
        assertTrue(this[INSAS].bolt!!.x < 0.0)
        for (gun in listOf(AK, DMR, SMG, LMG)) assertTrue(this[gun].bolt!!.x > 0.0, "$gun")
        assertTrue(this[SMG].feed!!.x < -0.01, "The box sits on the left")
        assertEquals(this[SHOTGUN].support, this[SHOTGUN].bolt, "The pump is the support grip")
        assertTrue(this[SNIPER].bolt!!.x > 0.03, "The bolt handle stands out for the right hand")
        assertTrue(this[LMG].feed!!.y > this[LMG].muzzle.y, "The belt lies under a cover on top")
    }
}
