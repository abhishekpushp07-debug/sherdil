package app.sherdil.firstnight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Options
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class FirstNightTest {
    @Test
    fun `First night · it plays tick for tick to its end like the night put together by hand`() {
        for (options in listOf(Options(), Options(Difficulty.SHERDIL))) {
            val whole = Shelf(FirstNight.attempt(seed = 1, options, SaveSlot.PRACTICE))
            assertEquals(SaveSlot.PRACTICE to options, whole.attempt.slot to whole.attempt.world.options)
            assertEquals(SaveSlot.CAMPAIGN, FirstNight.attempt(seed = 1).slot)
            val (mission, rules) = nightWithDoor()
            val byHand = Shelf(Attempt(mission, rules, seed = 1, options))
            while (byHand.playing) {
                for (night in listOf(whole, byHand)) night.step()
                assertEquals(byHand.attempt.world.fingerprint(), whole.attempt.world.fingerprint(), "Tick ${byHand.attempt.world.tick}")
            }
            assertTrue(byHand.attempt.world.status != Status.PLAYING, "It never ended")
        }
    }

    @Test
    fun `First night · the home screen lists this very night, with the door`() {
        assertSame(FirstNight.mission, MISSIONS.single())
    }

    @Test
    fun `First night · the only thing on its map that the night of N039 has not is the armoury door`() {
        val map = FirstNight.mission.scenario
        val door = map.cover.single { it.id == ARMOURY_DOOR }
        assertEquals(chowki7(), FirstNight.mission.copy(scenario = map.copy(cover = map.cover - door)))
    }

    @Test
    fun `First night · the careful player wins it`() {
        val nights = (1L..10L).toList().parallelStream().map { seed -> Shelf(FirstNight.attempt(seed)).apply { while (playing) step() } }.toList()
        val won = nights.count { it.attempt.world.status == Status.WON }
        println("SHELF won $won of 10, health ${nights.map { it.attempt.world.soldier.hp.toInt() }}")
        assertTrue(won >= 8, "He wins only $won of 10")
    }

    @Test
    fun `First night · every part of it can be saved, and there is no codec for anything else`() {
        // A won night to its end, because some parts could come only with the last steps.
        val night = Shelf(FirstNight.attempt(seed = 1))
        val parts = mutableListOf<String>()
        while (night.playing) {
            night.step()
            parts += night.attempt.world.parts.keys - parts.toSet()
        }
        assertEquals(Status.WON, night.attempt.world.status)
        assertEquals(parts.sorted(), FirstNight.codecs.map { it.name }.sorted())
    }
}
