package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class InsasImpactTest {
    private val rifle = Weapon.INSAS

    @Test fun `Insas · penetration`() {
        assertEquals(1, rifle.penetration)
        // A low ray meets even the sandbags. Force the accuracy roll so cover
        // interception can be distinguished from a random miss.
        fun damage(vararg pieces: CoverKind): Double {
            val lane = InsasLane()
            lane.man.stance = Stance.PRONE
            lane.foe.stance = Stance.PRONE
            pieces.forEachIndexed { index, kind ->
                lane.world.addCover(kind, Shape.Box(99.0, 147.0 - 3 * index, 2.0, .35))
            }
            val path = bulletPath(lane.world, lane.man, lane.foe, rifle.penetration)
            assertEquals(pieces.toList(), path.crossed.map { it.kind })
            val before = lane.foe.hp
            shootAt(lane.world, lane.man, rifle, lane.foe, 1.0, lane.gun)
            val hit = lane.world.events.filterIsInstance<Event.Hit>().singleOrNull()
            if (path.blocked) {
                assertNull(hit)
                assertEquals(pieces.last().material, lane.world.events.filterIsInstance<Event.Impact>().single().material)
            } else {
                assertEquals(lane.foe.id, checkNotNull(hit).target)
                assertEquals(lane.gun.serial, hit.gun)
            }
            return before - lane.foe.hp
        }
        val exposed = damage()
        assertTrue(exposed > .0)
        for (sheet in listOf(CoverKind.CRATE, CoverKind.TIN_SHEET, CoverKind.ICE_BLOCK))
            assertEquals(sheet.id, exposed * .5, damage(sheet), .00001)
        for (wall in listOf(CoverKind.SANDBAG_WALL, CoverKind.BOULDER, CoverKind.BERM))
            assertEquals(wall.id, .0, damage(wall), .0)
        assertEquals(exposed * .25, damage(CoverKind.CRATE, CoverKind.ICE_BLOCK), .00001)
        assertEquals(.0, damage(CoverKind.CRATE, CoverKind.STONE_WALL_HIGH), .0)
    }

    @Test fun `Insas · head hits`() {
        val lane = InsasLane()
        val hits = 4096
        for (gait in listOf(Gait.STILL, Gait.WALK)) {
            lane.man.gait = gait
            assertEquals(.10, headChance(lane.man, rifle), .0)
            // A scoped rifle does get a bonus in this same test fixture.
            val factor = if (gait == Gait.STILL) 2 else 1
            assertEquals(Weapon.DMR.headChance * factor, headChance(lane.man, Weapon.DMR), .0)
            var heads = 0
            repeat(hits) {
                lane.world.events.clear()
                shootAt(lane.world, lane.man, rifle, lane.foe, 1.0, lane.gun)
                if (lane.world.events.filterIsInstance<Event.Hit>().single().head) heads++
            }
            assertEquals(.10, heads.toDouble() / hits, .02)
        }
    }

    @Test fun `Insas · three-round bursts`() {
        // Lifting hold-fire again must not bypass the recovery owed by
        // a burst that was cut short. All times here are zero-based ticks.
        fun discharge(blockAt: Int): List<Int> {
            val lane = InsasLane()
            val ticks = mutableListOf<Int>()
            repeat(30) { tick ->
                if (lane.step(Input(holdFire = tick == blockAt)).any { it is Event.Shot }) ticks += tick
            }
            assertEquals(20 - ticks.size, lane.gun.rounds)
            return ticks
        }
        assertEquals(listOf(10, 12, 15, 26), discharge(-1).take(4))
        assertEquals(listOf(10, 20, 23, 26), discharge(11).take(4))
        assertEquals(listOf(10, 12, 23, 26), discharge(13).take(4))
    }
}
