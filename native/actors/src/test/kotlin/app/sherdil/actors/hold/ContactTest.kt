package app.sherdil.actors.hold

import app.sherdil.actors.hold.ContactName.*
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.plus
import app.sherdil.rules.reloadTicks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private val RELOAD = Input(reload = true)

/** Card ticks count from 1, and the event of tick 1 carries the key 0. Contacts carry the event's tick. */
class ContactTest {
    /** Until hands are posed, a contact can only be placed where the soldier stands. */
    private fun World.feet() = Vec3(soldier.pos.x, 0.0, soldier.pos.y)

    /** Every contact of a run. Each tick is drawn three times. */
    private fun World.contacts(ticks: Int, rules: Rules = Rules.BASE, input: (Long) -> Input = { Input() }): List<Contact> {
        val recent = Recent(soldier.id)
        return List(ticks) {
            rules.step(this, input(tick))
            val draws = List(3) {
                recent.observe(this, POUCH)
                recent.contact { feet() }
            }
            assertEquals(1, draws.toSet().size, "A paused redraw at tick $tick")
            draws.last()
        }.filterNotNull()
    }

    private fun loadedWith(weapon: Weapon, rounds: Int) = alone().also { it.arm(weapon, rounds) }

    @Test
    fun `Contact · a box seats once, on the tick of the rounds, whatever it held before`() {
        for (left in listOf(0, 5)) {
            val world = loadedWith(Weapon.INSAS, left)
            assertEquals(listOf(Contact(BOX_SEAT, 71, world.feet())), world.contacts(100) { RELOAD })
        }
    }

    @Test
    fun `Contact · every shell and every bolt round has its own contact`() {
        assertEquals(
            listOf(17, 34, 51, 68, 85).map { SHELL_FEED to it - 1L },
            loadedWith(Weapon.SHOTGUN, 0).contacts(120) { RELOAD }.map { it.name to it.tick },
        )
        assertEquals(
            listOf(27, 54, 81, 108, 135).map { BOLT_CLOSE to it - 1L },
            loadedWith(Weapon.SNIPER, 0).contacts(160) { RELOAD }.map { it.name to it.tick },
        )
    }

    @Test
    fun `Contact · a belt closes its lid once`() {
        assertEquals(listOf(LID_CLOSE to 179L), loadedWith(Weapon.LMG, 0).contacts(200) { RELOAD }.map { it.name to it.tick })
    }

    @Test
    fun `Contact · a launcher takes its one round like a shell`() {
        val world = loadedWith(Weapon.UBGL, 0)
        assertEquals(listOf(SHELL_FEED to reloadTicks(Weapon.UBGL) - 1L), world.contacts(120) { RELOAD }.map { it.name to it.tick })
    }

    @Test
    fun `Contact · it sits where the hand is on that tick, and the hand is asked for the right thing`() {
        val world = loadedWith(Weapon.SHOTGUN, 0)
        val recent = Recent(world.soldier.id)
        world.stepUntil(Input(mx = 0.5, reload = true)) {
            recent.observe(this, POUCH)
            soldier.gun!!.rounds == 2
        }
        val contact = recent.contact { name -> if (name == SHELL_FEED) world.feet() else error("Asked for $name") }
        assertEquals(Contact(SHELL_FEED, 33, world.feet()), contact)
        assertNull(Recent(who = 99).also { it.observe(world, POUCH) }.contact { world.feet() }, "Somebody else")
    }

    @Test
    fun `Contact · a reload given up on its last tick seats nothing, because no round moved`() {
        val world = loadedWith(Weapon.INSAS, 5)
        assertEquals(emptyList(), world.contacts(100) { if (it == 71L) Input(swap = Slot.SIDE) else Input(reload = it == 0L) })
        assertEquals(5, world.soldier[Slot.LONG0]!!.rounds)
    }

    @Test
    fun `Contact · drawing a fuller gun seats nothing, because it is another gun`() {
        val world = loadedWith(Weapon.INSAS, 5)
        assertEquals(emptyList(), world.contacts(60) { Input(swap = Slot.SIDE) })
        assertEquals(13, world.soldier.gun!!.rounds)
    }

    @Test
    fun `Contact · taking a fuller gun of the same model in the middle of a reload seats nothing`() {
        val world = loadedWith(Weapon.INSAS, 5)
        world.soldier[Slot.LONG1] = world.newGun(Weapon.AK)
        val item = world.addItem("insas", world.soldier.pos + Vec2(0.5, 0.0), gun = world.newGun(Weapon.INSAS))
        val contacts = world.contacts(100) { Input(reload = it == 0L, take = item.takeIf { _ -> it == 40L }) }
        assertEquals(emptyList(), contacts)
        assertEquals(20, world.soldier.gun!!.rounds)
    }

    @Test
    fun `Contact · rounds that arrive without a reload seat nothing`() {
        val world = loadedWith(Weapon.INSAS, 5)
        val gift = Rules.BASE.with(Stage.ITEMS) { if (it.tick == 3L) it.soldier.gun!!.rounds = 20 }
        assertEquals(emptyList(), world.contacts(10, gift))
    }

    @Test
    fun `Contact · a shell fired as soon as it is in still had its one contact`() {
        val world = duel()
        world.foes[0].pos = world.soldier.pos.copy(y = world.soldier.pos.y - 5)
        world.arm(Weapon.SHOTGUN, rounds = 0)
        val shots = mutableListOf<Long>()
        val watched = Rules.BASE.with(Stage.END) { if (it.events.any { event -> event is Event.Shot }) shots += it.tick }
        val contacts = world.contacts(18, watched) { RELOAD }
        assertEquals(listOf(SHELL_FEED to 16L), contacts.map { it.name to it.tick })
        assertEquals(listOf(17L), shots)
    }
}
