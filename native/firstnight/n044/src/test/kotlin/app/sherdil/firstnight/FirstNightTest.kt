package app.sherdil.firstnight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Options
import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import app.sherdil.save.PartCodec
import java.io.File
import java.util.zip.ZipFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FirstNightTest {
    /** Parts of the night that nobody can save yet. The list only ever gets shorter: this one is Night. */
    private val unsaved = setOf("n039")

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
    fun `First night · it is the first mission the home screen lists, and starts under the id it has there`() {
        assertEquals(FirstNight.attempt(seed = 1).world.scenarioId, MISSIONS.first().scenario.id)
        assertEquals(MISSIONS, MISSIONS.distinctBy { it.scenario.id })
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
    fun `First night · every part of it can be saved, except the ones still waiting for their codec`() {
        // A won night to its end, because some parts could come only with the last steps.
        val night = Shelf(FirstNight.attempt(seed = 1))
        val parts = mutableSetOf<String>()
        while (night.playing) {
            night.step()
            parts += night.attempt.world.parts.keys
        }
        assertEquals(Status.WON, night.attempt.world.status)
        val saved = FirstNight.codecs.map { it.name }
        assertEquals(saved.distinct(), saved)
        assertEquals(unsaved, parts - saved.toSet(), "These parts have no codec. Shorten the list when one gets it")
        assertEquals(emptySet(), saved.toSet() - parts, "These codecs are for parts that no night has")
        assertEquals(saved.toSet(), built().map { it.name }.toSet() intersect parts, "A codec exists, but FirstNight does not list it")
    }

    /** Every codec in the game's own classes, found by the end of its name. */
    private fun built(): List<PartCodec<*>> = System.getProperty("java.class.path").split(File.pathSeparator).map(::File).flatMap { place ->
        when {
            place.isDirectory -> place.walk().map { it.relativeTo(place).invariantSeparatorsPath }.toList()
            place.isFile -> ZipFile(place).use { zip -> zip.entries().asSequence().map { it.name }.toList() }
            else -> emptyList()
        }
    }.filter { it.startsWith("app/sherdil/") && it.endsWith("Codec.class") && '$' !in it }
        .map { Class.forName(it.removeSuffix(".class").replace('/', '.')) }
        .mapNotNull { type -> type.fields.find { it.name == "INSTANCE" }?.get(null) as? PartCodec<*> }
}
