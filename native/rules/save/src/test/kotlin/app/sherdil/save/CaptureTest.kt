package app.sherdil.save

import app.sherdil.rules.Calibre
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals

class CaptureTest {
    @Test
    fun `Capture · everything changes before the save is written, and none of that gets into it`() {
        val live = fullWorld()
        val before = fullWorld()
        val capture = assertIs<Capture>(records().capture(live, attempt = 1, step = 1))

        repeat(10) { Rules.BASE.step(live, Input(mx = 1.0)) }
        assertNotEquals(before.soldier.pos, live.soldier.pos)
        live.soldier.gun!!.rounds = 1
        live.soldier.ammo.take(Calibre.MM556, 80)
        live.soldier.aim.settle = 0
        live.items[0].gun!!.rounds = 0
        live.items.removeLast()
        live.cover[0].hp = 1.0
        live.removeCover(13)
        live.foes[0].pos = Vec2(1.0, 1.0)
        live.civilians[0].pos = Vec2(1.0, 1.0)
        live.visible.clear()
        live.rng.next()
        (live.parts["n021"] as Memory).lastSeen.clear()

        assertSameWorld(before, records().opened(records().write(capture)).world)
    }

    @Test
    fun `Copy · a run that is over is over in its copy too`() = assertEquals(Status.WON, played(ticks = 1).also { it.status = Status.WON }.copy().status)
}
