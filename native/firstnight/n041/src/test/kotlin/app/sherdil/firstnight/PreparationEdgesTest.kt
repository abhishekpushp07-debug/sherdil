package app.sherdil.firstnight

import app.sherdil.rules.Calibre
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Routine
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.packCapacity
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Where a scripted break of the rules passed every other case of N041. */
class PreparationEdgesTest {
    private val west = (chowki7().steps[1] as Step.Plant).spots[0]

    private fun Played.bag() = man.bag.map { it.itemId to it.count }

    /** This far from the west spot: y the way the device looks, and x to its side. */
    private fun by(x: Double, y: Double) = forward(west.heading).let { west.at + it * y + Vec2(it.y, -it.x) * x }

    private fun Played.stand(id: Long, x: Double, y: Double) = Foe(id, FoeKind.BANDOOKCHI, by(x, y), 100.0, Routine.Stand).also { world.foes += it }

    @Test
    fun `Edges · the first pack adds room and leaves what he carries alone`() {
        val night = Played()
        val before = Triple(night.bag(), night.man.ammo[Calibre.MM556], night.man.carriedWeight)
        assertEquals(75, packCapacity(night.man.pack))
        night.toTrenchPack()
        night.take(300)
        assertEquals(150, packCapacity(night.man.pack))
        assertEquals(before, Triple(night.bag(), night.man.ammo[Calibre.MM556], night.man.carriedWeight))
    }

    @Test
    fun `Edges · after the whole armoury he wears the jacket and carries every single thing`() {
        val night = Played()
        night.toTrenchPack()
        night.take(300)
        for (thing in night.world.items.filter { it.id in 301L..309L }) {
            night.man.pos = thing.pos
            night.take(thing.id)
        }
        val man = night.man
        assertEquals(emptyList(), night.world.items.filter { it.id in 301L..309L || it.held }.map { it.itemId }, "Nothing stayed or fell")
        assertEquals(1 to 1, man.vest?.level?.ordinal?.plus(1) to man.helmet?.level?.ordinal?.plus(1))
        assertEquals(listOf(Weapon.INSAS, Weapon.PISTOL), listOf(man[Slot.LONG0]?.weapon, man[Slot.SIDE]?.weapon))
        assertEquals(mapOf("bandage" to 4, DEVICE to 2), man.bag.groupBy { it.itemId }.mapValues { (_, stacks) -> stacks.sumOf { it.count } })
        assertEquals(88, man.ammo[Calibre.MM556])
        assertTrue(man.carriedWeight <= packCapacity(1), "He carries ${man.carriedWeight}")
    }

    @Test
    fun `Edges · three crossings of the marker announce one arrival`() {
        val night = Played()
        for (crossing in 1..3) {
            night.man.pos = ARMOURY + Vec2(0.0, -3.1)
            night.hold(null, 10)
            night.man.pos = ARMOURY + Vec2(0.0, -3.0)
            night.hold(null, 10)
        }
        assertEquals(listOf(night.night.arrived), night.ticksOf(NightEvent.StepDone("chowki7_reach")))
    }

    @Test
    fun `Edges · holding at a spot without a device changes and announces nothing`() {
        val night = Played()
        night.man.pos = ARMOURY + Vec2(0.0, -3.0)
        night.step()
        night.man.pos = west.at
        night.hold(west.id, 100)
        assertEquals("chowki7_plant", night.night.step?.id)
        assertEquals(listOf("bandage" to 2), night.bag())
        assertEquals(listOf(SpotState.EMPTY, SpotState.EMPTY), night.night.spots)
        assertEquals(emptyList(), night.ticksOf(NightEvent.DevicePlaced(west.id)))
    }

    @Test
    fun `Edges · the held button leaves a filled spot armed, and a spent one takes no second device`() {
        val night = Played().prepared()
        night.hold(west.id, 260)
        assertEquals(listOf(SpotState.ARMED, SpotState.EMPTY) to 1, night.night.spots to night.man.devices)
        night.stand(900, 0.0, 5.0)
        night.step()
        night.hold(west.id, 100)
        assertEquals(listOf(SpotState.SPENT, SpotState.EMPTY) to 1, night.night.spots to night.man.devices)
        assertEquals(1, night.ticksOf(NightEvent.DevicePlaced(west.id)).size)
    }

    /** Each of them is safe when he is alone. Here another man sets the device off. */
    @Test
    fun `Edges · a device that goes off spares everyone but the armed men it sees in its cone`() {
        for (wall in listOf(CoverKind.HUT_WALL, CoverKind.SANDBAG_WALL, null)) {
            val night = Played().prepared()
            night.hold(west.id, 60)
            // Close to the device, so that sandbags hide him too: it stands low and looks up at him.
            if (wall != null) night.world.addCover(wall, by(-0.8, 2.15).let { Shape.Circle(it.x, it.y, 0.5) })
            night.man.pos = by(1.0, 3.0)
            night.stand(900, 0.5, 5.0)
            val behindWall = night.stand(901, -2.5, 7.0)
            val spared = mapOf(
                "a prisoner" to night.stand(902, 2.0, 6.0).also { it.surrendered = true },
                "a man beside the cone" to night.stand(903, 6.0, 1.0),
                "a man behind it" to night.stand(904, 6.0, -2.0),
                "a man too far away" to night.stand(905, 0.0, 12.5),
            )
            night.step()
            assertEquals(1, night.ticksOf(NightEvent.DeviceFired(west.id)).size)
            assertEquals(0.0, night.world.foe(900)?.hp)
            for ((name, man) in spared) assertEquals(100.0, man.hp, name)
            assertEquals(100.0, night.man.hp, "The soldier")
            assertEquals(if (wall != null) 100.0 else 0.0, behindWall.hp, "The man behind $wall")
        }
    }

    @Test
    fun `Edges · two men at once set a device off once, and it stays spent`() {
        val night = Played().prepared()
        night.hold(west.id, 60)
        night.stand(900, 0.0, 5.0)
        night.stand(901, 1.0, 6.0)
        night.hold(null, 1)
        assertEquals(listOf(0.0, 0.0), listOf(900L, 901L).map { night.world.foe(it)?.hp })
        val late = night.stand(902, 0.0, 5.0)
        night.hold(null, 700)
        assertEquals(100.0, late.hp)
        assertEquals(1, night.ticksOf(NightEvent.DeviceFired(west.id)).size)
    }
}
