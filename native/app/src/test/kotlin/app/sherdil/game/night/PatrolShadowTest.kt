package app.sherdil.game.night

import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.math.floor
import org.junit.Assert.*
import org.junit.Test

class PatrolShadowTest {
    @Test fun theLoadedSilhouetteGrowsWithEachPieceAndClearsOnDroppingThePack() {
        val world = NightSession().world
        val man = world.soldier
        val shade = PatrolShadow()
        val added = IntArray(3)
        for (turn in 0..7) {
            man.heading = turn * Math.PI / 4
            val pose = PatrolPose(man.id, true)
            pose.observe(world)
            fun sample(level: Int): ByteArray {
                man.pack = level
                val before = world.fingerprint()
                val mask = shade.draw(world, pose).copyOf()
                assertEquals(before, world.fingerprint())
                return mask
            }
            val bare = sample(0)
            var previous = bare
            for (level in 1..3) {
                val worn = sample(level)
                for (i in worn.indices) {
                    val change = (worn[i].toInt() and 255) - (previous[i].toInt() and 255)
                    assertTrue(change >= 0)
                    added[level - 1] += change
                }
                previous = worn
            }
            assertArrayEquals(bare, sample(0))
        }
        for (i in added.indices) assertTrue("Missing pack part ${i+1}, coverage ${added[i]}", added[i] > 255 * 8)
    }

    // Sample in world coordinates using the same light basis as the receiving snow.
    private fun ByteArray.at(x: Double, y: Double, z: Double): Int {
        val u = floor(46 + 32 * (.419454*x + .902757*y + .095330*z)).toInt()
        val v = floor(56 + 32 * (-.221621*x + .975133*z)).toInt()
        return this[v * 128 + u].toInt() and 255
    }

    @Test fun aLowSunPlacesTheHelmetDownhillAndRepeatsWithoutAdvancingThePatrol() {
        val world = NightSession().world
        val man = world.soldier
        val shade = PatrolShadow()
        for (z in listOf(146.0, 138.0, 119.0, 111.0)) {
            man.pos = Vec2(80.0, z)
            val before = world.fingerprint()
            val pose = PatrolPose(man.id, true)
            pose.observe(world)
            val mask = shade.draw(world, pose)
            assertEquals(128 * 112, mask.size)
            assertTrue(mask.count { it != 0.toByte() } in 440..2000)
            assertTrue(mask.count { (it.toInt() and 255) in 10..245 } > 120)
            assertFalse(mask.indices.any { (it % 128 in listOf(0,127) || it / 128 in listOf(0,111)) && mask[it] != 0.toByte() })
            // Intersect the projected ray with the actual slope, including both landings.
            var t = 1.59 / .43
            repeat(8) { t = (1.59 + snowHeight(z) - snowHeight(z + .20*t)) / .43 }
            val down = mask.at(.88*t, snowHeight(z + .20*t) - snowHeight(z), .20*t)
            assertTrue("z=$z, shade=$down", down > 125)
            assertEquals(0, mask.at(-1.2,0.0,0.0))
            assertArrayEquals(mask.copyOf(), shade.draw(world,pose))
            assertEquals(before, world.fingerprint())
        }
    }

    @Test fun aGunCastsToTheMuzzleAndAHighLedgeNeverLeavesAPhantomOnTheTrail() {
        val patrol = PatrolStart()
        val world = patrol.session.world
        val man = world.soldier
        val pose = patrol.pose(man.id)
        val shade = PatrolShadow()
        val tip = requireNotNull(pose.muzzle(world))
        fun ByteArray.atTip() = at(tip.x - man.pos.x, tip.y - snowHeight(man.pos.y), tip.z - man.pos.y)
        assertTrue(shade.draw(world,pose).atTip() > 50)
        man[man.hand] = null
        pose.observe(world)
        assertEquals(0, shade.draw(world,pose).atTip())
        man.raised = 2.0
        pose.observe(world)
        assertTrue(shade.draw(world,pose).all { it == 0.toByte() })
    }

    @Test fun roofReceivesAShadowRelativeToTheDeckAndNotTheCourtyardBelow() {
        val world = NightSession().world
        val man = world.soldier
        man.pos = Vec2(84.0, 96.0)
        val shade = PatrolShadow()
        fun sample(height: Double): ByteArray {
            man.raised = height
            val pose = PatrolPose(man.id, true)
            pose.observe(world)
            return shade.draw(world, pose).copyOf()
        }
        val ground = sample(0.0)
        assertTrue(sample(2.95).all { it == 0.toByte() })
        val roof = sample(3.0)
        assertTrue(roof.count { it != 0.toByte() } in 440..2000)
        // Translating the complete pose up three metres must keep the same footprint.
        val delta = ground.indices.sumOf { i ->
            kotlin.math.abs((ground[i].toInt() and 255) - (roof[i].toInt() and 255))
        }
        assertTrue("Shadow shifted by $delta mask levels", delta < 100)
    }

    @Test fun motionChangesTheSilhouetteInPlaceAtEitherDisplayRate() {
        fun run(hz: Long): List<ByteArray> {
            val night = NightSession()
            val pose = PatrolPose(night.world.soldier.id,true)
            val shade = PatrolShadow()
            pose.observe(night.world)
            night.afterTick = pose::observe
            night.move(.185, 1.0, 0.0)
            night.frame(0)
            val masks = mutableListOf<ByteArray>()
            for (frame in 1L..hz) {
                night.frame((frame * 1_000_000_000L + hz - 1) / hz)
                val current = shade.draw(night.world, pose)
                if (frame % (hz / 30) == 0L) masks.add(current.copyOf())
            }
            return masks
        }
        val slow = run(30)
        assertTrue(slow.distinctBy { it.contentHashCode() }.size > 20)
        slow.zip(run(60)).forEach { (a,b) -> assertArrayEquals(a,b) }
    }
}
