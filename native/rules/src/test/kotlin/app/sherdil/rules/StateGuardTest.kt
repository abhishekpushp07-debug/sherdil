package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** A new mutable field that is missing from a copy or from the fingerprint fails here, by name. */
class StateGuardTest {
    /** Example values for fields that can be null or hold a richer type. */
    private val samples = mapOf<Class<*>, Any>(
        Vec2::class.java to Vec2(3.0, 4.0),
        java.lang.Long::class.java to 77L,
        StanceChange::class.java to StanceChange(Stance.PRONE, 3),
        Action::class.java to Action.Reload(gun = 8, ReloadStage.MID, 9),
        Shelter::class.java to Shelter(cover = 1, heading = 2.0, Guard.DUCKED),
        Reserve::class.java to Reserve(Calibre.MM762 to 5),
        Aim::class.java to Aim().also { it.settle = 4 },
        String::class.java to "ap",
        List::class.java to listOf("att_reddot"),
        Armour::class.java to Armour(ArmourLevel.TWO, 5.0),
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
    fun `State · every mutable field is copied and fingerprinted`() {
        val owners: List<(World) -> Any> = listOf({ it.soldier }, { it.soldier.gun!! }, { it.soldier.aim }, { it.soldier.bag[0] }, { it.foes[0] }, { it.civilians[0] }, { it.items[0] }, { it.cover[0] })
        var checked = 0
        for (owner in owners) {
            val fields = generateSequence<Class<*>>(owner(world()).javaClass) { it.superclass }.flatMap { it.declaredFields.asSequence() }
                .filter { !Modifier.isFinal(it.modifiers) && !Modifier.isStatic(it.modifiers) }.toList()
            assertTrue(fields.isNotEmpty())
            for (field in fields) {
                field.isAccessible = true
                val world = world()
                val before = world.fingerprint()
                val name = "${field.declaringClass.simpleName}.${field.name}"
                val value = changed(field, owner(world))
                field.set(owner(world), value)
                assertNotEquals(before, world.fingerprint(), "$name is missing from the fingerprint")
                assertEquals(world.fingerprint(), world.copy().fingerprint(), "$name is missing from the copy")
                checked++
            }
        }
        assertTrue(checked >= 53, "Only $checked fields were checked")
    }

    @Test
    fun `State · a light is copied and fingerprinted`() {
        val world = world()
        val before = world.fingerprint()
        world.addLight(Vec2(3.0, 4.0), radius = 5.0, ticks = 6)
        assertNotEquals(before, world.fingerprint())
        val copy = world.copy()
        assertEquals(world.fingerprint(), copy.fingerprint())
        world.lights.clear()
        assertEquals(listOf(Light(Vec2(3.0, 4.0), radius = 5.0, until = 6)), copy.lights)
    }

    @Test
    fun `State · the place of a tied man is copied and fingerprinted`() {
        val world = world()
        val before = world.fingerprint()
        world.tied += Vec2(3.0, 4.0)
        assertNotEquals(before, world.fingerprint())
        val copy = world.copy()
        assertEquals(world.fingerprint(), copy.fingerprint())
        world.tied.clear()
        assertEquals(listOf(Vec2(3.0, 4.0)), copy.tied)
        world.tied += Vec2(-1.0, 4.0)
        assertEquals("A tied man is outside the map", world.problem())
    }

    private fun world() = SCENARIOS.getValue("range")().world(seed = 7).also {
        it.civilians += Civilian(90, Vec2(1.0, 1.0))
        it.soldier.bag += Stack("frag", 2)
    }
}
