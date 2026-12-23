package app.sherdil.checkpoint

import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.DEVICE
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.NightEvent
import app.sherdil.firstnight.SaveSlot
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.devices
import app.sherdil.firstnight.loss.best
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.save.Capture
import app.sherdil.save.Claim
import app.sherdil.save.Mode
import app.sherdil.save.StepSaves
import app.sherdil.save.forgetFingers
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** What he used up or won in the real first night, with its own codecs, after the game was closed and opened again. */
class FirstNightOnceTest {
    @TempDir
    lateinit var folder: File

    private fun profiles() = ProfileStore(disk(folder))
    private fun offer() = CheckpointStore(disk(folder), FirstNight.records, profiles()::open).offer(Difficulty.JAWAN)

    /** The host of one sitting. He is carried from place to place and nobody hurts him, but the mission itself is played. */
    private inner class Sitting(val attempt: Attempt, private val saves: StepSaves) {
        val world get() = attempt.world
        val night get() = Night.of(world)

        fun play(input: Input = Input(), ticks: Int = 1): List<Event> = (1..ticks).flatMap {
            world.soldier.hp = Player.HP
            attempt.step(input.copy(holdFire = true))
            val events = world.events.toList()
            if (world.status == Status.PLAYING) saves.afterTick(world, FirstNight.stepOf(world), attempt.sitting)?.let {
                assertEquals(Saved.Done, CheckpointStore(disk(folder), FirstNight.records, profiles()::open).save(assertIs<Capture>(it)))
            }
            events
        }

        /** Holds the button beside this thing for longer than anything takes, and lets go. */
        fun use(what: Long, at: Vec2): List<Event> {
            world.soldier.pos = at
            return play() + play(Input(take = what), ticks = 100) + play()
        }

        /** The roof is reached only from outside and over the stair. */
        fun climbToTheRoof() {
            val hut = night.defend.hut
            for (at in listOf(hut.foot, hut.stair.run { Vec2(x + w / 2, y + h / 2) })) {
                world.soldier.pos = at
                play()
            }
        }

        /** Whoever attacks falls at once. */
        fun playUntil(step: String) {
            repeat(30_000) {
                if (night.step?.id == step) return
                for (foe in world.foes) foe.hp = 0.0
                play()
            }
            error("$step never began")
        }
    }

    private fun begun(): Sitting {
        profiles().begin(ATTEMPT)
        val attempt = FirstNight.attempt(seed = 7)
        return Sitting(attempt, StepSaves(FirstNight.records, Mode.CAMPAIGN, ATTEMPT, FirstNight.stepOf(attempt.world)))
    }

    /** The game is started again, and he goes on with what is on the disk. */
    private fun opened(): Sitting {
        val found = assertIs<Found.Game>(offer())
        found.world.forgetFingers()
        return Sitting(FirstNight.resume(found.world, found.sitting, SaveSlot.CAMPAIGN), StepSaves(FirstNight.records, Mode.CAMPAIGN, found.header))
    }

    @Test
    fun `First night · devices he placed and the radio he took stay used after a new start, and the won night pays once`() {
        val first = begun()
        first.world.soldier.pos = ARMOURY
        first.play()
        for (id in DEVICES) first.use(id, first.world.items.first { it.id == id }.pos)
        assertEquals(2, first.world.soldier.devices)
        for (spot in first.night.plant.spots) assertTrue(NightEvent.DevicePlaced(spot.id) in first.use(spot.id, spot.at))
        first.playUntil("chowki7_defend")

        val second = opened()
        assertEquals("chowki7_defend", second.night.step?.id)
        assertEquals(0 to emptyList(), second.world.soldier.devices to second.world.items.filter { it.itemId == DEVICE })
        for (spot in second.night.plant.spots) assertEquals(emptyList(), second.use(spot.id, spot.at).filterIsInstance<NightEvent.DevicePlaced>())
        assertTrue(second.night.spots.none { it == SpotState.EMPTY })
        second.playUntil("chowki7_collect")
        val radio = assertNotNull(second.night.radioAt)
        assertTrue(NightEvent.StepDone("chowki7_collect") in second.use(ChowkiId.RADIO, radio))

        val third = opened()
        assertEquals("chowki7_mark" to true, third.night.step?.id to third.night.radioHeld)
        assertEquals(emptyList(), third.use(ChowkiId.RADIO, radio).filterIsInstance<NightEvent>(), "The radio is no longer there")
        val again = opened()
        for (sitting in listOf(third, again)) {
            sitting.climbToTheRoof()
            sitting.use(ChowkiId.FIRE, sitting.night.mark.at)
            assertEquals(Status.WON, sitting.world.status)
        }

        // The host reports the night, the game is started again, and he comes to the same end from the same save.
        val paid = listOf(third, third, again).map { profiles().win(ATTEMPT, "chowki7", assertNotNull(it.attempt.best())) { izzat -> izzat - 1 } }
        assertEquals(listOf(setOf(Claim(ATTEMPT, "chowki7_won")), emptySet(), emptySet()), paid.map { it.pay })
        assertEquals(List(3) { 99 to true }, paid.map { it.izzat to it.counted })
        assertEquals(Found.Nothing, offer())
    }

    private companion object {
        const val ATTEMPT = 5L

        /** The two that lie in the armoury. */
        val DEVICES = listOf(303L, 304L)
    }
}
