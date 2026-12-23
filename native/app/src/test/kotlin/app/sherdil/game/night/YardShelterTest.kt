package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

/** N040.07. Check the actual rules independently of what is visible to the chase camera. */
class YardShelterTest {
    private val sentries = listOf(101L, 102L)
    private val release = 295
    private val peek = release + PEEK_TICKS - 1

    // The LowTrailTest input up to the first peek, or hold a little longer at the same spot.
    private fun climb(hold: Boolean): World {
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        game.frame(0L)
        for (frame in 1..peek) {
            val time = frame * 33_333_334L
            when (frame) {
                23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
            }
            if (man.pos.y > 116.42) game.move(.185, 1.0, .0) else {
                game.move(.0, .0, .0)
                game.cover(hold || frame < release)
            }
            assertEquals(1, game.frame(time))
            if (frame < 277) continue
            val low = hold || frame < peek
            assertEquals(201L, man.shelter?.cover)
            assertEquals(if (low) Guard.DUCKED else Guard.PEEKING, man.guard)
            assertEquals(if (low) Stance.CROUCH else Stance.STAND, man.stance)
            for (id in sentries) {
                val foe = requireNotNull(world.foe(id))
                assertTrue(foe.hostile)
                val shot = bulletPath(world, foe, man, foe.kind.weapon.penetration)
                assertEquals("Incoming from $id at $frame", !low, lineOfSight(world, foe, man))
                if (low) assertEquals(201L, shot.stoppedBy?.id) else {
                    assertFalse(shot.blocked)
                    assertTrue(canSee(world, man, foe) && id in world.visible)
                    assertFalse(bulletPath(world, man, foe, requireNotNull(man.gun).weapon.penetration).blocked)
                }
            }
        }
        assertEquals(Status.PLAYING, world.status)
        return world
    }

    // A controlled direct round on a copy. The guards need not have noticed the soldier.
    private fun probe(world: World, id: Long, removeWall: Boolean = false): Double {
        val copy = world.copy()
        if (removeWall) copy.removeCover(201L)
        val man = copy.soldier
        val foe = requireNotNull(copy.foe(id))
        val health = man.hp
        copy.events.clear()
        shootAt(copy, foe, foe.kind.weapon, man, chance = 1.0)
        val loss = health - man.hp
        if (loss == 0.0) {
            val impact = copy.events.filterIsInstance<Event.Impact>().single()
            assertEquals(CoverMaterial.SANDBAG, impact.material)
        }
        return loss
    }

    @Test fun standingOpensTheYardAndDuckingStopsBothSentriesAtTheMiddleSandbags() {
        val low = climb(hold = true)
        val high = climb(hold = false)
        val before = low.fingerprint() to high.fingerprint()
        assertEquals(low.soldier.pos, high.soldier.pos)
        for (id in sentries) {
            assertEquals(low.foe(id)?.pos, high.foe(id)?.pos)
            val ducked = probe(low, id)
            val standing = probe(high, id)
            val removed = probe(low, id, removeWall = true)
            println("Tick $peek guard $id, health lost ducked $ducked, standing $standing, no wall $removed")
            assertEquals(.0, ducked, .0)
            assertTrue(standing > .0 && removed > .0)
        }
        assertEquals(before, low.fingerprint() to high.fingerprint())
    }
}
