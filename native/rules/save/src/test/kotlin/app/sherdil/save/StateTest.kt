package app.sherdil.save

import app.sherdil.rules.Calibre
import app.sherdil.rules.Foe
import app.sherdil.rules.Moment
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt
import kotlin.test.Test
import kotlin.test.assertEquals

class StateTest {
    @Test
    fun `State · a world comes back exactly as it was saved`() {
        val world = fullWorld()
        val opened = records().opened(records().save(world)).world

        assertSameWorld(world, opened)
        assertEquals(world.fingerprint(), opened.fingerprint())
        assertEquals(37, opened.soldier[Slot.LONG1]?.rounds)
        assertEquals(61, opened.soldier.ammo[Calibre.MM762])
    }

    @Test
    fun `State · ids, counts and ticks above every small number come back whole, and so does the last bit of a place`() {
        val wide = 5_000_000_007
        val live = fullWorld()
        val big = World(
            live.seed, live.size, live.soldier, wide + 100, live.foes + Foe(wide, live.foes[0].kind, Vec2(Math.nextUp(0.1), 0.1), 1.0 / 3, live.foes[0].routine),
            items = live.items, zones = live.zones, scenarioId = live.scenarioId, options = live.options, weather = live.weather, lamps = live.lamps,
        )
        big.items[1].count = 70_000
        big.soldier.aim.settle = 1_700
        big.visible += wide
        big.resumeAt(Moment(wide, live.moment.random, live.lastControls))
        big.controls = big.lastControls
        assertSameWorld(big, records().opened(records().save(big)).world)
    }
}
