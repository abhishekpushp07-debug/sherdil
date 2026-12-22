package app.sherdil.save

import app.sherdil.rules.Calibre
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.scenarios.range
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit.SECONDS
import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CaptureTest {
    @Test
    fun `Capture · the game plays on while a save is written, and none of that gets into the save`() {
        val live = fullWorld()
        val before = fullWorld()
        val capture = assertIs<Capture>(records().capture(live, attempt = 1, step = 1))

        // The writer asks for the place before it writes anything, and waits there until the game has moved on.
        val writing = CountDownLatch(1)
        val moved = CountDownLatch(1)
        val slow = Records(RULES, {
            writing.countDown()
            assertTrue(moved.await(10, SECONDS))
            Place(range())
        }, listOf(MemoryCodec()))
        val saved = CompletableFuture.supplyAsync { slow.write(capture) }
        assertTrue(writing.await(10, SECONDS))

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
        moved.countDown()

        assertSameWorld(before, records().opened(saved.get(10, SECONDS)).world)
    }
}
