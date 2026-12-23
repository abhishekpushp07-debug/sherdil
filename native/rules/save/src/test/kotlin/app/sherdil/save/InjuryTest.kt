package app.sherdil.save

import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Cause
import app.sherdil.rules.Digest
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.addToBag
import app.sherdil.rules.applyHit
import app.sherdil.rules.heal
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The bag, the armour, the wound and heal() are real. The rules have no bandaging yet, so the dressing stands in for it,
 * and this must run again on the real one.
 */
class InjuryTest {
    /** The bandage is gone as soon as he opens it, and its healing comes in over two seconds. */
    private class Dressing(var ticksLeft: Int = 60) : Part {
        override fun copy() = Dressing(ticksLeft)
        override fun digest(into: Digest) = into.add(ticksLeft)
    }

    private object DressingCodec : PartCodec<Dressing> {
        override val name = "dressing"
        override val version = 1
        override fun write(part: Dressing, to: SaveWriter) = to.int(part.ticksLeft)
        override fun read(from: SaveReader, version: Int) = Dressing(from.int())
    }

    private val rules = Rules.BASE.with(Stage.ITEMS) { world ->
        val dressing = world.parts["dressing"] as Dressing
        if (dressing.ticksLeft > 0) {
            dressing.ticksLeft--
            heal(world.soldier, amount = 0.5, limit = 100.0)
        }
    }

    @Test
    fun `Injury · a half used bandage goes on healing after loading, and only one is spent`() {
        val live = range().copy(foes = emptyList()).world(seed = 7)
        val soldier = live.soldier
        addToBag(soldier, "bandage", 3)
        soldier.vest = Armour(ArmourLevel.ONE, left = 100.0)
        applyHit(live, Hit(soldier.id, damage = 80.0, Cause.BLAST, soldier.pos, by = null))
        val hurt = soldier.hp
        soldier.bag.single().count--
        live.parts["dressing"] = Dressing()
        repeat(25) { rules.step(live, Input()) }

        val records = Records(RULES, { Place(range()) }, listOf(DressingCodec))
        val loaded = records.opened(records.save(live)).world
        assertEquals(hurt + 12.5, loaded.soldier.hp)
        assertEquals(76.0, loaded.soldier.vest?.left)
        assertEquals(hurt, loaded.soldier.lowestHp)

        repeat(50) {
            for (world in listOf(live, loaded)) rules.step(world, Input())
            assertSameWorld(live, loaded)
        }
        assertEquals(hurt + 30, loaded.soldier.hp)
        assertEquals(2, loaded.soldier.bag.single().count)
    }
}
