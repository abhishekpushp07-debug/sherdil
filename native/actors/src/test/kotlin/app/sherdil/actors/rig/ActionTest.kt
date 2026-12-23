package app.sherdil.actors.rig

import app.sherdil.actors.hold.BOLT_TRAVEL
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.rules.Weapon
import kotlin.math.abs
import kotlin.math.sign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a hand pulls to load a gun is where the hand reaches and has room to go back. */
class ActionTest {
    private val pulled = listOf(Weapon.PISTOL, Weapon.SMG, Weapon.INSAS, Weapon.AK, Weapon.CARBINE, Weapon.LMG, Weapon.DMR, Weapon.SNIPER)
    private val Mesh.corners get() = parts.values.flatMap { it.asList() }.toIntArray()
    private val Mesh.points get() = (0 until vertices).map { Vec3(places[it * 3].toDouble(), places[it * 3 + 1].toDouble(), places[it * 3 + 2].toDouble()) }

    @Test
    fun `there is a handle at the socket, on its side`() {
        for (weapon in pulled) {
            val socket = SOCKETS.getValue(weapon).bolt!!
            val action = GUNS.getValue(weapon).action!!
            val off = Measure.distance(action.places, action.corners, socket.array())
            val outer = action.points.maxBy { abs(it.x) }.x
            println("%s: %s, %.1f mm from the socket, stands out %.0f mm, travel %.0f mm".format(weapon.id, if (socket.x == 0.0) "both sides" else if (socket.x < 0) "left" else "right", off * 1000, abs(outer) * 1000, weapon.actionTravel * 1000))
            assertTrue(off <= 0.015, "$weapon: $off")
            if (socket.x != 0.0) assertTrue(outer.sign == socket.x.sign && abs(outer) > abs(socket.x), "$weapon: $outer for ${socket.x}")
        }
        assertEquals(BOLT_TRAVEL, Weapon.SNIPER.actionTravel)
    }

    @Test
    fun `it goes back without touching the gun, and the gun stays one piece`() {
        for (weapon in pulled) with(GUNS.getValue(weapon)) {
            assertEquals(weapon.actionTravel, travel)
            // What fingers take: what stands out beside the gun.
            fun gap(p: Vec3) = Measure.distance(body.places, body.corners, p.array())
            val moving = action!!
            val held = moving.points.let { all -> all.maxOf { abs(it.x) }.let { most -> all.filter { abs(it.x) > maxOf(0.0125, 0.45 * most) } } }.filter { gap(it) > 0.0009 }
            assertTrue(held.isNotEmpty(), "$weapon has nothing to take hold of")
            for (step in 1..10) for (p in held) (p + Vec3(0.0, 0.0, travel * step / 10)).let { assertTrue(gap(it) > 0.0005, "$weapon: at $it the handle touches the gun") }

            val open = Outline.mask(body.places, body.corners, 0.002) + Outline.mask(FloatArray(moving.places.size) { moving.places[it] + if (it % 3 == 2) travel.toFloat() else 0f }, moving.corners, 0.002)
            assertEquals(1, pieces(open), "$weapon falls apart when it is open")
        }
    }

    private fun pieces(mask: Set<Pair<Int, Int>>): Int {
        val left = mask.toMutableSet()
        var count = 0
        while (left.isNotEmpty()) {
            count++
            val next = ArrayDeque(listOf(left.first().also { left -= it }))
            while (next.isNotEmpty()) next.removeFirst().let { (x, y) -> for (a in -1..1) for (b in -1..1) (x + a to y + b).let { if (left.remove(it)) next += it } }
        }
        return count
    }
}
