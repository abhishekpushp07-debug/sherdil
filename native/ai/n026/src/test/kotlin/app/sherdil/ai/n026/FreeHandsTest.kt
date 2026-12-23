package app.sherdil.ai.n026

import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.NoHealing
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.reloadTicks
import kotlin.test.Test
import kotlin.test.assertEquals

/** He has two hands: he ties, or he loads, or he heals, or he changes guns. */
class FreeHandsTest {
    private val rules = Rules.BASE.withMorale()

    /** A prisoner a metre away, and a gun with this many rounds in his hand. */
    private fun scene(weapon: Weapon, rounds: Int): World =
        Scenario("hands", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0)).world(7, Options(autoReload = true)).also { world ->
            for (slot in listOf(Slot.LONG0, Slot.LONG1, Slot.SIDE)) world.soldier[slot] = null
            world.soldier[Slot.LONG0] = world.newGun(weapon).also { it.rounds = rounds }
            world.soldier.hand = Slot.LONG0
            weapon.calibre!!.let { world.soldier.ammo.add(it, it.carry) }
            world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 49.0)))!!.surrendered = true
        }

    /** Plays this many ticks with the same input. Answers with everything that was said of his reloads. */
    private fun World.hold(ticks: Int, input: Input = Input(tie = true)) = (1..ticks).flatMap {
        rules.step(this, input)
        events.filter { it is Event.ReloadStarted || it is Event.ReloadCancelled || it is Event.ReloadDone || it is Event.ReloadMid }
    }

    /** The tick in which he is tied, counted from one. */
    private fun World.tiedAfter(ticks: Int) = (1..ticks).find {
        rules.step(this, Input(tie = true))
        events.any { it is Tied }
    }

    @Test
    fun `Morale · a reload ends when he begins to tie, and he keeps his rounds`() {
        val world = scene(Weapon.INSAS, rounds = 5)
        assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), world.hold(20, Input(reload = true)))
        val left = world.soldier.ammo[Weapon.INSAS.calibre!!]
        assertEquals(listOf<Event>(Event.ReloadCancelled(Weapon.INSAS)), world.hold(59))
        assertEquals(1, world.foes.size)
        assertEquals(1, world.tiedAfter(1))
        assertEquals(5 to left, world.soldier.gun!!.rounds to world.soldier.ammo[Weapon.INSAS.calibre!!])
    }

    @Test
    fun `Morale · with an empty gun he ties without a word of a reload, and loads afterwards`() {
        for (asks in listOf(false, true)) {
            val world = scene(Weapon.INSAS, rounds = 0)
            assertEquals(emptyList(), world.hold(60, Input(tie = true, reload = asks)), "The player asks for a reload: $asks")
            assertEquals(0, world.foes.size)
            assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), world.hold(1))
        }
    }

    @Test
    fun `Morale · a belt past its middle is finished first`() {
        val world = scene(Weapon.LMG, rounds = 5)
        val total = reloadTicks(Weapon.LMG)
        world.hold(1, Input(reload = true))
        world.hold(total * 2 / 3, Input())
        val left = world.soldier.action!!.ticksLeft
        assertEquals(left + 59, world.tiedAfter(total + 60), "He ties for two seconds from the tick in which the belt is in")
        assertEquals(Weapon.LMG.magazine, world.soldier.gun!!.rounds)
    }

    @Test
    fun `Morale · tying begins when the other gun is in his hand`() {
        val world = scene(Weapon.INSAS, rounds = 5)
        world.soldier[Slot.SIDE] = world.newGun(Weapon.PISTOL)
        world.hold(30)
        world.hold(1, Input(tie = true, swap = Slot.SIDE))
        val left = (world.soldier.action as Action.Swap).ticksLeft
        assertEquals(left + 59, world.tiedAfter(200), "What he had tied before does not count")
        assertEquals(Slot.SIDE, world.soldier.hand)
    }

    @Test
    fun `Morale · nothing ends his reload while nobody is there to tie`() {
        val world = scene(Weapon.INSAS, rounds = 5)
        world.foes[0].pos = Vec2(50.0, 45.0)
        world.hold(1, Input(reload = true))
        assertEquals(true, Event.ReloadDone(Weapon.INSAS) in world.hold(reloadTicks(Weapon.INSAS)))
        world.soldier.gun!!.rounds = 0
        assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), world.hold(1))
    }

    /** Everything that was said of his healing and his reloads in this many ticks. */
    private fun World.hands(ticks: Int, input: Input) = (1..ticks).flatMap {
        rules.step(this, input)
        events.filter {
            it is Event.HealStarted || it is Event.HealEnded || it is Event.HealRefused ||
                it is Event.ReloadStarted || it is Event.ReloadCancelled
        }
    }

    private fun World.hurtWithBandages(count: Int) = apply {
        soldier.hp = 50.0
        addToBag(soldier, "bandage", count)
    }

    private val World.bandages get() = soldier.bag.filter { it.itemId == "bandage" }.sumOf { it.count }

    @Test
    fun `Morale · healing ends when he begins to tie, and he keeps the health he gained`() {
        val world = scene(Weapon.INSAS, rounds = 5).hurtWithBandages(2)
        assertEquals(listOf<Event>(Event.HealStarted("bandage", 120)), world.hands(60, Input(heal = true)))
        val gained = world.soldier.hp
        assertEquals(57.5, gained, 1e-9)
        assertEquals(60, world.tiedAfter(60), "The tie counts from its first tick")
        assertEquals(null, world.soldier.action)
        // Healing gives its share before he ties, so the first tick still counts.
        assertEquals(gained + 0.125, world.soldier.hp, 1e-9)
        assertEquals(1, world.bandages, "The one he had begun is gone")
    }

    @Test
    fun `Morale · a press of heal while he ties is refused and costs him nothing`() {
        for (rounds in listOf(5, 0)) for (first in listOf(true, false)) {
            val world = scene(Weapon.INSAS, rounds).hurtWithBandages(1)
            if (!first) assertEquals(emptyList(), world.hands(20, Input(tie = true)))
            val name = "Rounds: $rounds, pressed in the first tick: $first"
            val refused = listOf<Event>(Event.HealRefused(NoHealing.BUSY))
            assertEquals(refused, world.hands(if (first) 60 else 40, Input(tie = true, heal = true)), name)
            assertEquals(0, world.foes.size, name)
            assertEquals(50.0 to 1, world.soldier.hp to world.bandages, name)
            // Held on after the knot it is still the same press.
            assertEquals(emptyList(), world.hands(1, Input(tie = true, heal = true)).filter { it is Event.HealStarted }, name)
            world.hands(1, Input())
            assertEquals(true, Event.HealStarted("bandage", 120) in world.hands(1, Input(heal = true)), name)
        }
    }

    @Test
    fun `Morale · a press of heal hides only what began in that tick, and not the end of an older reload`() {
        val world = scene(Weapon.INSAS, rounds = 5).hurtWithBandages(1)
        world.hands(20, Input(reload = true))
        assertEquals(
            listOf(Event.ReloadCancelled(Weapon.INSAS), Event.HealRefused(NoHealing.BUSY)),
            world.hands(1, Input(tie = true, heal = true)),
        )
        assertEquals(1, world.bandages)
    }
}
