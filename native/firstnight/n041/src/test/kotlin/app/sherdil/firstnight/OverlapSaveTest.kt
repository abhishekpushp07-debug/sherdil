package app.sherdil.firstnight

import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.firstnight.loss.LossCodec
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import app.sherdil.save.Capture
import app.sherdil.save.Reading
import app.sherdil.save.Records
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The game is closed while one spot is still open and the attack is already running. */
class OverlapSaveTest {
    private val mission = chowki7()
    private val records = Records(1, { mission.place() }, listOf(SensesCodec, MindsCodec, SquadsCodec, LossCodec, NightCodec(mission)), SittingCodec)

    /** Through the bytes of a real save, and never through memory. */
    private fun Played.reopened(): Attempt {
        val captured = records.capture(world, 1, 1, attempt.sitting)
        val opened = assertIs<Reading.Opened>(records.read(records.write(assertIs<Capture>(captured, "$captured"))))
        return Attempt(mission, Rules.BASE, opened.world, assertIs<Sitting>(opened.sitting), slot = attempt.slot)
    }

    /** One device is down, and the attack has been running for this many ticks. */
    private fun overlap(ticks: Int) = Played().prepared().also {
        it.hold(ChowkiId.WEST_SPOT, 60)
        it.waitUntil(checkNotNull(it.night.arrived) + 1801)
        it.waitUntil(checkNotNull(it.night.pressure) + ticks)
    }

    private fun assertSameNight(played: Played, opened: World) {
        val night = Night.of(opened)
        assertEquals(listOf(SpotState.ARMED, SpotState.EMPTY), night.spots.toList())
        assertEquals(played.night.pressure, night.pressure)
        assertEquals(1, opened.soldier.devices)
        assertEquals(played.attempt.view(), opened.nightView())
        assertEquals(played.world.fingerprint(), opened.fingerprint())
    }

    @Test
    fun `Overlap save · the open spot, the device in his bag and the exact time come back, and the night goes on the same`() {
        for (ticks in listOf(1, 100, 101, 6299, 6300, 6400)) {
            val played = overlap(ticks)
            val opened = played.reopened()
            assertSameNight(played, opened.world)
            repeat(200) {
                played.step()
                opened.step(Input(holdFire = true))
                assertEquals(played.world.fingerprint(), opened.world.fingerprint(), "Saved after $ticks ticks, tick ${opened.world.tick}")
            }
        }
    }

    @Test
    fun `Overlap save · a device that went off stays spent after the save, whoever crosses then`() {
        val played = overlap(100)
        val spot = played.night.plant.spots[0]
        val inFront = spot.at + Vec2(-2.5, -4.33)
        played.world.addFoe(FoeKind.BANDOOKCHI, inFront)
        played.hold(null, 5)
        assertEquals(1, played.ticksOf(NightEvent.DeviceFired(spot.id)).size)

        val opened = played.reopened()
        assertEquals(listOf(SpotState.SPENT, SpotState.EMPTY), Night.of(opened.world).spots.toList())
        val second = opened.world.addFoe(FoeKind.BANDOOKCHI, inFront)
        repeat(30) {
            opened.step(Input(holdFire = true))
            assertEquals(emptyList(), opened.world.events.filterIsInstance<NightEvent.DeviceFired>())
        }
        assertEquals(FoeKind.BANDOOKCHI.hp, opened.world.foe(second)?.hp)
    }
}
