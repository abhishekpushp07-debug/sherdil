package app.sherdil.ai.pressure

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals

/** A round that is certain to go straight, and one that is certain to stray. */
private const val SURE = 1.0
private const val STRAY = 0.0

class SuppressTest {
    /** Who hears a round go past, when a man in the west fires at the soldier 40 metres to his east. */
    private fun near(chance: Double, vararg men: Pair<Double, Double>, seed: Long = 7, cover: World.() -> Unit = {}): List<Boolean> {
        val world = field(seed = seed)
        val shooter = world.man(10.0, 50.0)
        val ids = men.map { (x, y) -> world.man(x, y).id }
        world.cover()
        shootAt(world, shooter, Weapon.AK, world.soldier, chance)
        val near = nearRounds(world)
        assertEquals(near.distinct(), near, "Nobody counts one round twice")
        assertEquals(false, near.any { it.who == shooter.id }, "The shooter is not near his own round")
        return (ids + world.soldier.id).map { id -> near.any { it.who == id } }
    }

    @Test
    fun `Suppress · near rounds are counted`() {
        assertEquals(listOf(true, true, false, true), near(SURE, 30.0 to 51.4, 30.0 to 48.5, 30.0 to 51.6), "Beside the line")
        assertEquals(listOf(true, false, false, true), near(SURE, 51.4 to 50.0, 51.6 to 50.0, 8.4 to 50.0), "Beyond its ends")

        // The wall stops the round at 30, whether it was well aimed or not.
        for (chance in listOf(SURE, STRAY)) for (seed in 1L..20L) {
            val walled = near(chance, 28.0 to 50.4, 30.9 to 50.0, 32.0 to 50.0, 45.0 to 50.0, seed = seed) {
                piece(CoverKind.STONE_WALL_HIGH, 30.0, 40.0, 30.3, 60.0)
            }
            assertEquals(listOf(true, true, false, false, false), walled, "A stone wall ends the round, chance $chance, seed $seed")
        }
        assertEquals(listOf(true, true), near(SURE, 45.0 to 50.0) { piece(CoverKind.TIN_SHEET, 30.0, 40.0, 30.1, 60.0) }, "Tin does not stop it")

        val sheltered = near(SURE) {
            soldier.stance = Stance.CROUCH
            piece(CoverKind.SANDBAG_WALL, 48.7, 45.0, 49.3, 55.0)
        }
        assertEquals(listOf(true), sheltered, "He hears the round that strikes his own sandbags")
    }

    @Test
    fun `Suppress · each round keeps its own end`() {
        val world = field()
        val west = world.man(10.0, 50.0)
        val north = world.man(50.0, 10.0)
        val friend = world.man(80.0, 10.0)
        val behind = world.man(53.0, 50.0)
        assertEquals(emptyList(), nearRounds(world), "Silence")
        shootAt(world, west, Weapon.AK, world.soldier, SURE)
        shootAt(world, north, Weapon.LMG, friend, SURE)
        shootAt(world, world.soldier, Weapon.INSAS, west, SURE)
        val near = nearRounds(world).map { Triple(it.shot.who, it.shot.weapon, it.who) }
        assertEquals(listOf(Triple(west.id, Weapon.AK, 0L), Triple(north.id, Weapon.LMG, friend.id), Triple(0L, Weapon.INSAS, west.id)), near)
        assertEquals(false, near.any { it.third == behind.id })
    }
}
