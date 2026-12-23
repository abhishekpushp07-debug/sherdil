package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

/** One visible target with enough health to outlast the magazine. No pilot or spare gun. */
internal class InsasLane(metres: Double = 10.0, rounds: Int = 20) {
    val man = Soldier(0, Vec2(100.0, 150.0), 100.0)
    val foe = Foe(1, FoeKind.BANDOOKCHI, Vec2(100.0, 150.0 - metres), 1e6, Routine.Stand)
    val world = World(7L, Size(200.0, 200.0), man, 2L, listOf(foe), options = Options(autoReload = false))
    val gun = world.newGun(Weapon.INSAS, rounds)
    init {
        man[Slot.LONG0] = gun
        man.hand = Slot.LONG0
    }
    fun step(input: Input = Input()): List<Event> {
        Rules.BASE.step(world, input)
        return world.events.toList()
    }
}

class InsasMagazineTest {
    private val rifle = Weapon.INSAS

    @Test fun `Insas · numbers match design`() {
        assertEquals(20, rifle.magazine)
        assertEquals(27.0, rifle.damage, .0)
        assertEquals(.74, rifle.accuracy, .0)
        assertEquals(.35, rifle.settle, .0)
        assertEquals(2.4, rifle.reload, .0)
        assertEquals(80.0, rifle.noise, .0)
        // Scorecard D2.2 compares the larger figure to the smaller, whichever rifle owns it.
        fun differences(a: Weapon, b: Weapon): Int {
            fun stats(w: Weapon) = listOf(w.rpm, w.magazine.toDouble(), w.reload, w.damage)
            return stats(a).zip(stats(b)).count { (x, y) -> maxOf(x, y) >= 1.20 * minOf(x, y) }
        }
        assertEquals(0, differences(rifle, rifle))
        for (other in listOf(Weapon.AK, Weapon.CARBINE)) assertTrue(other.id, differences(rifle, other) >= 2)
    }

    @Test fun `Insas · takes only 5_56`() {
        val lane = InsasLane(rounds = 0)
        val ammo = lane.man.ammo
        assertEquals(listOf(Calibre.MM556), Calibre.entries.filter(rifle::accepts))
        assertEquals(0, ammo.add(Calibre.MM762, 8))
        assertTrue(lane.step(Input(reload = true)).none { it is Event.ReloadStarted })
        assertEquals(0, lane.gun.rounds)
        assertEquals(8, ammo.take(Calibre.MM762, 8))
        assertEquals(1, addToBag(lane.man, "ammo_5.56_ball", 151))
        assertEquals(150, ammo[Calibre.MM556])
        assertEquals(75.0, lane.man.carriedWeight, .0)
        assertEquals(1, ammo.take(Calibre.MM556, 1))
        assertEquals(74.5, lane.man.carriedWeight, .0)
    }

    @Test fun `Insas · reload`() {
        for (initial in listOf(0, 4)) {
            val lane = InsasLane(rounds = initial)
            val spare = lane.man.ammo
            spare.add(Calibre.MM556, 30)
            val ticks = 72
            assertEquals(2.4, ticks.toDouble() / TICKS_PER_SECOND, .0)
            repeat(ticks - 1) { tick ->
                val events = lane.step(Input(reload = tick == 0, holdFire = true))
                assertEquals(tick == 0, events.contains(Event.ReloadStarted(rifle)))
                assertEquals(initial, lane.gun.rounds)
                assertEquals(30, spare[Calibre.MM556])
                assertTrue(lane.man.action is Action.Reload)
            }
            assertTrue(lane.step(Input(holdFire = true)).contains(Event.ReloadDone(rifle)))
            assertEquals(if (initial == 0) 20 else 21, lane.gun.rounds)
            assertEquals(30 + initial, spare[Calibre.MM556] + lane.gun.rounds)
            assertNull(lane.man.action)
        }
    }

    @Test fun rollingOnTheLastReloadTickPreservesTheChamberAndEverySpare() {
        val lane = InsasLane(rounds = 1)
        lane.man.ammo.add(Calibre.MM556, 20)
        repeat(71) { lane.step(Input(reload = it == 0, holdFire = true)) }
        val events = lane.step(Input(roll = true, holdFire = true))
        assertTrue(lane.man.action is Action.Roll)
        assertEquals(listOf(Event.ReloadCancelled(rifle)), events.filterIsInstance<Event.ReloadCancelled>())
        assertFalse(events.contains(Event.ReloadDone(rifle)))
        assertEquals(1, lane.gun.rounds)
        assertEquals(20, lane.man.ammo[Calibre.MM556])
    }
}
