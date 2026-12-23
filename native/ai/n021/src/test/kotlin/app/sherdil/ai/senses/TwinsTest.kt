package app.sherdil.ai.senses

import app.sherdil.rules.*
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The check that every phase runs on its own rules must catch every way to cheat, and must not cry wolf. */
class TwinsTest {
    private val honest = Rules.BASE.withSenses()

    private class Diary(var metres: Double, var at: Vec2? = null) : Part {
        override fun copy() = Diary(metres, at)
        override fun digest(into: Digest) = into.add(metres)
    }

    private fun assertCaught(what: String, stage: Stage, cheat: (World) -> Unit) {
        val message = assertFailsWith<AssertionError> { assertNoCheating(honest.with(stage, cheat), worlds = 60) }.message.orEmpty()
        assertContains(message, "Enemies know where the hidden soldier is")
        assertContains(message, what)
    }

    /** Shoots at the place where he believes the soldier is. What a round does that passes close to the soldier is up to the test. */
    private fun fireAtMemory(world: World, near: (Foe) -> Unit) {
        for (foe in world.foes.filter { it.hostile && (world.tick + it.id) % 10 == 0L }) {
            val at = Senses.of(world)[foe].clue ?: continue
            world.events += Event.Shot(foe.id, foe.kind.weapon, foe.pos, at, world.soldier.id)
            if (distanceToLine(world.soldier.pos, foe.pos, at) < 1.5) near(foe)
        }
    }

    @Test
    fun `Twins · honest senses pass`() {
        val report = assertNoCheating(honest)
        assertTrue(report.ticks > 60 * 100, "$report")
    }

    @Test
    fun `Twins · a round fired at an old place may touch him`() {
        val report = assertNoCheating(honest.with(Stage.FIRE) { world -> fireAtMemory(world) { world.rng.next() } })
        assertTrue(report.shots > 1000 && report.touched > 0, "$report")
    }

    @Test
    fun `Twins · a round that passes him does not tell where he is`() = assertCaught("part n021", Stage.FIRE) { world ->
        fireAtMemory(world) { Senses.of(world)[it].heard = Heard(world.soldier.pos, world.tick, 60.0, 0.0) }
    }

    @Test
    fun `Twins · eyes in the back of the head are caught`() = assertCaught("foe", Stage.AI) { world ->
        for (foe in world.foes.filter { it.hostile }) {
            val at = Senses.of(world)[foe].clue ?: continue
            if (distance(foe.pos, at) > 1.0) {
                foe.heading = headingOf(at - foe.pos)
                foe.pos = slide(world, foe.pos, forward(foe.heading) * 0.1).end
            }
            val front = foe.heading
            foe.heading = headingOf(world.soldier.pos - foe.pos)
            if (!canSee(world, foe, world.soldier)) foe.heading = front
        }
    }

    @Test
    fun `Twins · being told after half a minute is caught`() = assertCaught("foe", Stage.AI) { world ->
        for (foe in world.foes.filter { it.hostile }) {
            val seen = Senses.of(world)[foe].lastSeenTick ?: continue
            if (world.tick - seen > 900) foe.heading = headingOf(world.soldier.pos - foe.pos)
        }
    }

    @Test
    fun `Twins · a glance in his direction is caught`() = assertCaught("foe", Stage.AI) { world ->
        if (world.tick % 60 == 0L) world.foes.first().let { it.heading = headingOf(world.soldier.pos - it.pos) }
    }

    @Test
    fun `Twins · a glance only when a friend falls is caught`() = assertCaught("foe", Stage.DAMAGE) { world ->
        if (world.events.any { it is Event.Kill }) world.foes.last().let { it.heading = headingOf(world.soldier.pos - it.pos) }
    }

    @Test
    fun `Twins · a millimetre towards him is caught`() = assertCaught("foe", Stage.AI) { world ->
        val foe = world.foes.first()
        foe.pos += forward(headingOf(world.soldier.pos - foe.pos)) * 0.001
    }

    @Test
    fun `Twins · a true place in the memory is caught`() = assertCaught("part n021", Stage.END) { world ->
        if (world.tick % 90 == 0L) Senses.of(world)[world.foes.last()].heard = Heard(world.soldier.pos, world.tick, 60.0, 0.0)
    }

    @Test
    fun `Twins · a distance in another part is caught`() = assertCaught("part diary", Stage.END) { world ->
        world.parts["diary"] = Diary(distance(world.foes.first().pos, world.soldier.pos))
    }

    /** Counts how long the soldier stays where he is. A foe with impatience acts on it. */
    private fun Rules.timing(impatient: Boolean) = with(Stage.AI) { world ->
        val diary = world.parts.getOrPut("diary") { Diary(0.0) } as Diary
        diary.metres = if (world.soldier.pos == diary.at) diary.metres + 1 else 0.0
        diary.at = world.soldier.pos
        if (impatient && diary.metres > 150) world.foes.first().heading += 0.1
    }

    @Test
    fun `Twins · a note on the soldier himself is allowed, and acting on it is not`() {
        assertFailsWith<AssertionError> { assertNoCheating(honest.timing(impatient = false), worlds = 20) }
        assertNoCheating(honest.timing(impatient = false), worlds = 20, notesOnHim = setOf("diary"))
        val message = assertFailsWith<AssertionError> { assertNoCheating(honest.timing(impatient = true), worlds = 20, notesOnHim = setOf("diary")) }
        assertContains(message.message.orEmpty(), "foe 1 is")
    }

    @Test
    fun `Twins · a shot at the true place is caught`() = assertCaught("the events are Shot", Stage.FIRE) { world ->
        val foe = world.foes.first()
        if (world.tick % 30 == 0L) world.events += Event.Shot(foe.id, foe.kind.weapon, foe.pos, world.soldier.pos, world.soldier.id)
    }

    @Test
    fun `Twins · one more draw of chance is caught`() = assertCaught("chance", Stage.AI) { world ->
        if (world.soldier.pos.x < 45.0) world.rng.next()
    }

    @Test
    fun `Twins · harm from nowhere is caught`() = assertCaught("the events are", Stage.DAMAGE) { world ->
        val foe = world.foes.first()
        if (distance(foe.pos, world.soldier.pos) < 30.0) applyHit(world, Hit(world.soldier.id, 1.0, Cause.BLAST, foe.pos, foe.id))
    }

    @Test
    fun `Twins · rules without senses prove nothing`() {
        val message = assertFailsWith<AssertionError> { assertNoCheating(Rules.BASE, worlds = 20) }.message.orEmpty()
        assertContains(message, "this proves nothing")
    }
}
