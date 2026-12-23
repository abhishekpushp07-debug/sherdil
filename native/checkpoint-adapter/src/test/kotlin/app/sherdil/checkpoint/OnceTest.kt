package app.sherdil.checkpoint

import app.sherdil.checkpoint.SmallNight.place
import app.sherdil.checkpoint.SmallNight.play
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.NightEvent
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.devices
import app.sherdil.rules.Input
import app.sherdil.save.Claim
import app.sherdil.save.assertSameWorld
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** What can be used or won only once. The mission is the real one, and only its codec stands in. */
class OnceTest {
    @TempDir
    lateinit var folder: File

    @Test
    fun `Once · a device that was placed before the save stays spent and stays where it is`() {
        val live = SmallNight.start()
        assertContains(live.place(SmallNight.SPOT), NightEvent.DevicePlaced(SmallNight.SPOT))
        val loaded = savedAndOpened(SmallNight.scenario, live)

        assertSameWorld(live, loaded)
        assertEquals(1, loaded.soldier.devices)
        assertEquals(emptyList(), loaded.play(100, Input(take = SmallNight.SPOT)).filterIsInstance<NightEvent>())
        assertEquals(1, loaded.soldier.devices)
        assertEquals(listOf(SpotState.ARMED, SpotState.EMPTY), Night.of(loaded).spots)
        loaded.play(1)
        assertContains(loaded.place(SmallNight.OTHER_SPOT), NightEvent.StepDone("plant"))
        assertEquals(0, loaded.soldier.devices)
    }

    @Test
    fun `Once · a step that he finishes again from the same checkpoint pays only the first time`() {
        val profiles = ProfileStore(DiskFiles(folder))
        profiles.begin(attempt = 5)
        val checkpoint = SmallNight.start().also { it.place(SmallNight.SPOT) }

        val paid = List(3) {
            val world = savedAndOpened(SmallNight.scenario, checkpoint)
            val done = world.place(SmallNight.OTHER_SPOT).filterIsInstance<NightEvent.StepDone>().single()
            ProfileStore(DiskFiles(folder)).claim(Claim(attempt = 5, done.step)).size
        }
        assertEquals(listOf(1, 0, 0), paid)
    }
}
