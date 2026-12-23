package app.sherdil.game.expedition

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.firstnight.*
import app.sherdil.game.night.*
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class SlingTest {
    private val first = Sling(Slot.LONG0)
    private val second = Sling(Slot.LONG1)
    private val tick = 33_333_334L

    @Test fun bothLongWeaponsShowAfterPickupAndTradePlacesOnlyWhenTheSwapFinishes() {
        val night = chowki7().withArmouryDoor()
        val placed = night.copy(scenario = night.scenario.copy(soldier = Vec2(102.0, 103.8)))
        val game = NightSession(Attempt(placed, NIGHT_RULES.withArmouryDoor(), 7L))
        val world = game.world
        val man = world.soldier
        val patrol = PatrolStart(game)
        game.toggleAutoFire()
        game.frame(0L)
        game.frame(tick)
        assertEquals(316L, game.view.button)
        assertNull(first.weapon(man))
        assertNull(second.weapon(man))
        game.use(true)
        game.use(false)
        game.frame(3 * tick)
        assertEquals(Weapon.INSAS, man.gun?.weapon)
        assertEquals(Weapon.AK, second.weapon(man))
        game.switchWeapon()
        for (i in 4..4 + swapTicks(Weapon.AK)) {
            game.frame(i * tick)
            val before = world.fingerprint()
            val hands = man.gun!!.weapon
            val sling = if (hands == Weapon.INSAS) second else first
            assertEquals(setOf(Weapon.AK, Weapon.INSAS), setOf(hands, sling.weapon(man)))
            assertNull(if (sling === first) second.weapon(man) else first.weapon(man))
            val draw = patrol.pose(man.id).matrices(world)
            val at = sling.matrix(draw, man, sling.weapon(man)!!)
            assertEquals(0, draw.position())
            val chest = Bone.CHEST.joint * JOINT_FLOATS
            fun local(col: Int): Float = (0..2).sumOf { row ->
                ((at[12 + row] - draw.get(chest + 12 + row)) * draw.get(chest + col + row)).toDouble()
            }.toFloat()
            assertTrue(local(4) in .85f..1.5f && local(8) in .14f..0.42f)
            assertEquals(before, world.fingerprint())
        }
        assertEquals(Weapon.AK, man.gun?.weapon)
        assertEquals(Weapon.INSAS, first.weapon(man))
    }

    @Test fun aSlungRifleStaysOutOfTheSnowWhenRollingOnEitherShoulder() {
        for (hand in listOf(Slot.LONG0, Slot.LONG1, Slot.SIDE)) for (level in 0..3) {
            val world = Scenario("loaded", Size(160.0, 220.0), Vec2(80.0, 130.0)).world(7L)
            val man = world.soldier
            man[Slot.LONG1] = Gun(77L, Weapon.AK)
            man.hand = hand
            man.pack = level
            val actor = PatrolPose(man.id, true)
            actor.observe(world)
            for (t in 1 until ROLL_TICKS) {
                Rules.BASE.step(world, Input(roll = t == 1, holdFire = true))
                actor.observe(world)
                assertTrue(man.action is Action.Roll)
                val pose = actor.matrices(world)
                for (sling in listOf(first, second)) {
                    val gun = sling.weapon(man) ?: continue
                    val frame = sling.matrix(pose, man, gun)
                    val sockets = SOCKETS.getValue(gun)
                    for (at in listOf(sockets.muzzle, sockets.grip.at, requireNotNull(sockets.butt))) {
                        fun axis(i: Int) = frame[i] * at.x + frame[i + 4] * at.y + frame[i + 8] * at.z + frame[i + 12]
                        assertTrue("$gun on tick $t with pack $level", axis(1) > snowHeight(axis(2)))
                    }
                }
            }
        }
    }

    @Test fun neitherAnEmptySlotNorTheGunInHandIsDrawnAgain() {
        val man = NightSession().world.soldier
        val rifle = requireNotNull(man[Slot.LONG0])
        man[Slot.LONG1] = rifle
        assertNull(first.weapon(man))
        assertNull(second.weapon(man))
        man.hand = Slot.SIDE
        assertEquals(Weapon.INSAS, first.weapon(man))
        assertNull(second.weapon(man))
        man[Slot.LONG1] = Gun(501L, Weapon.AK)
        assertEquals(Weapon.AK, second.weapon(man))
        man[Slot.LONG0] = null
        assertNull(first.weapon(man))
        man[Slot.LONG1] = null
        assertNull(second.weapon(man))
    }
}
