package app.sherdil.ai.minds

import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** A new mutable field that is missing from a copy or from the fingerprint fails here, by name. */
class MindGuardTest {
    private val here = Vec2(3.0, 4.0)
    private val there = Vec2(5.0, 6.0)

    private val walk = Progress(here, at = here, gained = 0.1, ticks = 3)

    /** Example values for fields that can be null or hold a richer type. */
    private val samples = mapOf<Class<*>, Any>(
        State::class.java to State.Combat(here),
        java.lang.Integer::class.java to 9,
        java.lang.Long::class.java to 9L,
        java.lang.Double::class.java to 9.0,
        Vec2::class.java to here,
        Duty::class.java to Duty.Sleep("bed"),
        List::class.java to listOf(here),
        Pending::class.java to Pending(Act.BURST, 3),
        Progress::class.java to walk,
    )

    private fun changed(field: Field, owner: Any): Any {
        val now = field.get(owner)
        return when {
            now is Double -> now + 1.0
            now is Int -> now + 1
            now is Long -> now + 1
            now is Boolean -> !now
            field.type.isEnum -> field.type.enumConstants.first { it != now }
            else -> samples[field.type]?.takeIf { it != now }
                ?: error("Add an example ${field.type.simpleName} to this test for ${owner::class.simpleName}.${field.name}")
        }
    }

    @Test
    fun `Mind · every mutable field is copied and fingerprinted`() {
        val fields = Mind::class.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) }
        assertTrue(fields.isNotEmpty())
        for (field in fields) {
            assertTrue(!Modifier.isFinal(field.modifiers), "Mind.${field.name} needs its own check here")
            field.isAccessible = true
            val world = field(here)
            val mind = world.mind()
            val before = world.fingerprint()
            field.set(mind, changed(field, mind))
            assertNotEquals(before, world.fingerprint(), "Mind.${field.name} is missing from the fingerprint")
            assertEquals(world.fingerprint(), world.copy().fingerprint(), "Mind.${field.name} is missing from the copy")
        }
    }

    @Test
    fun `Mind · every part of a state counts in the fingerprint`() {
        val states = listOf(
            State.Routine,
            State.Suspicious(here), State.Suspicious(there), State.Suspicious(here, blur = 1.0),
            State.Alert(here), State.Alert(there), State.Alert(here, listOf(here)), State.Alert(here, listOf(there)),
            State.Combat(here), State.Combat(there),
            State.Lost(here), State.Lost(there),
        )
        assertEquals(State::class.java.declaredClasses.toSet(), states.map { it.javaClass }.toSet(), "A state has no example")
        val prints = states.map { state -> field(here).also { it.mind().state = state }.fingerprint() }
        assertEquals(states.size, prints.toSet().size)
    }

    @Test
    fun `Mind · every part of a duty counts in the fingerprint`() {
        val duties = listOf(
            null, Duty.Stand,
            Duty.Patrol(listOf("a", "b")), Duty.Patrol(listOf("ab")), Duty.Patrol(listOf("a", "b"), 0.0), Duty.Patrol(listOf("a", "b"), 3.0),
            Duty.Post("a", 0.0), Duty.Post("b", 0.0), Duty.Post("a", 1.0),
            Duty.Fire("a"), Duty.Fire("b"), Duty.Sleep("a"), Duty.Sleep("b"), Duty.Work("a"), Duty.Work("b"),
            Duty.Chat("a", 1), Duty.Chat("b", 1), Duty.Chat("a", 2),
        )
        assertEquals(Duty::class.java.declaredClasses.toSet(), duties.mapNotNull { it?.javaClass }.toSet(), "A duty has no example")
        assertEquals(duties.size, duties.map { duty -> field(here).also { it.mind().duty = duty }.fingerprint() }.toSet().size)
    }

    @Test
    fun `Mind · every part of a warning and a walk counts in the fingerprint`() {
        fun prints(changes: List<(Mind) -> Unit>) = changes.map { change -> field(here).also { change(it.mind()) }.fingerprint() }
        val warnings = listOf(Pending(Act.BURST, 3), Pending(Act.BURST, 4), Pending(Act.RUSH, 3))
        val walks = listOf(
            walk, walk.copy(to = there), walk.copy(at = there), walk.copy(gained = 0.2), walk.copy(ticks = 4),
            walk.copy(around = here), walk.copy(around = there), walk.copy(arrived = true),
        )
        val all = prints(warnings.map { value -> { it.pending = value } }) + prints(walks.map { value -> { it.progress = value } })
        assertEquals(warnings.size + walks.size, all.toSet().size)
    }

    @Test
    fun `Mind · the fingerprint says whose mind it is`() {
        val prints = List(2) { index -> field(here, there).also { it.mind(it.foes[index]).pose = Pose.SIT }.fingerprint() }
        assertNotEquals(prints[0], prints[1])
    }

    @Test
    fun `Mind · a copy goes its own way`() {
        val world = field(here)
        world.mind().pose = Pose.SIT
        val copy = world.copy()
        copy.mind().pose = Pose.LIE
        assertEquals(Pose.SIT, world.mind().pose)
    }
}
