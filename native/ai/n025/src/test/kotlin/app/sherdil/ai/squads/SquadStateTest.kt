package app.sherdil.ai.squads

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.senses.Heard
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** A new mutable field that is missing from the copy or from the digest fails here, by name. */
class SquadStateTest {
    private val contact = Contact(Vec2(3.0, 4.0), seen = 5, message = 6)
    private val samples = mapOf<Class<*>, Any>(
        Contact::class.java to contact,
        Call::class.java to Call(caller = 1, Vec2(9.0, 9.0), contact, due = 7),
        Spot::class.java to Spot(cover = 1, Vec2(1.0, 2.0), Vec2(2.0, 2.0)),
        Heard::class.java to Heard(Vec2(8.0, 8.0), tick = 9, radius = 25.0, blur = 1.0),
    )

    private fun changed(field: Field, owner: Any): Any = when (val now = field.get(owner)) {
        is Int -> now + 1
        is Long -> now + 1
        is Boolean -> !now
        is Enum<*> -> field.type.enumConstants.first { it != now }
        else -> samples[field.type] ?: field.type.enumConstants?.first() ?: error("Add an example ${field.type.simpleName} for ${field.name}")
    }

    private fun world() = Scenario("one", Size(20.0, 20.0), Vec2(1.0, 1.0), foes = listOf(ScenarioFoe(1, FoeKind.DHAAVA, Vec2(9.0, 9.0))))
        .with(SquadPlan()).world(1)

    @Test
    fun `Squad · every mutable field is copied and fingerprinted`() {
        val owners: List<(World) -> Any> = listOf({ Squads.of(it) }, { Squads.of(it).all.first() }, { Squads.of(it).all.first().members[0] })
        var checked = 0
        for (owner in owners) for (field in owner(world()).javaClass.declaredFields) {
            if (Modifier.isFinal(field.modifiers) || Modifier.isStatic(field.modifiers)) continue
            field.isAccessible = true
            val world = world()
            val before = world.fingerprint()
            field.set(owner(world), changed(field, owner(world)))
            assertNotEquals(before, world.fingerprint(), "${field.name} is missing from the digest")
            assertEquals(world.fingerprint(), world.copy().fingerprint(), "${field.name} is missing from the copy")
            checked++
        }
        assertTrue(checked >= 13, "Only $checked fields were checked")
    }

    @Test
    fun `Squad · how vague a contact is counts in the state`() {
        val world = world()
        val prints = listOf(0.0, 15.0).map {
            Squads.of(world).all.single().lastKnown = Contact(Vec2(1.0, 2.0), seen = 3, message = 4, blur = it)
            world.fingerprint()
        }
        assertNotEquals(prints[0], prints[1])
    }
}
