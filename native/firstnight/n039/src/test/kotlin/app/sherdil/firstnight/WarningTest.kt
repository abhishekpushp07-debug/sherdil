package app.sherdil.firstnight

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.MoraleCodec
import app.sherdil.ai.n027.DirectorCodec
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.firstnight.loss.LossCodec
import app.sherdil.rules.Input
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.addToBag
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.save.Capture
import app.sherdil.save.Reading
import app.sherdil.save.Records
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Decision 81: the player sees and hears it coming when men set out to burn the hut. The marker calls him out of the
 * trench only when it burns. The cases name events, words and fields by their text.
 */
class WarningTest {
    private val trench = Vec2(84.0, 114.0)

    /** The attack begins with the next tick, only this group comes, and he idles far away and cannot fall. */
    private fun night(group: Int, wasInTrench: Boolean = true) = Attempt(chowki7().run {
        copy(steps = steps.map { step -> if (step is Step.Defend) step.copy(probes = step.probes.mapIndexed { index, it -> if (index == group) it else it.copy(enters = ticks(220), advances = ticks(220)) }) else step })
    }, NIGHT_RULES, seed = 5).apply {
        world.foes.clear()
        world.soldier.pos = Vec2(20.0, 20.0)
        world.soldier.hp = 1e9
        with(Night.of(world)) {
            arrived = 0
            spotStates.fill(SpotState.SPENT)
            this.wasInTrench = wasInTrench
        }
    }

    private val log = mutableListOf<Pair<Long, String>>()
    private fun Attempt.next() {
        assertEquals(Status.PLAYING, world.status)
        step(Input(holdFire = true))
        world.events.filterIsInstance<NightEvent>().mapTo(log) { world.tick to "$it" }
    }

    private fun Attempt.play(seconds: Int, each: () -> Unit = {}) = repeat(ticks(seconds)) {
        next()
        each()
    }

    private fun Attempt.until(what: String, done: () -> Boolean) {
        repeat(ticks(209)) { if (done()) return else next() }
        error("$what never came")
    }

    private val Attempt.word get() = view().word?.key
    private val Attempt.health get() = assertNotNull(view().hutHealth)
    private fun ticksOf(event: String) = log.filter { it.second.startsWith(event) }.map { it.first }

    /** The hut keeps 60 health, so it still burns and does not burn down. */
    private fun Attempt.spareTheHut() = with(Night.of(world)) { hutLoss = minOf(hutLoss, 300) }

    private fun Attempt.burners() = Night.of(world).run { orders.filter { (id, order) -> isAtHut(order) && world.foe(id) != null }.keys.toList() }

    @Test
    fun `Warning · when two men of a group are sent to the hut, one event and the picture name them`() {
        val attempt = night(group = 2)
        attempt.until("The order") { attempt.burners().size == 2 }
        val men = attempt.burners()
        assertEquals(1, ticksOf("BurnersSent").size, "$log")
        assertTrue(men.all { "$it" in log.last().second }, "$log")
        assertTrue("burners=$men" in "${attempt.view()}")
    }

    @Test
    fun `Warning · he hears and reads that they come at least 8 s before the first damage, and the marker leads to that side of the hut when it burns`() {
        for (group in 0..2) {
            log.clear()
            val attempt = night(group)
            attempt.until("The warning of group $group") { attempt.word == "night.hut_threat" }
            val warned = attempt.world.tick
            assertEquals(listOf(warned), ticksOf("HutThreatened"))
            // The first of them shouts.
            val shouts = attempt.world.foe(attempt.world.events.filterIsInstance<NightEvent.HutThreatened>().single().men.first())!!
            assertTrue(shouts.hostile && shouts.velocity.length > 0.0)
            assertNull(attempt.view().target, "They only come, so he stays where he is")
            attempt.until("The damage") { attempt.health < 100.0 }
            assertTrue(attempt.world.tick - warned >= ticks(8), "Group $group: only ${attempt.world.tick - warned} ticks")
            assertEquals("night.hut_burns", attempt.word)
            val goal = Night.of(attempt.world).defend.probes[group].goal
            assertTrue(distance(assertNotNull(attempt.view().target), goal) <= 2.0)
            assertEquals(listOf(attempt.world.tick), ticksOf("HutBurning"))
            assertEquals(1, ticksOf("HutThreatened").size)
        }
    }

