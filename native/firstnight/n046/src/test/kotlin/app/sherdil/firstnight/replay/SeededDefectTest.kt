package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.shootAt
import app.sherdil.save.Played
import app.sherdil.save.describe
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Rules with one fault each, against the tape of the won night. The sweep must name the tick, the field and both values. */
class SeededDefectTest {
    private val night = FirstNight.mission

    private data class Field(val name: String, val here: String?, val there: String?)
    private class Found(val tick: Long, val fields: List<Field>)

    private fun play(rules: Rules, afterTick: (World) -> Unit) = assertIs<Played.Done>(night.play(logs, won.log, rules = rules, afterTick = afterTick))

    /** The first tick after which the two rules made different worlds, and every field that differs then. */
    private fun sweep(faulty: Rules): Found? {
        val prints = mutableListOf<String>()
        play(FirstNight.rules) { prints += it.fingerprint() }
        var tick: Long? = null
        play(faulty) { if (tick == null && prints.getOrNull(it.tick.toInt() - 1) != it.fingerprint()) tick = it.tick }
        val found = tick ?: return null
        fun fields(rules: Rules): Map<String, String> {
            var lines = emptyList<String>()
            play(rules) { if (it.tick == found) lines = describe(it) }
            return lines.associate { line -> line.split(" = ", " is ", limit = 2).let { it[0] to it.getOrElse(1) { "" } } }
        }
        val (here, there) = fields(FirstNight.rules) to fields(faulty)
        return Found(found, (here.keys + there.keys).filter { here[it] != there[it] }.map { Field(it, here[it], there[it]) })
    }

    /** The marks in the tape say so too, at the end of the step in which it happened. */
    private fun assertRefuted(faulty: Rules, tick: Long) =
        assertEquals(won.ends.first { it.tick >= tick }.tick, play(faulty) { }.wrong?.tick)

    private fun firstTick(what: (World) -> Boolean): Long {
        var tick: Long? = null
        play(FirstNight.rules) { if (tick == null && what(it)) tick = it.tick }
        return assertNotNull(tick)
    }

    @Test
    fun `Defect · the same rules twice differ nowhere`() = assertNull(sweep(FirstNight.rules))

    @Test
    fun `Defect · a magazine that costs his reserve nothing is found on the tick on which it is in, with both numbers`() {
        var before = 0
        var numbers: Pair<String, String>? = null
        var done = false
        val faulty = FirstNight.rules.with(Stage.INPUT) {
            before = it.soldier.ammo[Calibre.MM556]
            if (it.tick == 0L) done = false
        }.with(Stage.FIRE) {
            if (!done && it.events.any { event -> event is Event.ReloadDone }) {
                val after = it.soldier.ammo[Calibre.MM556]
                numbers = "$after" to "$before"
                it.soldier.ammo.add(Calibre.MM556, before - after)
                done = true
            }
        }
        val found = assertNotNull(sweep(faulty))
        assertEquals(firstTick { world -> world.events.any { it is Event.ReloadDone } }, found.tick)
        assertRefuted(faulty, found.tick)
        val field = found.fields.single()
        assertEquals("world.soldier.ammo.rounds[${Calibre.MM556.ordinal}]" to assertNotNull(numbers), field.name to (field.here to field.there))
        assertNotEquals(field.here, field.there)
    }

    @Test
    fun `Defect · one shot too many of an enemy is found on its tick`() {
        var done = false
        val faulty = FirstNight.rules.with(Stage.INPUT) { if (it.tick == 0L) done = false }.with(Stage.FIRE) { world ->
            val shot = world.events.filterIsInstance<Event.Shot>().find { it.who != world.soldier.id }
            if (!done && shot != null) {
                shootAt(world, checkNotNull(world.foe(shot.who)), Weapon.AK, world.soldier, chance = 0.0)
                done = true
            }
        }
        val found = assertNotNull(sweep(faulty))
        assertEquals(firstTick { world -> world.events.any { it is Event.Shot && it.who != world.soldier.id } }, found.tick)
        assertRefuted(faulty, found.tick)
        // It missed and cost him no round. It used up luck, and it passed as close as the real one: his aim and his nerve suffer twice.
        val (luck, near) = found.fields.partition { it.name == "world.rng.state" }
        assertEquals(1, luck.size)
        assertEquals(listOf("world.soldier.guns[0].bloom", "world.parts[3].value.strains[0].value.value"), near.map { it.name })
        for (field in near) assertEquals(2 * checkNotNull(field.here).toDouble(), checkNotNull(field.there).toDouble(), field.name)
    }
}
