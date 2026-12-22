package app.sherdil.ai.senses

import app.sherdil.rules.*
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
}
