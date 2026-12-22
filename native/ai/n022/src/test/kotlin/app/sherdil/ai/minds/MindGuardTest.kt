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

    /** Example values for fields that can be null or hold a richer type. */
    private val samples = mapOf<Class<*>, Any>(
        State::class.java to State.Combat(here),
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
            State.Suspicious(here), State.Suspicious(there),
            State.Alert(here), State.Alert(there), State.Alert(here, listOf(here)), State.Alert(here, listOf(there)),
            State.Combat(here), State.Combat(there),
            State.Lost(here), State.Lost(there),
        )
        assertEquals(State::class.java.declaredClasses.toSet(), states.map { it.javaClass }.toSet(), "A state has no example")
        val prints = states.map { state -> field(here).also { it.mind().state = state }.fingerprint() }
        assertEquals(states.size, prints.toSet().size)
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
