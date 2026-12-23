package app.sherdil.game.campaign

import app.sherdil.game.night.BurstKind
import app.sherdil.game.night.PatrolStart
import app.sherdil.game.night.ShotMesh
import app.sherdil.rules.Event
import app.sherdil.rules.Weapon
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class ChapterFireTest {
    @Test fun aProtectedShotKicksUpDirtOnceAndFadesOnSimTicks() {
        val game = Baaz()
        val cast = ChapterCast(PatrolStart())
        val effects = cast.patrol.session.bursts.effects
        fun tick() {
            val orders = Orders(low = true)
            game.tick(orders)
            cast.sync(game, orders)
        }
        repeat(82) { tick() }
        assertTrue(effects.isEmpty())
        tick()
        assertEquals(100, game.hp)
        val shot = cast.world.events.filterIsInstance<Event.Shot>().single()
        assertEquals(Weapon.SNIPER, shot.weapon)
        assertEquals(cast.world.soldier.id, shot.target)
        val dust = effects.single { it.kind == BurstKind.MISS }
        val tracer = effects.single { it.kind == BurstKind.TRACER }
        assertEquals(dust.from, tracer.to)
        assertTrue(kotlin.math.abs(tracer.to.x - cast.world.soldier.pos.x) > .5)
        assertTrue(tracer.from.y > .5)
        assertTrue(tracer.to.y < .1)
        assertFalse(effects.any { it.kind == BurstKind.HIT })
        val packed = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.nativeOrder())
        val lens = RouteLens().apply { follow(game.x, game.y) }
        val count = ShotMesh().write(effects, lens, packed)
        assertTrue(count >= 3)
        assertEquals(count * 4 * ShotMesh.STRIDE, packed.remaining())
        repeat(count * 4) {
            repeat(3) { assertTrue(packed.float.isFinite()) }
            packed.position(packed.position() + 8)
        }
        repeat(8) {
            tick()
            assertTrue(cast.world.events.isEmpty())
        }
        assertTrue(effects.isEmpty())
    }

    @Test fun theSameReportInTheOpenLandsOnTheSoldier() {
        val game = Baaz()
        val cast = ChapterCast(PatrolStart())
        repeat(83) {
            val orders = if (it < 52) Orders(north = 1.0) else Orders()
            game.tick(orders)
            cast.sync(game, orders)
        }
        val contact = cast.world.events.filterIsInstance<Event.Hit>().single()
        assertEquals(71, game.hp)
        assertEquals(29.0, contact.damage, .0)
        assertEquals(cast.world.soldier.id, contact.target)
        val effects = cast.patrol.session.bursts.effects
        val tracer = effects.single { it.kind == BurstKind.TRACER }
        assertEquals(effects.single { it.kind == BurstKind.HIT }.from, tracer.to)
        assertTrue(tracer.to.y > .5)
        assertTrue(effects.none { it.blood || it.kind == BurstKind.MISS })
    }
}
