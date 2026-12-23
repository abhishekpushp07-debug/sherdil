package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.DT
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Weapon
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class DroppedWeaponTest {
    @Test fun holdThenFallThenRestOnEachPlatformAndBothSides() {
        for (weapon in FoeKind.entries.map { it.weapon }.distinct()) {
            val sockets = SOCKETS.getValue(weapon)
            for (z in listOf(102.0, 118.5, 127.0, 142.5, 162.0)) for (side in listOf(-1.0, .0, 1.0)) {
                val height = if (z == 102.0) 3.0 else .0
                val place = Placement(Vec3(48.0, snowHeight(z) + height, z), .74)
                val start = place.frame * Frame(Vec3(.15, 1.36, -.32), turnX(-16.0))
                fun at(t: Int) = droppedWeapon(start, weapon, place, t, side)
                assertEquals(start, at(0))
                val rest = at(30)
                assertEquals(rest, at(90))
                assertTrue("No tumble", start.turn.degreesTo(at(8).turn) > 22.0)
                val offset = place.frame.inverse() * rest.at
                if (side != .0) assertTrue(offset.x * side > .36)
                val points = listOf(Vec3.ZERO, sockets.butt ?: Vec3.ZERO, sockets.muzzle)
                for (i in 1..30) {
                    val f = at(i)
                    assertEquals(1.0, f.turn dot f.turn, 1e-8)
                    for (p in points) {
                        val a = f * p
                        assertTrue("$weapon $z $side tick $i below grade", a.y >= snowHeight(a.z) + height - .001)
                    }
                }
                assertTrue(points.minOf { p -> val a = rest * p; a.y - snowHeight(a.z) - height } < .085)
            }
        }
    }

    @Test fun initialAccelerationIsGravityAndFirstBounceLosesEnergy() {
        val place = Placement(Vec3(.0, 4.0, 100.0))
        val start = Frame(place.feet + Vec3.UP * 1.36)
        fun y(t: Int) = droppedWeapon(start, Weapon.PISTOL, place, t, 1.0).at.y
        assertEquals(-9.81, (y(4) - 2 * y(3) + y(2)) / (DT * DT), .01)
        assertTrue((17..20).maxOf(::y) > y(30) + .009)
        assertTrue((17..20).maxOf(::y) < y(30) + .035)
    }
}
