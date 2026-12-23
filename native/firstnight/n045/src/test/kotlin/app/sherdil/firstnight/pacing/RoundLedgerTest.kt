package app.sherdil.firstnight.pacing

import app.sherdil.ai.fight.giveGun
import app.sherdil.ai.fight.takeGun
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Shelf
import app.sherdil.rules.Calibre
import app.sherdil.rules.DropPack
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private val quiet = Input(holdFire = true)

/** Everything of one yard that he can reach without a step: rounds for his rifle, others, and two guns. */
private val YARD = Scenario(
    "yard", Size(80.0, 80.0), Vec2(40.0, 40.0),
    items = listOf(ScenarioItem(1, "ammo_7.62_ball", Vec2(40.5, 40.0), 40), ScenarioItem(2, "ak", Vec2(40.0, 40.5)), ScenarioItem(3, "ammo_5.56_ball", Vec2(43.0, 40.0), 30)),
    foes = listOf(ScenarioFoe(10, FoeKind.BANDOOKCHI, Vec2(40.0, 25.0))),
)

/** The books are compared after every tick, so a mistake shows at once and cannot be made good later. */
private class Fight(val world: World, val rules: Rules = Rules.BASE) {
    val ledger = RoundLedger(world)

    fun step(input: Input) = apply {
        rules.step(world, input)
        ledger.afterTick()
        assertEquals(emptyList(), ledger.problems(), "Tick ${world.tick}")
    }

    fun press(input: Input) = step(input).step(quiet)

    fun until(input: Input, done: () -> Boolean) {
        repeat(600) { if (done()) return else step(input) }
        error("It never happened")
    }
}

class RoundLedgerTest {
    @Test
    fun `Rounds · a fight with a reload, a swap and things he puts down and takes balances for each calibre`() {
        val fight = Fight(YARD.world(seed = 3), Rules.BASE.with(Stage.DAMAGE) { world -> world.foes.forEach { it.hp = 100.0 } })
        val soldier = fight.world.soldier
        fight.until(Input()) { fight.ledger[Calibre.MM556].fired >= 7 }
        val before = soldier.ammo[Calibre.MM556]
        fight.press(quiet.copy(reload = true))
        fight.until(quiet) { soldier.ammo[Calibre.MM556] < before }
        fight.press(quiet.copy(swap = Slot.SIDE))
        fight.until(Input()) { fight.ledger[Calibre.MM9].fired >= 2 }
        fight.press(quiet.copy(dropPack = DropPack("ammo_9mm_ball", 11)))
        fight.press(quiet.copy(take = 1))
        fight.press(quiet.copy(take = 2))
        val ak = assertNotNull(Slot.entries.map { soldier[it] }.find { it?.weapon?.id == "ak" })
        fight.press(quiet.copy(swap = Slot.entries.first { soldier[it] === ak }))
        fight.until(Input()) { fight.ledger[Calibre.MM762].fired >= 3 }
        val left = ak.rounds
        // The hands need a moment before they let go of it.
        fight.until(quiet) { fight.press(quiet.copy(drop = true)).world.items.any { it.gun === ak } }

        val nine = fight.ledger[Calibre.MM9]
        assertEquals(listOf(11, 11), listOf(nine.discarded, nine.onTheGround))
        val rifle = fight.ledger[Calibre.MM762]
        assertEquals(Rounds(start = 0, laid = 70, collected = 70, fired = 30 - left, discarded = left), rifle)
        assertEquals(40, rifle.carried)
    }

