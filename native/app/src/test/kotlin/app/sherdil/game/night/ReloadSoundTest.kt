package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class ReloadSoundTest {
    private class Run(val weapon: Weapon, rounds: Int = 1, reserve: Int = weapon.magazine, fire: Boolean = false) {
        private val post = chowki7()
        private val lane = post.scenario.copy(soldier = Vec2(25.0, 181.0), foes = listOf(
            ScenarioFoe(101L, FoeKind.BANDOOKCHI, Vec2(25.0, 175.0))))
        val game = NightSession(Attempt(post.copy(scenario = lane), Rules.BASE, 7L, Options(autoReload = false)))
        val world = game.world
        private val man = world.soldier
        val gun = Gun(709L, weapon, rounds)
        private val calibre = requireNotNull(weapon.calibre)
        val spare get() = man.ammo[calibre]
        private val pcm = ShortArray(3200)
        private val patrol: PatrolStart
        val rig get() = patrol.pose(man.id)
        val starts = mutableListOf<SoundStart>()
        val mix = FieldMix { starts.add(it) }.apply { prepare(); enable(true) }

        init {
            man.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
            man[man.hand] = gun
            man.ammo.take(calibre, spare)
            man.ammo.add(calibre, reserve)
            patrol = PatrolStart(game)
            if (!fire) game.toggleAutoFire()
            game.sound = { mix.observe(patrol, .0) }
            game.frame(0L)
            game.reload()
        }

        fun advance(ticks: Int = 1) {
            val time = (world.tick + ticks) * 33_333_334L
            assertEquals(ticks, game.frame(time))
            // A second submission of this pose must not replay a contact.
            val before = world.fingerprint()
            mix.observe(patrol, .0)
            assertEquals(before, world.fingerprint())
            repeat(ticks) { mix.render(pcm) }
            rig.matrices(world)
        }

        fun cues() = starts.map { it.tick.toInt() to it.id.name }

        fun checkTiming() {
            for (cue in starts) {
                assertFalse(cue.echo)
                assertEquals((cue.tick - 1L) * 1600L, cue.frame)
            }
        }
    }

    @Test fun insasReleaseAndSeatMatchTheActualHandAndReserve() {
        val r = Run(Weapon.INSAS)
        var moving = 0
        for (tick in 1..72) {
            r.advance()
            if (r.rig.magazineDelta != null) moving++
            if (tick == 22) assertTrue(r.world.events.contains(Event.ReloadMid(Weapon.INSAS)))
            if (tick in 23..71) assertNotNull("magazine at $tick", r.rig.magazineDelta)
            assertEquals(if (tick == 72) 0 else 20, r.spare)
            assertEquals(if (tick == 72) 21 else 1, r.gun.rounds)
        }
        assertTrue(moving >= 49)
        assertNull(r.rig.magazineDelta)
        assertEquals(listOf(22 to "MAG_OUT", 72 to "MAG_IN"), r.cues())
        r.checkTiming()
    }

    @Test fun actualShotCancelsTheSecondShellAndLeavesItsReport() {
        val r = Run(Weapon.SHOTGUN, rounds = 0, reserve = 2, fire = true)
        repeat(17) { r.advance() }
        assertEquals(1, r.gun.rounds)
        assertEquals(1, r.spare)
        assertTrue(r.world.soldier.action is Action.Reload)
        r.advance()
        assertTrue(r.world.events.contains(Event.ReloadCancelled(Weapon.SHOTGUN)))
        assertEquals(1, r.world.events.count { it is Event.Shot })
        repeat(22) { r.advance() }
        assertEquals(0, r.gun.rounds)
        assertEquals(1, r.spare)
        assertEquals(listOf(17 to "SHELL_IN", 18 to "PUMP"), r.cues().filter {
            it.second in setOf("SHELL_IN", "PUMP") })
        r.checkTiming()
    }

    @Test fun twoUninterruptedShellsSoundEvenThoughTheRulesAnnounceOnlyTheLast() {
        val r = Run(Weapon.SHOTGUN, rounds = 0, reserve = 2)
        repeat(4) { r.advance(4) }
        r.advance()
        assertFalse(r.world.events.any { it is Event.ReloadDone })
        repeat(4) { r.advance(4) }
        r.advance()
        assertTrue(r.world.events.contains(Event.ReloadDone(Weapon.SHOTGUN)))
        assertEquals(2, r.gun.rounds)
        assertEquals(0, r.spare)
        assertEquals(listOf(17 to "SHELL_IN", 34 to "SHELL_IN"), r.cues())
        r.checkTiming()
    }

    @Test fun rollingBeforeTheBoxSeatsNeverPlaysAFalseLatch() {
        val r = Run(Weapon.INSAS)
        repeat(71) { r.advance() }
        r.game.roll()
        r.advance()
        assertTrue(r.world.events.contains(Event.ReloadCancelled(Weapon.INSAS)))
        repeat(15) { r.advance() }
        assertEquals(1, r.gun.rounds)
        assertEquals(20, r.spare)
        assertEquals(listOf(22 to "MAG_OUT"), r.cues().filter { it.second.startsWith("MAG_") })
    }

    @Test fun lidAndBoltCloseOnTheirFinalDrawnTickAndDoNotUseABox() {
        for (weapon in listOf(Weapon.SNIPER, Weapon.LMG)) {
            val r = Run(weapon, reserve = 1)
            val total = reloadTicks(weapon)
            var open = -1
            for (tick in 1..total) {
                r.advance()
                if (r.world.events.contains(Event.ReloadMid(weapon))) {
                    open = tick
                    assertNotNull(r.rig.mechanism)
                }
                if (tick == total - 1) assertNotNull(r.rig.mechanism)
            }
            assertTrue(open in 2 until total)
            assertNull(r.rig.mechanism)
            val action = if (weapon == Weapon.SNIPER) "BOLT" else "BELT"
            assertEquals(listOf(open to "${action}_OPEN", total to "${action}_CLOSE"), r.cues())
            r.checkTiming()
        }
    }
}
