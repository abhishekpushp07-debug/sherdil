package app.sherdil.watch

import app.sherdil.actors.cues.Cues
import app.sherdil.actors.hold.Recent
import app.sherdil.rules.Event
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
import kotlin.math.asin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ViewKickTest {
    /** After one tick of a long burst: his aim, the ticks since his last shot, how far the kick lifts the view, and how high the camera looks. */
    private class Tick(val aim: Any?, val since: Long?, val degrees: Double, val pitch: Double)

    private fun burst(kicks: Boolean): List<Tick> {
        // Under the bare rules nobody shoots back, and he fires for as long as somebody stands.
        val world = TAKES.getValue("breaking")().world
        for (foe in world.foes) foe.hp = 2000.0
        world.soldier[Slot.LONG0] = Gun(900, Weapon.LMG)
        val man = Man(world.soldier.id)
        val cues = Cues()
        val recent = Recent(world.soldier.id)
        val kick = ViewKick()
        val view = Player(kicks = kicks)
        var shot: Long? = null
        return List(240) {
            Rules.BASE.step(world, Input())
            cues.observe(world)
            man.observe(world, cues)
            recent.observe(world)
            if (world.events.any { it is Event.Shot && it.who == world.soldier.id }) shot = world.tick
            val ahead = view.follow(world, mapOf(world.soldier.id to man)).ahead
            Tick(recent.aim(), shot?.let { world.tick - it }, kick.after(world), Math.toDegrees(asin(ahead.y)))
        }
    }

    @Test
    fun `the view goes up on every shot, never climbs and is back after four ticks`() {
        val with = burst(kicks = true)
        val without = burst(kicks = false)
        // Each round of a burst comes before the view is back from the one before.
        var burst = 0
        val longest = with.maxOf { if (it.since == 0L) ++burst else { if (it.since == null || it.since >= 4) burst = 0; burst } }
        assertTrue(longest >= 8, "The longest burst has $longest rounds")
        for ((a, b) in with zip without) {
            assertEquals(b.aim, a.aim)
            assertEquals(a.degrees, a.pitch - b.pitch, 1e-6)
            assertTrue(a.degrees in 0.0..0.2)
            if (a.since == 0L) assertTrue(a.degrees >= 0.15)
            if (a.since == null || a.since >= 4) assertEquals(0.0, a.degrees)
        }
    }
}
