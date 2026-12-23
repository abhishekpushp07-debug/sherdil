package app.sherdil.ai.n026

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Every field that morale keeps, in the part and in its records, is changed one at a time. A forgotten one fails by name. */
class FingerprintTest {
    /** A world in which every field of the part holds something. */
    private fun world() = field().also { world ->
        val man = world.bringIn(FoeKind.SARDAR to Vec2(40.0, 30.0)).single()
        with(Morale.of(world)) {
            enrol(world)
            get(1)!!.shock(tick = 2)
            get(1)!!.crossfire(tick = 3, from = Vec2(40.0, 10.0), centre = Vec2(40.0, 30.0))
            get(1)!!.crossfire(tick = 4, from = Vec2(60.0, 30.0), centre = Vec2(40.0, 30.0))
            fleeing[man] = Flight(listOf(Vec2(1.0, 1.0), Vec2(2.0, 2.0), Vec2(3.0, 3.0)), place = Vec2(4.0, 4.0))
            prisoners[man] = Prisoner(since = 5, dropped = 6, alone = 7)
            tying = Tying(man, ticks = 8)
            tied[man] = TiedMan(Vec2(4.0, 4.0), heading = 1.0)
            freed[80] = Errand(Vec2(5.0, 5.0), corners = listOf(Vec2(6.0, 6.0), Vec2(7.0, 7.0)), nextTry = 9, wait = 10)
            record(Deed(man, DeedKind.HARM))
            intel[man] = "bridge"
        }
    }

    private val Any.ours get() = javaClass.packageName == Morale::class.java.packageName && this !is Enum<*>

    private fun other(value: Any): Any = when (value) {
        is Int -> value + 1
        is Long -> value + 1
        is Double -> value + 1
        is String -> value + "x"
        is Boolean -> !value
        is Vec2 -> value.copy(x = value.x + 1)
        is Enum<*> -> value.javaClass.enumConstants.first { it != value }
        else -> error("Teach this test to change a ${value.javaClass.simpleName}")
    }

    /** What can change in this field of its owner, each with a name. */
    @Suppress("UNCHECKED_CAST")
    private fun changes(field: Field, value: Any): Map<String, (Any) -> Unit> = when (value) {
        is Map<*, *> -> mapOf(
            "an entry" to { owner -> (field.get(owner) as MutableMap<Long, Any>).clear() },
            "the man or squad" to { owner -> (field.get(owner) as MutableMap<Long, Any>).let { it[99] = it.remove(it.keys.first())!! } },
            "what it says of him" to { owner ->
                val map = field.get(owner) as MutableMap<Long, Any>
                // A record in the map is taken apart below.
                if (map.values.first().ours) map.clear() else map.replaceAll { _, held -> other(held) }
            },
        )
        is List<*> -> mapOf("an entry" to { owner -> field.set(owner, (field.get(owner) as List<*>).drop(1).toMutableList()) })
        is Set<*> -> mapOf("an entry" to { owner -> (field.get(owner) as MutableSet<*>).clear() })
        else -> mapOf("the value" to { owner -> field.set(owner, if (value.ours) null else other(value)) })
    }

    private val checked = sortedSetOf<String>()

    private fun check(find: (World) -> Any) {
        val example = find(world())
        for (field in example.javaClass.declaredFields.filter { !Modifier.isStatic(it.modifiers) }) {
            field.isAccessible = true
            val name = "${example.javaClass.simpleName}.${field.name}"
            val value = field.get(example) ?: error("The example world leaves $name empty")
            for ((what, change) in changes(field, value)) {
                val world = world()
                val before = world.fingerprint()
                val copy = world.copy()
                assertEquals(before, copy.fingerprint(), "$name is missing from the copy")
                change(find(world))
                assertNotEquals(before, world.fingerprint(), "$what of $name is missing from the fingerprint")
                assertEquals(world.fingerprint(), world.copy().fingerprint(), "$what of $name is missing from the copy")
                // A record that never changes in play may be shared.
                val fixed = Modifier.isFinal(field.modifiers) && value !is Map<*, *> && value !is Collection<*>
                if (!fixed) assertEquals(before, copy.fingerprint(), "$name is shared with the copy")
            }
            checked += name

            // Then whatever is inside it.
            fun inside(value: Any?) = when (value) {
                is Map<*, *> -> value.values.first()!!
                is Collection<*> -> value.first()!!
                else -> value!!
            }
            if (inside(value).ours) check { inside(field.get(find(it))) }
        }
    }

    @Test
    fun `Fingerprint · morale surrender and izzat deeds count`() {
        check { Morale.of(it) }
        val expected = """
            Deed.kind Deed.who Errand.corners Errand.nextTry Errand.shelter Errand.wait Flight.calledOff Flight.nextTry Flight.place Flight.way Flight.ways
            Morale.done Morale.fleeing Morale.freed Morale.intel Morale.prisoners Morale.sardars Morale.squadOf Morale.squads Morale.tied Morale.tying
            Prisoner.alone Prisoner.dropped Prisoner.since
            SquadNerve.lastCrossfire SquadNerve.lastShock SquadNerve.morale SquadNerve.remembered SquadNerve.size SquadNerve.stands
            Stand.at Stand.tick TiedMan.heading TiedMan.pos Tying.ticks Tying.who
        """.trim().split(Regex("\\s+"))
        assertEquals(expected, checked.toList())

        val world = world()
        val before = world.fingerprint()
        world.foes[0].surrendered = true
        assertNotEquals(before, world.fingerprint())
    }
}
