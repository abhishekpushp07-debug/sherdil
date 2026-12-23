package app.sherdil.save

import app.sherdil.rules.Calibre
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

private const val ROUNDS = 3L
private const val NOTHING = 77L

/** The fingers that were on the screen when the game stopped do nothing in the next session, and new ones work at once. */
class ResumeTest {
    /** Rounds lie beside him, and he has room for them. */
    private val yard = range().copy(items = listOf(ScenarioItem(ROUNDS, "ammo_${Calibre.MM556.id}_ball", Vec2(31.5, 110.0), count = 30)), foes = emptyList())
    private val records = records(scenario = yard)

    private fun start() = yard.world(seed = 7).also { it.soldier.ammo.take(Calibre.MM556, 60) }
    private fun World.play(vararg inputs: Input) = inputs.forEach { Rules.BASE.step(this, it) }

    /** Saved and opened, as the player finds it when he goes on. */
    private fun World.resumed() = records.opened(records.save(this)).world.also { it.forgetFingers() }

    @Test
    fun `Resume · a stick from before does not move him, and he keeps his gun`() {
        val live = start().also { it.play(Input(my = -1.0, take = NOTHING)) }
        val resumed = live.resumed()
        val fingers = resumed.forgetFingers()
        val gun = assertNotNull(resumed.soldier.gun)

        repeat(60) { resumed.play(fingers.input(Input())) }
        assertEquals(live.soldier.pos, resumed.soldier.pos)
        assertEquals(listOf(ROUNDS), resumed.items.map { it.id })
        assertEquals(gun, resumed.soldier.gun)
    }

    @Test
    fun `Resume · a new press works on the first tick, although the same button was down when the game stopped`() {
        val resumed = start().also { it.play(Input(take = NOTHING)) }.resumed()
        resumed.play(resumed.forgetFingers().input(Input(take = ROUNDS)))
        assertEquals(emptyList(), resumed.items)

        // He pressed drop with empty hands, and has a gun by the time he goes on.
        val dropper = start()
        val (hand, gun) = dropper.soldier.hand to dropper.soldier.gun
        dropper.soldier[hand] = null
        dropper.play(Input(drop = true))
        dropper.soldier[hand] = gun
        val again = dropper.resumed()
        again.play(Input(drop = true))
        assertEquals(Input(drop = true), dropper.lastControls)
        assertNotNull(again.items.last().gun)
    }

    @Test
    fun `Resume · the first full push runs, whether he had let go of the stick when the game stopped or not`() {
        val push = Input(my = -1.0)
        for ((before, after) in listOf(listOf(push, Input()) to listOf(push), listOf(push) to listOf(Input(), push))) {
            val live = start().also { it.play(*before.toTypedArray()) }
            val resumed = live.resumed()
            for (world in listOf(live, resumed)) world.play(*after.toTypedArray())
            assertEquals(Gait.SPRINT, live.soldier.gait)
            assertEquals(Gait.RUN, resumed.soldier.gait)
        }
    }

    @Test
    fun `Resume · he can save again before the first tick`() {
        assertIs<Capture>(records.capture(start().also { it.play(Input(my = -1.0)) }.resumed(), attempt = 1, step = 1))
    }
}
