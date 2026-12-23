package app.sherdil.actors.hold

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Feed
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.*
import app.sherdil.rules.WeaponClass
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** How far in front of the firing grip a point is. */
private val Vec3.ahead get() = -z

class SocketsTest {
    private val guns = Weapon.entries - KHUKRI
    private val launchers = listOf(UBGL, ROCKET)
    private val shouldered = guns - PISTOL - UBGL

    private operator fun get(weapon: Weapon) = assertNotNull(SOCKETS[weapon], "$weapon has no sockets")

    private val Sockets.all get() = listOfNotNull(butt, grip.at, support?.at, sight?.rear, sight?.front, muzzle, feed, bolt)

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
        assertEquals(listOf(khukri.grip.at, khukri.muzzle), khukri.all)
        assertTrue(gap(khukri.grip.at, khukri.muzzle) in 0.25..0.40)
        assertTrue(khukri.muzzle.y < khukri.grip.at.y, "The blade drops forward")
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
            assertEquals(grip.at.x, muzzle.x, 1e-9, "$gun")
            assertTrue(rear.y - muzzle.y in 0.01..0.12, "$gun sight height ${rear.y - muzzle.y}")
        }
    }

    @Test
    fun `Sockets · the shooting hand is under the bore and the stock is not above it`() {
        for (gun in guns) assertTrue(this[gun].muzzle.y - this[gun].grip.at.y in 0.03..0.13, "$gun")
        for (gun in shouldered - ROCKET) assertTrue(this[gun].butt!!.y <= this[gun].muzzle.y, "$gun")
    }

    @Test
    fun `Sockets · an adult reaches both grips`() {
        for (gun in shouldered) with(this[gun]) {
            assertTrue(gap(grip.at, support!!.at) in 0.12..0.45, "$gun hands ${gap(grip.at, support.at)} m apart")
            assertTrue(gap(butt!!, grip.at) in 0.15..0.40, "$gun stock")
            assertTrue(gap(butt, support.at) < 0.72, "$gun reaches ${gap(butt, support.at)} m from the shoulder")
            assertTrue(support.at.y < muzzle.y, "$gun is held from below")
        }
        // The launcher comes off the shoulder to be loaded from behind.
        for (gun in guns - ROCKET) with(this[gun]) {
            for (work in listOfNotNull(feed, bolt)) assertTrue(gap(grip.at, work) < 0.45, "$gun")
        }
    }

    @Test
    fun `Sockets · the support hand is between the feed and the muzzle on every long gun`() {
        for (gun in shouldered - ROCKET) with(this[gun]) {
            assertTrue(feed!!.ahead < support!!.at.ahead - 0.05 && support.at.ahead < muzzle.ahead - 0.05, "$gun")
        }
    }

    @Test
    fun `Sockets · the pistol is held by one hand on the other and fed through the grip`() = with(this[PISTOL]) {
        assertTrue(gap(grip.at, support!!.at) < 0.06, "The palm lies on the firing hand")
        assertTrue(abs(support.at.x - grip.at.x) < 0.01, "Both hands close on the same grip")
        assertTrue(support.at.y < bolt!!.y - 0.05, "It stays under the slide")
        assertTrue(feed!!.y < grip.at.y, "The magazine goes in from below")
        assertTrue(abs(feed.ahead - grip.at.ahead) < 0.03)
    }

    @Test
    fun `Sockets · his eye finds the sights and his palm finds the fore-end`() {
        for (gun in shouldered - ROCKET) with(this[gun]) {
            val rear = sight!!.rear
            assertTrue(rear.ahead - butt!!.ahead >= 0.22, "$gun rear sight is too close to his eye")
            assertTrue(rear.y - butt.y in 0.05..0.14, "$gun rear sight is ${rear.y - butt.y} m above the stock")
            assertEquals(0.0, rear.x, "$gun")
            assertEquals(0.0, support!!.at.x, "$gun")
        }
        // A box from below curves forward, so the palm needs room in front of it.
        for (gun in listOf(INSAS, AK, CARBINE, DMR)) with(this[gun]) {
            assertTrue(support!!.at.ahead - feed!!.ahead >= 0.15, "$gun")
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
        assertEquals(this[SHOTGUN].support!!.at, this[SHOTGUN].bolt, "The pump is the support grip")
        assertTrue(this[SNIPER].bolt!!.x > 0.03, "The bolt handle stands out for the right hand")
        assertTrue(this[SNIPER].feed!!.y > this[SNIPER].muzzle.y, "He puts each round in from above")
        assertTrue(this[SHOTGUN].feed!!.y < this[SHOTGUN].muzzle.y - 0.02, "Shells go up into the tube from below")
        assertTrue(this[SHOTGUN].feed!!.ahead < this[SHOTGUN].support!!.at.ahead - 0.1, "The port is behind the pump")
        for (gun in listOf(INSAS, AK, CARBINE, DMR)) assertTrue(this[gun].feed!!.ahead in 0.08..0.16, "$gun has its box just ahead of the trigger")
        assertTrue(abs(this[ROCKET].support!!.at.x) < 0.03, "Both hands are under the tube")
        assertTrue(this[LMG].feed!!.y > this[LMG].muzzle.y, "The belt lies under a cover on top")
    }
}
