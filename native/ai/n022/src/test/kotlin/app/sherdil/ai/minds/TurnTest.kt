package app.sherdil.ai.minds

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

/** How fast men turn. Walking round behind a slow one is a choice the player has. */
class TurnTest {
    private fun world(kind: FoeKind) = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
        .also { it.addFoe(kind, Vec2(20.0, 20.0)) }

    /** Degrees he turned in each of so many ticks. He stands guard towards the south and begins with a look to the north. */
    private fun World.turns(ticks: Int, rules: Rules = RULES): List<Int> = List(ticks) {
        val before = foes[0].heading
        play(1, rules)
        // Only the size matters, because half a turn may go either way round.
        Math.round(abs(foes[0].heading - before) * 180 / PI).toInt()
    }

    private fun turning(kind: FoeKind) = world(kind).also {
        it.play()
        it.mind().facing = 3.0
    }

    @Test
    fun `Turns · a machine gunner turns at a quarter of the speed of the others`() {
        for (kind in FoeKind.entries) {
            assertEquals(List(10) { if (kind == FoeKind.MACHINEGUN) 2 else 8 }, turning(kind).turns(10), "$kind")
        }
    }

    @Test
    fun `Turns · a pinned man turns at half his speed for as long as he is pinned`() {
        for ((kind, speed) in listOf(FoeKind.BANDOOKCHI to 8, FoeKind.MACHINEGUN to 2)) {
            val world = turning(kind)
            val pinned = RULES.with(Stage.AI) { world.mind().pinned = true }
            assertEquals(speed, world.turns(1, pinned).single(), "He had turned before the rounds came")
            assertEquals(List(5) { speed / 2 }, world.turns(5, pinned))
            assertEquals(listOf(speed / 2, speed, speed), world.turns(3))
        }
    }

    @Test
    fun `Turns · a later phase that turns a pinned man turns him just as slowly`() {
        val world = turning(FoeKind.BANDOOKCHI)
        fun aims(pins: Boolean) = RULES.with(Stage.AI) {
            world.mind().taken = true
            face(world, world.foes[0], 3.0)
        }.with(Stage.AI) { if (pins) world.mind().pinned = true }
        world.play(1, aims(pins = true))
        assertEquals(List(5) { 4 }, world.turns(5, aims(pins = true)))
        assertEquals(listOf(4, 8), world.turns(2, aims(pins = false)))

        // The pin may also come first in the same tick.
        val pinnedFirst = RULES.with(Stage.AI) { world.mind().pinned = true }.with(Stage.AI) {
            world.mind().taken = true
            face(world, world.foes[0], 3.0)
        }
        assertEquals(listOf(4, 4), world.turns(2, pinnedFirst))
    }

    @Test
    fun `Turns · a man who runs for an exit is not slow for ever`() {
        val world = turning(FoeKind.BANDOOKCHI)
        world.mind().pinned = true
        world.play()
        world.mind().out = true
        val runs = RULES.with(Stage.AI) { face(world, world.foes[0], 3.0) }
        assertEquals(listOf(8, 8), world.turns(2, runs))

        // N022 does not note any more where such a man looks when a tick begins, and he still turns on from tick to tick.
        world.mind().out = false
        world.foes[0].surrendered = true
        assertEquals(List(5) { 8 }, world.turns(5, runs))
    }

    @Test
    fun `Turns · who is turned by two rules in one tick turns once, the way the last one wants`() {
        fun aims(first: Double, last: Double) = RULES.with(Stage.AI) {
            it.mind().taken = true
            face(it, it.foes[0], first)
        }.with(Stage.AI) { face(it, it.foes[0], last) }
        assertEquals(List(5) { 8 }, turning(FoeKind.BANDOOKCHI).turns(5, aims(3.0, 3.0)))

        fun after(rules: Rules) = turning(FoeKind.BANDOOKCHI).also { it.play(1, rules) }.foes[0].heading
        assertEquals(after(aims(-1.5, -1.5)), after(aims(1.5, -1.5)))
    }

    @Test
    fun `Turns · turning round slowly is not being stuck`() {
        val world = world(FoeKind.MACHINEGUN)
        val rules = Rules.BASE.with(Stage.AI, minds(::walkTo)).with(Stage.AI) { world.mind().pinned = true }
        world.play(1, rules)
        world.mind().enter(State.Lost(Vec2(20.0, 30.0)))
        world.watch(179, rules = rules) { assertEquals(false, world.mind().there, "He gave up while he was still turning") }
    }
}
