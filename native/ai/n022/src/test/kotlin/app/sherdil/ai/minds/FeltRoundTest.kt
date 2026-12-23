package app.sherdil.ai.minds

import app.sherdil.rules.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

class FeltRoundTest {
    @Test
    fun `Felt · a man shot at from too far to hear the gun turns round`() {
        assertTrue(Weapon.PISTOL.noise < 78.0)
        for (kind in FoeKind.entries) {
            val foe = Foe(3, kind, Vec2(50.0, 172.0), kind.hp, Routine.Stand).also { it.heading = 0.0 }
            val world = World(seed = 1, size = Size(100.0, 300.0), soldier = Soldier(0, Vec2(50.0, 250.0), 100.0), nextId = 100, foes = listOf(foe))
            val rules = Rules.BASE.withMinds().with(Stage.FIRE) { if (it.tick == 5L) shootAt(it, it.soldier, Weapon.PISTOL, foe, chance = 0.0) }
            // A machine gunner turns only 60 degrees a second.
            val seconds = if (kind == FoeKind.MACHINEGUN) 4 else 1
            var turned: Long? = null
            repeat(seconds * TICKS_PER_SECOND + 1) {
                rules.step(world, Input())
                if (turned == null && abs(turn(foe.heading, PI)) < 0.3) turned = world.tick - 5
            }
            assertTrue(turned != null && turned!! <= seconds * TICKS_PER_SECOND, "$kind turned after $turned ticks")
        }
    }
}
