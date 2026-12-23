package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Avoid
import app.sherdil.ai.fight.Spot
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.shootAt
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import app.sherdil.save.assertPartIsSaved
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FingerprintTest {
    private val here = Vec2(50.0, 50.0)
    private val there = Vec2(50.004, 50.0)

    private fun busy() = field().also {
        with(Pressure.of(it)) {
            strains[0] = Strain(0.4, since = 5)
            live += Grenade(by = 2, here, here, thrownTick = 3)
            spell = Spell(here, since = 5, lastDown = 9)
            lastTry = 5
            windUp = WindUp(by = 2, here)
            used[2] = 1
            flanks[4] = Flank(Avoid(here, 0.0), here)
            lastPush = 6
            pushes[6] = Spot(1, here, here)
            hurt[8] = Hurt(here, quiet = 5)
            shots[4] = Known(Avoid(here, 0.0), tick = 5)
            floors[4] = 3.0
        }
    }

    /** Every fact that decides what happens next, changed by itself. */
    private val changes = mapOf<String, Pressure.() -> Unit>(
        "hold" to { hold = true },
        "how suppressed" to { strains[0] = Strain(0.404, since = 5) },
        "suppressed since" to { strains[0] = Strain(0.4, since = 6) },
        "who is suppressed" to { strains[1] = checkNotNull(strains.remove(0)) },
        "thrower" to { live[0] = live[0].copy(by = 3) },
        "where a grenade came from" to { live[0] = live[0].copy(from = there) },
        "where it lands" to { live[0] = live[0].copy(landing = there) },
        "when it was thrown" to { live[0] = live[0].copy(thrownTick = 4) },
        "on which floor it lands" to { live[0] = live[0].copy(raised = 3.0) },
        "one more grenade" to { live += live[0] },
        "ducked place" to { spell = spell?.copy(at = there) },
        "ducked since" to { spell = spell?.copy(since = 6) },
        "last ducked" to { spell = spell?.copy(lastDown = 8) },
        "last push" to { lastPush = 7 },
        "behind what he closes in" to { pushes[6] = Spot(2, here, here) },
        "where he closes in" to { pushes[6] = Spot(1, there, here) },
        "where he will peek" to { pushes[6] = Spot(1, here, there) },
        "who closes in" to { pushes[7] = checkNotNull(pushes.remove(6)) },
        "last throw" to { lastTry = 6 },
        "where he falls back to" to { hurt[8] = Hurt(there, quiet = 5) },
        "he is down" to { hurt[8] = Hurt(null, quiet = 5) },
        "how long it is quiet" to { hurt[8] = Hurt(here, quiet = 6) },
        "who has healed" to { healed += 9 },
        "who is hurt" to { hurt[9] = checkNotNull(hurt.remove(8)) },
        "who winds up" to { windUp = windUp?.copy(by = 3) },
        "what he throws at" to { windUp = windUp?.copy(target = there) },
        "on which floor he throws" to { windUp = windUp?.copy(raised = 3.0) },
        "grenades used" to { used[2] = 2 },
        "flank round a place" to { flanks[4] = Flank(Avoid(there, 0.0), here) },
        "flank round a front" to { flanks[4] = Flank(Avoid(here, 0.1), here) },
        "where he flanks to" to { flanks[4] = Flank(Avoid(here, 0.0), there) },
        "he got there" to { flanks[4] = Flank(Avoid(here, 0.0), here, runs = false) },
        "how far he ran" to { flanks[4] = Flank(Avoid(here, 0.0), here, ticks = 1) },
        "he yelled" to { flanks[4] = Flank(Avoid(here, 0.0), here, yelled = true) },
        "he found no way" to { flanks[4] = Flank(Avoid(here, 0.0), null) },
        "who flanks" to { flanks[5] = checkNotNull(flanks.remove(4)) },
        "where he heard a shot" to { shots[4] = Known(Avoid(there, 0.0), tick = 5) },
        "from which side he heard it" to { shots[4] = Known(Avoid(here, 0.1), tick = 5) },
        "when he heard it" to { shots[4] = Known(Avoid(here, 0.0), tick = 6) },
        "on which floor he heard it" to { shots[4] = Known(Avoid(here, 0.0), tick = 5, raised = 3.0) },
        "on which floor he saw him" to { floors[4] = 2.0 },
        "who saw him there" to { floors[5] = checkNotNull(floors.remove(4)) },
        "who heard it" to { shots[5] = checkNotNull(shots.remove(4)) },
        "who used them" to { used[3] = checkNotNull(used.remove(2)) },
    )

    @Test
    fun `Fingerprint · suppression and grenades count`() {
        val plain = busy().fingerprint()
        for ((name, change) in changes) {
            val world = busy()
            val twin = world.copy()
            assertEquals(plain, twin.fingerprint(), "A copy is the same")
            Pressure.of(twin).change()
            assertNotEquals(plain, twin.fingerprint(), "The fingerprint misses: $name")
            assertEquals(twin.fingerprint(), twin.copy().fingerprint(), "The copy loses: $name")
            assertEquals(plain, world.fingerprint(), "The copy shares: $name")
        }
    }

    @Test
    fun `Fingerprint · a copy made in the middle of a siege plays on alike`() {
        val rules = Rules.BASE.with(Stage.FIRE) { world ->
            // Somebody fires past the soldier now and then.
            if (world.tick % 25 == 0L) shootAt(world, world.foes[0], Weapon.LMG, world.foes[1], chance = 0.5)
        }.withPressure()
        fun World.play(ticks: Int): List<Event> = (1..ticks).flatMap {
            rules.step(this, Input(aad = tick >= 60, holdFire = true))
            events.toList()
        }
        fun siege() = field().also {
            it.soldier.hp = 1e9
            it.piece(CoverKind.SANDBAG_WALL, 10.0, 48.8, 90.0, 49.4)
            for (at in listOf(Vec2(45.0, 28.0), Vec2(55.0, 75.0))) it.man(at.x, at.y, FoeKind.GOLABAAZ).also { man -> man.heading = PI; man.hp = 1e9 }
        }

        val moments = mapOf<Int, (Pressure) -> Boolean>(
            250 to { it.windUp != null },
            285 to { it.grenades.size == 1 },
            // A second throw is due in the stretch that follows.
            385 to { it.windUp == null && it.grenades.isEmpty() && it.used.values.sum() == 1 },
            // The thrower has a single grenade left.
            600 to { 2 in it.used.values },
        )
        for ((ticks, isNow) in moments) {
            val world = siege()
            world.play(ticks)
            assertTrue(isNow(Pressure.of(world)), "The moment after $ticks ticks is the right one")
            val twin = world.copy()
            val events = world.play(300)
            assertEquals(events, twin.play(300))
            assertEquals(world.fingerprint(), twin.fingerprint())
            assertTrue(events.any { it is Exploded } && events.any { it is Suppressed }, "Something happened")
        }
    }

    @Test
    fun `Fingerprint · an older save can still be read`() {
        val now = SaveWriter().also { PressureCodec.write(Pressure().also { it.lastPush = 6 }, it) }.done()
        // The third version ended before the floors, the second before the shots they heard, and the first before those who healed. Each list is empty here and takes four bytes.
        for ((version, missing) in listOf(3 to 4, 2 to 8, 1 to 12)) {
            val old = SaveReader(now.copyOf(now.size - missing))
            assertEquals(6, PressureCodec.read(old, version).lastPush)
            old.finish("It")
        }
    }

    @Test
    fun `Fingerprint · what an older save knows of grenades and shots lies on the ground`() {
        val part = Pressure().also {
            it.live += Grenade(by = 2, here, there, thrownTick = 3)
            it.windUp = WindUp(by = 3, there)
            it.shots[4] = Known(Avoid(here, 0.5), tick = 7)
        }
        val now = SaveWriter().also { PressureCodec.write(part, it) }.done()
        // Each height is the last thing of its own entry. Empty lists and what was never set stand between them.
        val old = SaveWriter().also {
            with(it) {
                flag(false); list(part.strains.entries) {}
                list(part.live) { one -> long(one.by); point(one.from); point(one.landing); long(one.thrownTick) }
                optional(part.spell) {}; optional(part.lastTry) {}
                optional(part.windUp) { one -> long(one.by); point(one.target) }
                optional(part.lastPush) {}
                list(part.used.entries) {}; list(part.flanks.entries) {}; list(part.pushes.entries) {}; list(part.hurt.entries) {}; list(part.healed) {}
                list(part.shots.entries) { (who, shot) -> long(who); point(shot.at); double(shot.front.heading); long(shot.tick) }
            }
        }.done()
        assertEquals(now.size - 3 * 8 - 4, old.size)
        val read = PressureCodec.read(SaveReader(old), 3)
        assertEquals(listOf(part.live, part.windUp, part.shots), listOf(read.live, read.windUp, read.shots))
    }

    @Test
    fun `Fingerprint · a save keeps every field`() = assertPartIsSaved(PressureCodec, Pressure().also {
        it.hold = true
        it.strains += mapOf(0L to Strain(0.4, since = 5), 7L to Strain(0.6, since = 8))
        it.live += Grenade(by = 2, here, there, thrownTick = 3)
        it.live += Grenade(by = 3, there, here, thrownTick = 4, raised = 3.0)
        it.spell = Spell(here, since = 5, lastDown = 9)
        it.lastPush = 6
        it.pushes += mapOf(6L to Spot(1, here, there), 7L to Spot(2, there, here))
        it.lastTry = 5
        it.hurt += mapOf(8L to Hurt(here, quiet = 5), 9L to Hurt(null, quiet = 5))
        it.healed += setOf(4L, 9L)
        it.floors += mapOf(3L to 3.0, 6L to 1.5)
        it.shots += mapOf(3L to Known(Avoid(here, 0.5), tick = 7, raised = 3.0), 6L to Known(Avoid(there, 1.5), tick = 8))
        it.windUp = WindUp(by = 2, here, raised = 3.0)
        it.used += mapOf(2L to 1, 3L to 2)
        it.flanks += mapOf(4L to Flank(Avoid(here, 0.5), there, ticks = 8, yelled = true), 5L to Flank(Avoid(there, 1.5), null))
    })
}
