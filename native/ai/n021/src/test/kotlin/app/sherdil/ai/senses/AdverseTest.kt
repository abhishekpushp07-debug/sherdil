package app.sherdil.ai.senses

import app.sherdil.rules.*
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AdverseTest {
    private val rules = Rules.BASE.withSenses()

    /** The soldier stands 30 m south of a foe who faces him. A wall to the east hides everything beyond it. */
    private fun world(foeId: Long): World {
        val world = World(seed = 1, size = Size(80.0, 80.0), soldier = Soldier(1, Vec2(20.0, 50.0), Player.HP), nextId = foeId)
        world.addFoe(FoeKind.BANDOOKCHI, Vec2(20.0, 20.0))
        world.foes[0].heading = PI
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(30.0, 5.0, 1.0, 70.0))
        return world
    }

    @Test
    fun `Senses · a man who breaks view one tick too early is never seen`() {
        for (foeId in 2L..4L) {
            val stays = world(foeId)
            var leaves = stays.copy()
            var ticks = 0
            while (stays.events.none { it is Noticed && it.level == Notice.SEEN }) {
                assertTrue(ticks++ < 60, "Foe $foeId never noticed a man in plain view")
                leaves = stays.copy()
                rules.step(stays, Input())
            }
            val sense = Senses.of(leaves)[foeId]
            val lastSeen = sense.lastSeen
            assertTrue(sense.aware in 90.0..<100.0, "Foe $foeId was at ${sense.aware}")
            leaves.soldier.pos = Vec2(40.0, 50.0)
            repeat(90) {
                rules.step(leaves, Input())
                assertFalse(sense.seesNow, "Foe $foeId looked through a wall on tick ${leaves.tick}")
                assertTrue(sense.aware < 100.0, "Foe $foeId reached ${sense.aware} with nobody in view")
                assertTrue(leaves.events.none { it is Noticed }, "Foe $foeId told ${leaves.events}")
                assertEquals(lastSeen, sense.lastSeen)
            }
        }
    }

    @Test
    fun `Fingerprint · reading any enemy's senses changes nothing`() {
        val world = world(2)
        fun readAll(moment: String) {
            val before = world.fingerprint()
            for (foe in world.foes) Senses.of(world)[foe].aware
            assertEquals(before, world.fingerprint(), moment)
        }
        rules.step(world, Input())
        readAll("after a step")
        val late = world.addFoe(FoeKind.PEHREDAR, Vec2(60.0, 60.0))
        readAll("for a foe who came after the step")
        rules.with(Stage.END) { it.addFoe(FoeKind.SARDAR, Vec2(60.0, 20.0)) }.step(world, Input())
        readAll("for a foe who came after hearing ran")

        // What a later phase writes for a new foe counts, and it travels with a copy.
        val before = world.fingerprint()
        Senses.of(world)[late].noticeFactor = 2.0
        assertNotEquals(before, world.fingerprint())
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        assertEquals(2.0, Senses.of(world.copy())[late].noticeFactor)
    }

    @Test
    fun `Senses · a far foe never looks but hears on the same tick`() {
        val at = Vec2(20.0, 45.0)
        val withNoise = Rules.BASE.with(Stage.NOISE) { if (it.tick == 20L) it.events += Event.Noise(1, at, 80.0) }.withSenses()
        for (foeId in 2L..4L) {
            val world = world(foeId)
            val sense = Senses.of(world)[foeId]
            repeat(10) { withNoise.step(world, Input()) }
            assertTrue(sense.seesNow)
            val seen = sense.lastSeenTick
            sense.far = true
            repeat(10) {
                withNoise.step(world, Input())
                assertFalse(sense.seesNow, "Foe $foeId still looks on tick ${world.tick}")
            }
            assertEquals(null, sense.heard)
            withNoise.step(world, Input())
            assertEquals(20L, assertNotNull(sense.heard).tick)
            assertEquals(at, sense.heard?.at)
            assertEquals(70.0, sense.aware)
            assertEquals(seen, sense.lastSeenTick)
        }
    }

    @Test
    fun `Senses · a sleeping foe sees nothing and hears half as far`() {
        for ((metres, wakes) in listOf(39.0 to true, 41.0 to false)) {
            val world = World(seed = 1, size = Size(80.0, 80.0), soldier = Soldier(1, Vec2(20.0, 25.0), Player.HP), nextId = 2)
            world.addFoe(FoeKind.BANDOOKCHI, Vec2(20.0, 20.0))
            world.foes[0].heading = PI
            val sense = Senses.of(world)[2]
            sense.asleep = true
            repeat(30) { rules.step(world, Input()) }
            assertFalse(sense.seesNow)
            assertEquals(0.0, sense.aware)
            Rules.BASE.with(Stage.NOISE) { it.events += Event.Noise(1, Vec2(20.0, 20.0 + metres), 80.0) }.withSenses().step(world, Input())
            assertEquals(wakes, sense.heard != null, "at $metres m")
        }
    }
}
