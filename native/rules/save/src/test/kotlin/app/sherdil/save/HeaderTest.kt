package app.sherdil.save

import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Calibre
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FireMode
import app.sherdil.rules.Options
import app.sherdil.rules.Shape
import app.sherdil.rules.Stack
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Zone
import app.sherdil.rules.scenarios.range
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class HeaderTest {
    private val saved = records().save(played(ticks = 12, Options(Difficulty.COMMANDO)), attempt = 41, step = 3)

    @Test
    fun `Header · a save says which run, step and rules it came from`() {
        val header = records().opened(saved).header

        assertEquals(2, header.format)
        assertEquals(9, header.rules)
        assertEquals("range", header.scenario)
        assertEquals(41, header.attempt)
        assertEquals(3, header.step)
        assertEquals(Difficulty.COMMANDO, header.difficulty)
        assertEquals(7_000_000_001, header.seed)
        assertEquals(12, header.tick)
    }

    @Test
    fun `Header · a scenario this game does not have is reported by its name`() {
        val reading = records().read(saved.withText("range", "rangx").resealed())
        assertContains(assertIs<Reading.Unsupported>(reading).reason, "rangx")
    }

    @Test
    fun `Header · an unknown difficulty is reported by its name and is not a crash`() {
        val reading = records().read(saved.withText("COMMANDO", "COMMANDX").resealed())
        assertContains(assertIs<Reading.Unsupported>(reading).reason, "COMMANDX")
    }

    @Test
    fun `Header · a save from newer rules waits for a newer game, and one from older rules opens`() {
        assertIs<Reading.TooNew>(records(rules = 8).read(saved))
        assertEquals(9, records(rules = 10).opened(saved).header.rules)
    }

    @Test
    fun `Header · newer rules may name a difficulty this game has never heard of`() {
        assertIs<Reading.TooNew>(records(rules = 8).read(saved.withText("COMMANDO", "COMMANDX").resealed()))
    }

    @Test
    fun `Header · a save from older rules is made to fit today's tables, and can be saved again`() {
        val world = played(ticks = 3)
        world.soldier.gun!!.rounds = 25 // more than his magazine takes today
        world.cover[1].hp = 999.0
        fun saved(rules: Int) = records(rules).save(world).let { it.withInt(String(it, Charsets.ISO_8859_1).indexOf("MM556") + 5, 160).resealed() }

        assertIs<Reading.Unsupported>(records().read(saved(RULES)), "Today's rules never let him carry that much")
        val opened = records().opened(saved(RULES - 1)).world
        assertEquals(150, opened.soldier.ammo[Calibre.MM556])
        assertEquals(25, opened.soldier.gun?.rounds)
        assertEquals(999.0, opened.cover[1].hp)
        assertSameWorld(opened, records().opened(records().save(opened)).world)
    }

    @Test
    fun `Header · a gun whose mode is gone since older rules takes its first mode`() {
        val world = played(ticks = 3).also { it.soldier.gun!!.mode = FireMode.AUTO }
        fun saved(rules: Int) = records(rules).write(bypass(world))

        assertIs<Reading.Unsupported>(records().read(saved(RULES)))
        assertEquals(FireMode.BURST, records().opened(saved(RULES - 1)).world.soldier.gun?.mode)
    }

    @Test
    fun `Header · armour and stacks from older rules come down to what is new and full today`() {
        val world = played(ticks = 3).also {
            it.soldier.vest = Armour(ArmourLevel.ONE, left = 500.0)
            it.foes[0].helmet = Armour(ArmourLevel.TWO, left = 500.0)
            it.addItem("vest2", Vec2(1.0, 1.0), left = 500.0)
            it.items.last().held = true
            it.soldier.bag += listOf(Stack("bandage", 9), Stack("no longer in the game", 1), Stack("frag", 2))
        }
        fun saved(rules: Int) = records(rules).write(bypass(world))

        assertIs<Reading.Unsupported>(records().read(saved(RULES)))
        val opened = records().opened(saved(RULES - 1)).world
        assertEquals(120.0, opened.soldier.vest?.left)
        assertEquals(150.0, opened.foes[0].helmet?.left)
        assertEquals(170.0, opened.items.last().left)
        assertTrue(opened.items.last().held)
        assertEquals(listOf("bandage" to 5, "frag" to 2), opened.soldier.bag.map { it.itemId to it.count })
        assertSameWorld(opened, records().opened(records().save(opened)).world)
    }

    @Test
    fun `Header · a place that cannot be loaded now says nothing against the save`() {
        for (trouble in listOf(IOException("The mountain is busy"), NotImplementedError())) {
            assertIs<Reading.CouldNotLook>(Records(RULES, { throw trouble }).read(saved))
        }
        assertIs<Captured.Refused>(Records(RULES, { throw IOException() }).capture(played(ticks = 1), attempt = 1, step = 1))
    }

    @Test
    fun `Header · a save from before the ground was changed never opens on the new ground`() {
        val snowed = range().copy(zones = listOf(Zone(Shape.Box(0.0, 0.0, 60.0, 60.0), Surface.SNOW, ground = 2.0)))
        assertIs<Reading.MapChanged>(records(scenario = snowed).read(saved))
    }

    @Test
    fun `Header · moving a foe or a bandage in an update costs no player his save`() {
        val moved = range().let { it.copy(foes = it.foes.map { foe -> foe.copy(pos = Vec2(1.0, 1.0)) }, items = emptyList(), cover = emptyList()) }
        assertSameWorld(played(ticks = 12, Options(Difficulty.COMMANDO)), records(scenario = moved).opened(saved).world)
    }

    @Test
    fun `Header · a world that differs from its scenario is not captured`() {
        val smaller = range().copy(lamps = listOf(Vec2(1.0, 1.0)))
        assertIs<Captured.Refused>(records(scenario = smaller).capture(played(ticks = 1), attempt = 1, step = 1))
        assertIs<Captured.Refused>(records(scenario = range().copy(id = "other")).capture(played(ticks = 1), attempt = 1, step = 1))
    }
}