    @Test
    fun `Rounds · the gun of a man who gives up counts, also when he takes it again or the player does`() {
        val fight = Fight(YARD.copy(items = emptyList()).world(seed = 3), Rules.BASE.with(Stage.ITEMS) { world ->
            val man = world.foes.single()
            when (world.tick) {
                2L -> assertNotNull(takeGun(world, man)).let { gun ->
                    gun.rounds = 13
                    world.addItem(gun.weapon.id, man.pos, gun = gun)
                }
                4L -> world.items.last().let { item ->
                    giveGun(world, man, checkNotNull(item.gun))
                    world.items -= item
                }
                // Some guns become another one when they fall.
                6L -> assertNotNull(takeGun(world, man)).let { gun -> world.addItem(gun.weapon.id, world.soldier.pos, gun = world.newGun(gun.weapon, rounds = 5)) }
            }
        })
        val calibre = assertNotNull(FoeKind.BANDOOKCHI.weapon.calibre)
        fun men() = fight.ledger[calibre].run { listOf(fromMen, backToMen, collected, onTheGround) }
        repeat(3) { fight.step(quiet) }
        assertEquals(listOf(13, 0, 0, 13), men())
        repeat(2) { fight.step(quiet) }
        assertEquals(listOf(13, 13, 0, 0), men())
        repeat(2) { fight.step(quiet) }
        assertEquals(listOf(18, 13, 0, 5), men())
        fight.press(quiet.copy(take = fight.world.items.last().id))
        assertEquals(listOf(18, 13, 5, 0), men())
    }

    @Test
    fun `Rounds · a round that comes from nowhere or vanishes is told`() {
        val world = YARD.world(seed = 3)
        val ledger = RoundLedger(world)
        world.soldier.ammo.take(Calibre.MM9, 1)
        world.items.first { it.itemId == "ammo_7.62_ball" }.count++
        val problems = ledger.problems()
        assertEquals(2, problems.size, "$problems")
        assertTrue(problems[0].startsWith("He has") && problems[0].contains(" 9mm") && problems[1].contains("7.62"), "$problems")
    }

    /** What the ledger says after a tick on which this happens. */
    private fun after(happens: (World) -> Unit): List<String> {
        val world = YARD.world(seed = 3)
        val ledger = RoundLedger(world)
        val rules = Rules.BASE.with(Stage.ITEMS) { if (it.tick == 2L) happens(it) }
        repeat(3) {
            rules.step(world, quiet)
            ledger.afterTick()
        }
        return ledger.problems()
    }

    @Test
    fun `Rounds · a gun that vanishes, comes from nowhere or is there twice is told, loaded or empty`() {
        assertEquals(emptyList(), after { })
        for (rounds in listOf(30, 0)) {
            assertContains(after { world -> world.items.first { it.itemId == "ak" }.gun!!.rounds = rounds; world.items.removeAll { it.itemId == "ak" } }.first(), "vanished from the ground")
            assertContains(after { it.addItem("ak", it.soldier.pos, gun = it.newGun(Weapon.AK, rounds)) }.first(), "lies there from nowhere")
            assertContains(after { it.soldier[Slot.LONG1] = it.newGun(Weapon.AK, rounds) }.first(), "in his hands from nowhere")
            assertContains(after { it.soldier.gun!!.rounds = rounds; it.soldier[Slot.LONG0] = null }.first(), "vanished from his hands")
            val twice = after { world -> world.items.first { it.itemId == "ak" }.gun!!.let { gun -> gun.rounds = rounds; world.addItem("ak", world.soldier.pos, gun = gun.copy()) } }
            assertTrue(twice.any { "is there 2 times" in it }, "$twice")
        }
        // A man keeps the gun that lies there too.
        val both = after { world -> takeGun(world, world.foes.single())!!.let { gun -> world.addItem(gun.weapon.id, world.soldier.pos, gun = gun); giveGun(world, world.foes.single(), gun) } }
        assertTrue(both.any { "is there 2 times" in it }, "$both")
    }

    @Test
    fun `Rounds · the first night balances on every tick, in the hands of the careful player`() {
        for (seed in 1L..2L) {
            val shelf = Shelf(FirstNight.attempt(seed, Options()))
            val ledger = RoundLedger(shelf.attempt.world)
            var killed = 0
            while (shelf.playing) {
                shelf.step()
                ledger.afterTick()
                killed += shelf.attempt.world.events.count { it is Event.Kill }
                assertEquals(emptyList(), ledger.problems(), "Seed $seed, tick ${shelf.attempt.world.tick}")
            }
            val rifle = ledger[Calibre.MM556]
            assertTrue(killed > 0 && rifle.fired > 0 && rifle.collected > 0, "Nothing happened in seed $seed: $rifle")
        }
    }
}
