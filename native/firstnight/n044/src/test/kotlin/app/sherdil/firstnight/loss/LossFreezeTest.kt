package app.sherdil.firstnight.loss

import app.sherdil.rules.Cause
import app.sherdil.rules.FoeKind
import app.sherdil.rules.GameClock
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

private const val FOE = 1L
private const val BANDAGE = 2L

/** Three seconds, in which each request below can finish. A reload takes the longest. */
private const val LONG_ENOUGH = 90

/** Hurt and with a gun that is not full, a bandage at his feet and a man in range. */
private fun field() = Scenario(
    id = "field",
    size = Size(60.0, 60.0),
    soldier = Vec2(30.0, 30.0),
    items = listOf(ScenarioItem(BANDAGE, "bandage", Vec2(30.5, 30.0))),
    foes = listOf(ScenarioFoe(FOE, FoeKind.BANDOOKCHI, Vec2(30.0, 15.0))),
).world(seed = 7).also {
    it.soldier.hp = 40.0
    it.soldier.gun!!.rounds = 5
}

/** The controls have no button for healing yet, so a rule heals him while he asks to stand behind cover. */
private val rules = Rules.BASE
    .with(Stage.ITEMS) { if (it.controls.aad) it.soldier.hp = minOf(Player.HP, it.soldier.hp + 1) }
    .withLossRecord { null }

private val idle = Input(holdFire = true)
private val requests = mapOf(
    "movement" to idle.copy(mx = 1.0),
    "healing" to idle.copy(aad = true),
    "pickup" to idle.copy(take = BANDAGE),
    "a shot" to Input(tap = FOE),
    "a reload" to idle.copy(reload = true),
    "a swap" to idle.copy(swap = Slot.SIDE),
    "a drop" to idle.copy(drop = true),
)

/** The two ways to lose. After the second he still stands and could act. */
private val losses = mapOf<String, (World) -> Unit>(
    "his fall" to { applyHit(it, Hit(it.soldier.id, 1000.0, Cause.BLADE, Vec2(30.0, 29.0), by = null)) },
    "the loss of the post" to { it.status = Status.LOST; it.events += PostLost(Post(90, "Signal hut", 0.0, 250.0)) },
)

class LossFreezeTest {
    @Test
    fun `Loss freeze · nothing he asks for changes a lost night, though each changes a living one`() {
        for ((way, lose) in losses) for ((name, request) in requests) {
            val losing = rules.with(Stage.DAMAGE) { if (it.tick == 3L) lose(it) }
            val lost = field()
            repeat(4) { losing.step(lost, idle) }
            assertEquals(Status.LOST, lost.status)
            val fingerprint = lost.fingerprint()
            val events = lost.events.toList()
            val report = lost.lossReport(0.0)

            repeat(LONG_ENOUGH) { losing.step(lost, request) }
            GameClock(losing, lost).advance(1_000_000_000, request) { error("A tick was played after $way") }
            assertEquals(fingerprint, lost.fingerprint(), "$name after $way")
            assertEquals(events, lost.events)
            assertEquals(report, lost.lossReport(0.0))

            // The same request in the same field, when nothing has ended the run.
            val (asking, waiting) = List(2) { field().also { world -> repeat(4) { rules.step(world, idle) } } }
            repeat(LONG_ENOUGH) {
                rules.step(asking, request)
                rules.step(waiting, idle)
            }
            assertNotEquals(waiting.result(), asking.result(), "$name does nothing in a living field")
        }
    }

    /** What the request is meant to change. The controls themselves are left out, because they always differ. */
    private fun World.result() = listOf(
        soldier.pos, soldier.hp, items.map { it.itemId to it.pos }, soldier.hand, soldier.bag.map { it.itemId to it.count },
        Slot.entries.map { slot -> soldier[slot]?.let { it.weapon to it.rounds } }, foe(FOE)?.hp,
    )
}