    @Test
    fun `Warning · the trench wins over men who come, and the fire over the trench, for 5 s after the last damage and then gives way`() {
        val attempt = night(group = 0, wasInTrench = false)
        attempt.until("The shout") { ticksOf("HutThreatened").isNotEmpty() }
        assertEquals("night.trench", attempt.word)
        assertEquals(trench, attempt.view().target)
        attempt.until("The fire") { attempt.word == "night.hut_burns" }
        attempt.play(2)
        attempt.world.foes.clear()
        attempt.play(4)
        assertEquals("night.hut_burns", attempt.word)
        attempt.play(2)
        assertEquals("night.trench", attempt.word)
        assertEquals(trench, attempt.view().target)
        assertEquals(1, ticksOf("HutSafe").size)
    }

    @Test
    fun `Warning · men who come leave the marker on a mark that is still open, and the fire does not`() {
        val attempt = night(group = 0)
        Night.of(attempt.world).spotStates[0] = SpotState.EMPTY
        addToBag(attempt.world.soldier, DEVICE, 1)
        val mark = Night.of(attempt.world).plant.spots[0].at
        attempt.until("The warning") { attempt.word == "night.hut_threat" }
        assertEquals(mark, attempt.view().target)
        attempt.until("The fire") { attempt.word == "night.hut_burns" }
        assertNotEquals(mark, attempt.view().target)
    }

    @Test
    fun `Warning · it does not flicker when the men are driven off and come back at once`() {
        val attempt = night(group = 0)
        attempt.until("The fire") { attempt.word == "night.hut_burns" }
        val target = attempt.view().target
        repeat(4) {
            // A step back from the wall, as if they had ducked, and then to their places again.
            val places = attempt.world.foes.associate { it.id to it.pos }
            for (foe in attempt.world.foes) foe.pos = Vec2(foe.pos.x, foe.pos.y + 9.0)
            attempt.play(3) {
                attempt.spareTheHut()
                assertEquals("night.hut_burns" to target, attempt.word to attempt.view().target)
            }
            for (foe in attempt.world.foes) places[foe.id]?.let { foe.pos = it }
            attempt.play(1) { attempt.spareTheHut() }
        }
        assertEquals(1, ticksOf("HutBurning").size)
        assertEquals(1, ticksOf("HutThreatened").size)
        assertEquals(emptyList(), ticksOf("HutSafe"))
    }

    @Test
    fun `Warning · it is over as soon as the post is safe`() {
        val attempt = night(group = 2)
        attempt.until("The end") {
            attempt.spareTheHut()
            attempt.world.tick >= ticks(208)
        }
        assertEquals("night.hut_burns", attempt.word)
        while (attempt.view().step is Step.Defend) attempt.next().also { attempt.spareTheHut() }
        assertEquals("chowki7_collect", attempt.word)
        assertEquals(1, ticksOf("HutSafe").size)
    }

    @Test
    fun `Warning · a save goes on with it, and it ends on the same tick`() {
        val attempt = night(group = 0, wasInTrench = false)
        attempt.until("The fire") { attempt.word == "night.hut_burns" }
        attempt.world.foes.clear()
        attempt.play(2)
        attempt.world.soldier.hp = 100.0
        val mission = chowki7()
        val records = Records(
            rules = 1, { mission.place() },
            listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec, DirectorCodec, LossCodec, NightCodec(mission)), SittingCodec,
        )
        val bytes = records.write(assertIs<Capture>(records.capture(attempt.world, attempt = 1, step = 1, attempt.sitting)))
        val saved = assertIs<Reading.Opened>(records.read(bytes))
        val opened = Attempt(mission, NIGHT_RULES, saved.world, assertIs<Sitting>(saved.sitting), slot = SaveSlot.CAMPAIGN)
        assertEquals("night.hut_burns", opened.word)
        assertEquals(attempt.view().target, opened.view().target)
        repeat(ticks(5)) {
            // The saved night has all three groups, but none of them is near the hut now.
            for (night in listOf(attempt, opened)) night.step(Input(holdFire = true))
            assertEquals(attempt.word, opened.word)
        }
        assertEquals("night.trench", opened.word)
    }

    @Test
    fun `Warning · both words are there in three languages`() {
        for (key in listOf("night.hut_threat", "night.hut_burns")) {
            val word = assertNotNull(Word.entries.find { it.key == key }, key)
            assertTrue(listOf(word.hinglish, word.hindi, word.english).all { it.isNotBlank() })
        }
    }
}
