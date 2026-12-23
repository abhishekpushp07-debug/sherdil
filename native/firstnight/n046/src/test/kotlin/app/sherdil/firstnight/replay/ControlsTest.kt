package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.rules.DropPack
import app.sherdil.rules.FireMode
import app.sherdil.rules.Input
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.fingerprint
import app.sherdil.save.LogReading
import app.sherdil.save.Played
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ControlsTest {
    private val still = Input(holdFire = true)

    /** Every tick has the same controls when it is played again, and the log keeps only these ticks. */
    private fun assertSame(ticks: Int, kept: List<Long>, touch: (Long) -> Input) {
        val live = mutableListOf<Input>()
        val attempt = FirstNight.attempt(seed = 7)
        val log = attempt.record(seen = { live += it.lastControls }, touches = (0L until ticks).map(touch).iterator())
        assertEquals((0L until ticks).map(touch), live)
        val again = mutableListOf<Input>()
        val read = assertIs<LogReading.Opened>(logs.read(logs.write(log))).log
        val played = assertIs<Played.Done>(FirstNight.mission.play(logs, read) { again += it.lastControls })
        assertEquals(live, again)
        assertEquals(kept, log.inputs.map { it.first })
        assertEquals(attempt.world.fingerprint(), played.world.fingerprint())
    }

    @Test
    fun `Replay · every control he can use is in the log, for exactly its one tick`() {
        // Each differs from the ticks beside it in one control only.
        for (press in listOf(
            still.copy(mx = 1.0), still.copy(my = 1.0), still.copy(sprint = true), still.copy(stance = Stance.PRONE), Input(),
            still.copy(tap = 1), still.copy(mode = FireMode.entries.last()), still.copy(swap = Slot.KHUKRI), still.copy(reload = true),
            still.copy(drop = true), still.copy(take = 301), still.copy(tie = true), still.copy(aad = true), still.copy(blind = true),
            still.copy(roll = true), still.copy(climb = true), still.copy(dropPack = DropPack("bandage", 1)),
            // All of them on one tick.
            Input(0.5, -0.5, true, Stance.CROUCH, false, 1, FireMode.entries.last(), Slot.SIDE, true, true, 301, true, true, true, true, true, DropPack("bandage", 1)),
        )) assertSame(20, listOf(0, 9, 10)) { if (it == 9L) press else still }
    }

    @Test
    fun `Replay · a button held for two minutes stays down until he lets go`() =
        assertSame(3700, listOf(0, 40, 3640)) { if (it in 40L..<3640L) still.copy(aad = true) else still }
}
