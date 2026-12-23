package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import kotlin.math.abs
import org.junit.Assert.*
import org.junit.Test

class DroppedWeaponWallTest {
    private val feet = Vec2(80.0, 116.0)
    private val hit = Event.Hit(0L, 1L, feet, 100.0, Cause.BULLET, Vec2(76.0, 116.0), Weapon.INSAS, null, false)
    private val place = Placement(Vec3(feet.x, snowHeight(feet.y), feet.y))
    private val held = place.frame * Frame(Vec3(.11, 1.35, -.28))
    private val source = GuardSample(AT_EASE, place, held)
    private val impact = GuardImpact(hit, 40L, source, Vec2(.0, .0))
    private fun fall(kind: FoeKind, vararg cover: Cover): FallenGuard {
        val foe = Foe(1L, kind, feet, .0, Routine.Stand)
        return FallenGuard(foe, PatrolPose(foe.id, false), impact, FallStyle.RIGHT, source, cover.toList())
    }
    private fun wall(x: Double, kind: CoverKind) = Cover(42L, kind, Shape.Box(x, 114.0, .18, 4.0), kind.hp)

    @Test fun brickAndSandbagsBlockTheWeaponEvenIfTheGripWouldFinishBeyondThem() {
        val free = fall(FoeKind.BANDOOKCHI)
        assertTrue(free.sample(30).gun!!.at.x > 80.63)
        for (kind in listOf(CoverKind.BRICK_WALL, CoverKind.SANDBAG_WALL)) {
            val blocked = fall(FoeKind.BANDOOKCHI, wall(80.45, kind))
            assertEquals(held, blocked.sample(0).gun)
            val rig = SOCKETS.getValue(Weapon.AK)
            for (tick in 1..30) {
                val gun = blocked.sample(tick).gun!!
                for (p in listOf(Vec3.ZERO, rig.butt!!, rig.muzzle)) {
                    val v = gun * p
                    if (v.y <= snowHeight(v.z) + kind.height.metres) {
                        assertTrue("$kind at tick $tick crossed to $v", v.x < 80.45)
                    }
                }
            }
            assertEquals(blocked.sample(30).gun, blocked.sample(75).gun)
        }
    }

    @Test fun aNarrowLaneKeepsEveryGuardWeaponInsideBothWalls() {
        for (foe in FoeKind.entries.distinctBy { it.weapon }) {
            val blocked = fall(foe, wall(79.37, CoverKind.BRICK_WALL), wall(80.45, CoverKind.BRICK_WALL))
            val rig = SOCKETS.getValue(foe.weapon)
            for (tick in 1..30) {
                val gun = blocked.sample(tick).gun!!
                for (point in listOf(rig.butt ?: Vec3.ZERO, Vec3.ZERO, rig.muzzle)) {
                    assertTrue("${foe.weapon} $tick", abs((gun * point).x - feet.x) < .45)
                }
            }
            val rest = blocked.sample(30).gun!!
            assertTrue(rest.at.y - snowHeight(rest.at.z) in 0.0..0.06)
        }
    }

    @Test fun aFreeArcIsIdenticalEvenWithNearbyCoverOnTheOtherSide() {
        for (obstacles in listOf(emptyList(), listOf(wall(79.25, CoverKind.BRICK_WALL)),
            listOf(wall(80.45, CoverKind.FENCE)))) {
            val falling = fall(FoeKind.BANDOOKCHI, *obstacles.toTypedArray())
            for (tick in 0..30) {
                assertEquals(droppedWeapon(held, Weapon.AK, place, tick, .98), falling.sample(tick).gun)
            }
        }
    }
}
