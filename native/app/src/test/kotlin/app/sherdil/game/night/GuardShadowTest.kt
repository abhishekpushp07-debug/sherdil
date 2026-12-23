package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import kotlin.math.floor
import org.junit.Assert.*
import org.junit.Test

class GuardShadowTest {
    private val shade = GuardShadows()
    private val top = 128 * 112
    private val tick = 33_333_334L

    private fun tile(bytes: ByteArray, slot: Int) = ByteArray(64 * 56) {
        bytes[top + it / 64 * 128 + slot * 64 + it % 64]
    }

    @Test fun bothYardGuardsCastWithoutChangingThePlayerOrTheGame() {
        val game = NightSession()
        val patrol = PatrolStart(game)
        game.frame(0L)
        val world = game.world
        val man = world.soldier
        for (frame in 1..280) {
            val time = frame * tick
            when (frame) {
                23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
            }
            if (man.pos.y > 116.42) game.move(.185, 1.0, .0) else {
                game.move(.0, .0, .0)
                game.cover(true)
            }
            game.frame(time)
        }
        assertEquals(2, world.visible.size)
        val before = world.fingerprint()
        val mask = shade.draw(patrol).copyOf()
        assertEquals(128 * 168, mask.size)
        assertArrayEquals(PatrolShadow().draw(world, patrol.pose(man.id)), mask.copyOf(top))
        for (i in 0..1) {
            val guard = tile(mask, i)
            assertTrue(guard.count { it != 0.toByte() } in 95..500)
            assertTrue(guard.indices.none { j ->
                (j % 64 == 0 || j % 64 == 63 || j / 64 == 0 || j / 64 == 55) && guard[j] != 0.toByte()
            })
            assertTrue(world.foes.any { it.pos.x.toFloat() == shade.boots[2*i] && it.pos.y.toFloat() == shade.boots[2*i+1] })
        }
        assertArrayEquals(mask, shade.draw(patrol))
        assertEquals(before, world.fingerprint())
    }

    @Test fun anOpticallyMagnifiedDistantRifleCastsAtItsMuzzleAndBoots() {
        val post = chowki7().withArmouryDoor()
        val guard = ScenarioFoe(101L, FoeKind.NISHANCHI, Vec2(140.0, 183.0))
        val lane = post.scenario.copy(soldier = Vec2(20.0, 183.0), foes = listOf(guard))
        val game = NightSession(Attempt(post.copy(scenario = lane),
            NIGHT_RULES.withArmouryDoor().withSignalStair().withPatrolClearance(), 7L))
        val world = game.world
        val man = world.soldier
        man[Slot.LONG0] = Gun(409L, Weapon.DMR)
        man.hand = Slot.LONG0
        val patrol = PatrolStart(game)
        val lens = ChaseCamera().apply { resize(1280, 720); turn(270.0 - yawDegrees, .0); follow(world) }
        game.toggleAutoFire()
        game.frame(0L)
        val foe = world.foes.single()
        for (frame in 1..90) {
            if (frame == 22) {
                game.target(foe.id)
                lens.assistance.begin(world, foe)
            }
            game.frame(frame * tick)
            lens.follow(world)
        }
        assertTrue(lens.fov < 23 && foe.id in world.visible)
        val bytes = shade.draw(patrol)
        assertEquals(foe.pos.x, shade.boots[0].toDouble(), .001)
        val mask = tile(bytes, 0)
        val muzzle = checkNotNull(patrol.pose(foe.id).muzzle(world))
        val x = muzzle.x - foe.pos.x
        val y = muzzle.y - snowHeight(foe.pos.y)
        val z = muzzle.z - foe.pos.y
        val u = floor(23 + 16 * (.419454*x + .902757*y + .095330*z)).toInt()
        val v = floor(28 + 16 * (-.221621*x + .975133*z)).toInt()
        assertTrue((mask[64*v + u].toInt() and 255) > 0)
        assertTrue((24..32).any { row -> (21..26).any { col -> mask[row*64+col] != 0.toByte() } })
        assertTrue(tile(bytes, 1).all { it == 0.toByte() })
    }

    @Test fun concealedKilledOrRaisedGuardsLeaveNoGhostOnTheGround() {
        val game = NightSession()
        val world = game.world
        val foe = world.foes.first()
        world.visible.clear()
        world.visible += foe.id
        val patrol = PatrolStart(game)
        assertTrue(shade.draw(patrol).size > top)
        assertTrue(tile(shade.draw(patrol), 0).any { it != 0.toByte() })
        fun empty() {
            val bytes = shade.draw(patrol)
            assertTrue(shade.boots.all { it < 0 })
            assertTrue((top until bytes.size).all { bytes[it] == 0.toByte() })
        }
        world.visible.clear()
        empty()
        world.visible += foe.id
        foe.raised = 1.5
        empty()
        foe.raised = 0.0
        assertTrue(tile(shade.draw(patrol), 0).any { it != 0.toByte() })
        foe.hp = 0.0
        empty()
    }
}
