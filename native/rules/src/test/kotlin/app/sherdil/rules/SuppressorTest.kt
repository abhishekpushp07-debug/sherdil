package app.sherdil.rules

import com.google.gson.JsonParser
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SuppressorTest {
    private val part = ScenarioItem(10, SUPPRESSOR, Vec2(20.0, 21.0))
    private val pistol = ScenarioItem(11, "pistol", Vec2(20.0, 19.0))

    private fun world(vararg items: ScenarioItem, foe: Double? = null, options: Options = Options()) = Scenario(
        "quiet", Size(200.0, 60.0), soldier = Vec2(20.0, 20.0), items = items.toList(),
        foes = listOfNotNull(foe?.let { ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(20.0 + it, 20.0)) }),
    ).world(seed = 1, options).also {
        // He starts with guns of his own.
        for (slot in Slot.entries) if (slot != Slot.KHUKRI) it.soldier[slot] = null
        it.soldier.hand = Slot.KHUKRI
    }

    private fun World.press(id: Long) = also {
        Rules.BASE.step(this, Input(take = id, holdFire = true))
        Rules.BASE.step(this, Input(holdFire = true))
    }

    private fun World.side() = checkNotNull(soldier[Slot.SIDE])

    @Test
    fun `Suppressor · it fits the guns of the design and each of them once`() {
        val rows = JsonParser.parseString(File(System.getProperty("repo"), "design2/attachments.json").readText()).asJsonArray
        val fits = rows.map { it.asJsonObject }.first { it["id"].asString == "suppressor" }["fits"].asJsonArray.map { it.asString }
        for (weapon in Weapon.entries.filter { it.firstMode != null }) {
            val gun = Gun(1, weapon)
            assertEquals(weapon.id in fits, gun.takes(SUPPRESSOR), weapon.id)
            gun.attachments += SUPPRESSOR
            assertFalse(gun.takes(SUPPRESSOR), weapon.id)
            assertFalse(gun.takes("att_choke"), weapon.id)
        }
    }

    @Test
    fun `Suppressor · whichever he finds first, it ends on the pistol once`() {
        for (order in listOf(listOf(10L, 11L), listOf(11L, 10L))) {
            val world = world(part, pistol)
            for (id in order) world.press(id)
            assertEquals(listOf(SUPPRESSOR), world.side().attachments, "$order")
            assertTrue(world.items.isEmpty() && world.soldier.bag.none { it.itemId == SUPPRESSOR }, "$order")
        }
    }

    @Test
    fun `Suppressor · a rifle does not take it and a second one stays in the pack`() {
        val world = world(part, part.copy(id = 12), pistol)
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        world.press(10).press(11).press(12)
        assertTrue(world.soldier[Slot.LONG0]!!.attachments.isEmpty())
        assertEquals(1, world.side().attachments.size)
        assertEquals(1, world.soldier.bag.single { it.itemId == SUPPRESSOR }.count)
    }

    @Test
    fun `Suppressor · it needs no room in a full pack when a gun takes it`() {
        fun full(vararg items: ScenarioItem) = world(*items).also { addToBag(it.soldier, "painkiller", 75) }
        assertEquals(listOf(10L), full(part).press(10).items.map { it.id }, "No room and no gun")
        val armed = full(part, pistol).press(11).press(10)
        assertEquals(listOf(SUPPRESSOR), armed.side().attachments)
    }

    @Test
    fun `Suppressor · it stays on the pistol on the ground and comes back with it`() {
        val world = world(part, pistol).press(11).press(10)
        val serial = world.side().serial
        world.soldier.hand = Slot.SIDE
        assertTrue(dropGun(world))
        assertNull(world.soldier[Slot.SIDE])
        val lying = world.items.single()
        assertTrue(takeGun(world, lying))
        assertEquals(serial to listOf(SUPPRESSOR), world.side().serial to world.side().attachments)
        assertTrue(world.items.isEmpty())
    }

    /** What one round of a pistol in his hand does: the shot, its noise, and the health of the man it reached. */
    private fun shot(metres: Double, fitted: Boolean): Triple<Event.Shot, Double, Double> {
        val world = world(foe = metres)
        val gun = world.newGun(Weapon.PISTOL)
        if (fitted) gun.attachments += SUPPRESSOR
        shootAt(world, world.soldier, gun.weapon, world.foes[0], chance = 1.0, gun)
        val hit = world.events.filterIsInstance<Event.Hit>().firstOrNull()
        return Triple(world.events.firstNotNullOf { it as? Event.Shot }, world.events.firstNotNullOf { it as? Event.Noise }.radius, if (hit == null) 0.0 else 1.0)
    }

    @Test
    fun `Suppressor · no flash, a quarter of the noise and nine tenths of the reach`() {
        assertEquals(true to 45.0, shot(10.0, fitted = false).let { it.first.flash to it.second })
        assertEquals(false to 11.25, shot(10.0, fitted = true).let { it.first.flash to it.second })
        // A pistol's last chance ends at 34.5 m, and with the suppressor at 31.05 m.
        assertEquals(1.0, shot(34.0, fitted = false).third)
        assertEquals(0.0, shot(31.2, fitted = true).third)
        assertEquals(1.0, shot(31.0, fitted = true).third)
    }

    @Test
    fun `Suppressor · his chance falls as if both ranges were a tenth shorter`() {
        val quiet = Gun(1, Weapon.PISTOL).also { it.attachments += SUPPRESSOR }
        fun chance(metres: Double, range: Double) = world(foe = metres).let { hitChance(it, it.soldier, it.foes[0], Weapon.PISTOL, range = range) }
        for (metres in listOf(5.0, 12.0, 20.0, 30.0)) assertEquals(chance(metres, 1.0), chance(metres * 0.9, quiet.range), 1e-9, "$metres m")
        assertTrue(chance(20.0, quiet.range) < chance(20.0, 1.0))
    }

    /** Whether the game's own trigger ever fires at a man this far away. */
    private fun fires(metres: Double, fitted: Boolean): Boolean {
        val world = world(foe = metres)
        world.soldier[Slot.SIDE] = world.newGun(Weapon.PISTOL).also { if (fitted) it.attachments += SUPPRESSOR }
        world.soldier.hand = Slot.SIDE
        return (1..60).any {
            Rules.BASE.step(world, Input())
            world.events.any { it is Event.Shot }
        }
    }

    @Test
    fun `Suppressor · he waits for a man to come nearer before the quiet pistol fires`() {
        assertEquals(listOf(true, false, true), listOf(fires(22.5, fitted = false), fires(22.5, fitted = true), fires(21.0, fitted = true)))
    }

    /** Whether the pistol comes out when his rifle fires its last round at a man this far away. */
    private fun draws(metres: Double, fitted: Boolean, blind: Boolean = false): Boolean {
        val world = world(foe = metres, options = Options(autoReload = false, autoSidearm = true))
        if (blind) world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(20.4, 16.0, 0.8, 8.0))
        world.foes[0].hp = 1e6
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS).also { it.rounds = 1 }
        world.soldier.hand = Slot.LONG0
        world.soldier[Slot.SIDE] = world.newGun(Weapon.PISTOL).also { if (fitted) it.attachments += SUPPRESSOR }
        repeat(90) { Rules.BASE.step(world, Input(aad = blind, blind = blind)) }
        assertEquals(0, world.soldier[Slot.LONG0]!!.rounds)
        return world.soldier.hand == Slot.SIDE
    }

    @Test
    fun `Suppressor · an empty rifle gives way to the quiet pistol only where that one reaches`() {
        for (blind in listOf(false, true)) {
            fun drawn(metres: Double, fitted: Boolean) = draws(metres, fitted, blind)
            assertEquals(listOf(true, false, true), listOf(drawn(22.5, false), drawn(22.5, true), drawn(21.0, true)), "Blind: $blind")
        }
    }

    @Test
    fun `Suppressor · of two guns the one in his hand gets it`() {
        val world = world(part)
        world.soldier[Slot.LONG0] = world.newGun(Weapon.SMG)
        world.soldier[Slot.SIDE] = world.newGun(Weapon.PISTOL)
        world.soldier.hand = Slot.SIDE
        world.press(10)
        assertEquals(listOf(1, 0), listOf(Slot.SIDE, Slot.LONG0).map { world.soldier[it]!!.attachments.size })
    }

    @Test
    fun `Suppressor · with a full pack the button offers it before a thing that would be refused`() {
        val world = world(part.copy(id = 13), ScenarioItem(12, "frag", part.pos))
        addToBag(world.soldier, "painkiller", 75)
        assertEquals(12, offeredItem(world)?.id)
        world.soldier[Slot.SIDE] = world.newGun(Weapon.PISTOL)
        assertEquals(13, offeredItem(world)?.id)
    }

    private fun quietOrNot(world: World, fitted: Boolean) = world.also {
        it.soldier[Slot.SIDE] = it.newGun(Weapon.PISTOL).also { gun -> if (fitted) gun.attachments += SUPPRESSOR }
        it.soldier.hand = Slot.SIDE
    }

    @Test
    fun `Suppressor · he chooses nobody whom the quiet pistol cannot reach`() {
        fun chosen(fitted: Boolean) = quietOrNot(world(foe = 32.0), fitted).also { Rules.BASE.step(it, Input(holdFire = true)) }.soldier.aim.target
        assertEquals(listOf(1L, null), listOf(chosen(fitted = false), chosen(fitted = true)))
    }

    @Test
    fun `Suppressor · he prefers a man whom the quiet pistol would shoot`() {
        fun chosen(fitted: Boolean) = quietOrNot(world(foe = 22.5), fitted).also {
            it.foes[0].aiming = true
            it.foes += Foe(2, FoeKind.BANDOOKCHI, Vec2(20.0, 41.0), 100.0, Routine.Stand)
            Rules.BASE.step(it, Input(holdFire = true))
        }.soldier.aim.target
        assertEquals(listOf<Long?>(1, 2), listOf(chosen(fitted = false), chosen(fitted = true)))
    }

    /** The seeds with which the first round reaches a man who peeks. The same seed draws the same number with and without the part. */
    private fun reachesPeeking(fitted: Boolean) = (0..199).filter { draws ->
        val world = quietOrNot(world(foe = 21.0), fitted)
        repeat(draws) { world.rng.next() }
        world.foes[0].posture = Posture.PEEK
        (1..60).firstNotNullOf {
            Rules.BASE.step(world, Input())
            world.events.any { it is Event.Hit }.takeIf { _ -> world.events.any { it is Event.Shot } }
        }
    }.toSet()

    @Test
    fun `Suppressor · fewer quiet rounds reach a man who peeks`() {
        val (plain, quiet) = reachesPeeking(fitted = false) to reachesPeeking(fitted = true)
        assertTrue(plain.containsAll(quiet) && quiet.size < plain.size, "$quiet of $plain")
    }

    /** How the quiet pistol fires blind over sandbags at a man this far away: whether it does, and with how many of the draws it hits. */
    private fun blind(metres: Double, fitted: Boolean): Int? {
        val hits = (0..299).map { draws ->
            val world = Scenario(
                "blind", Size(200.0, 60.0), soldier = Vec2(20.0, 20.0), foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(20.0 + metres, 20.0))),
                cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(20.4, 16.0, 0.8, 8.0))),
            ).world(seed = 1)
            quietOrNot(world, fitted)
            repeat(draws) { world.rng.next() }
            (1..60).firstNotNullOfOrNull {
                Rules.BASE.step(world, Input(aad = true, blind = true))
                world.events.any { it is Event.Hit }.takeIf { _ -> world.events.any { it is Event.Shot } }
            } ?: return null
        }
        return hits.count { it }
    }

    @Test
    fun `Suppressor · blind fire keeps the shorter reach too`() {
        assertTrue(blind(22.5, fitted = false) != null)
        assertEquals(null, blind(22.5, fitted = true))
        assertTrue(blind(20.0, fitted = true)!! < blind(20.0, fitted = false)!!)
    }

    @Test
    fun `Suppressor · of a pile of two the gun takes one and the other stays`() {
        val world = world(part.copy(count = 2), pistol).press(11).press(10)
        assertEquals(1, world.side().attachments.size)
        assertEquals(1, world.items.single().count)
        world.press(10)
        assertEquals(1, world.soldier.bag.single { it.itemId == SUPPRESSOR }.count)
    }

    @Test
    fun `Suppressor · blind fire leaves a marked man out of its reach for one within it`() {
        fun chosen(fitted: Boolean): Long? {
            val world = quietOrNot(world(foe = 32.0), fitted)
            world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(20.4, 16.0, 0.8, 8.0))
            world.foes += Foe(2, FoeKind.BANDOOKCHI, Vec2(35.0, 20.0), hp = 100.0, routine = world.foes[0].routine)
            repeat(30) { Rules.BASE.step(world, Input(aad = true, blind = true, holdFire = true)) }
            world.controls = Input(aad = true, blind = true)
            world.soldier.shelter = checkNotNull(world.soldier.shelter).copy(mark = 1)
            return blindAim(world, world.side())?.second?.id
        }
        // The plain pistol could just reach the marked man, but the chance is too small to fire. The quiet one cannot, so it turns to the other.
        assertEquals(listOf(null, 2L), listOf(chosen(fitted = false), chosen(fitted = true)))
    }
}
