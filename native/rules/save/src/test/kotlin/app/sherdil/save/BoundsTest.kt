package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Guard
import app.sherdil.rules.Gun
import app.sherdil.rules.ITEM_ROWS
import app.sherdil.rules.Input
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Rules
import app.sherdil.rules.Shelter
import app.sherdil.rules.Slot
import app.sherdil.rules.Stack
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.ZoneTerrain
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertIs

/** What requirePlayable forbids, in bytes that somebody else wrote. Without each line of it one of these opened. */
class BoundsTest {
    @Test
    fun `Playable · guns or rounds in the bag, a side that is none and serials still to be given out are refused`() {
        val broken = listOf<Pair<String, (World) -> Unit>>(
            "bag cannot hold ak" to { it.soldier.bag += Stack("ak", 1) },
            "bag cannot hold ammo_9mm" to { it.soldier.bag += Stack(ITEM_ROWS.first { row -> row.calibre == Calibre.MM9 }.id, 1) },
            "cannot use cover" to { it.soldier.shelter = Shelter(1, 0.0, Guard.DUCKED, side = 2) },
            "higher than any floor" to { it.soldier.raised = 1e9 },
            "higher than any floor" to { it.foes[0].raised = 1e9 },
            "higher than any floor" to { it.items[0].raised = 1e9 },
            "next id" to { it.soldier.action = Action.Reload(gun = it.nextId, ReloadStage.START, 3) },
            "next id" to { it.soldier.aim.settledGun = it.nextId },
            "next id" to { it.soldier[Slot.LONG1] = Gun(it.nextId, Weapon.AK) },
        )
        for ((why, change) in broken) {
            val reading = records().read(records().write(bypass(played(ticks = 3).also(change))))
            assertContains(assertIs<Reading.Unsupported>(reading, "$why was opened").reason, why)
        }
    }

    @Test
    fun `Header · a hill in the middle of flat ground is another ground`() {
        val hill = object : Terrain {
            override fun height(at: Vec2) = if (at.x in 20.0..40.0 && at.y in 40.0..80.0) 3.0 else 0.0
            override fun surface(at: Vec2) = ZoneTerrain(range().zones).surface(at)
        }
        val flat = Records(RULES, { Place(range()) })
        val plain = range()
        val raised = plain.world(seed = 7).let {
            World(it.seed, it.size, it.soldier, it.nextId, it.foes, items = it.items, cover = it.cover, zones = plain.zones, scenarioId = plain.id, weather = plain.weather, lamps = plain.lamps, terrain = hill)
        }.also { Rules.BASE.step(it, Input()) }
        assertContains(assertIs<Captured.Refused>(flat.capture(raised, attempt = 1, step = 1)).reason, "ground")
    }
}
