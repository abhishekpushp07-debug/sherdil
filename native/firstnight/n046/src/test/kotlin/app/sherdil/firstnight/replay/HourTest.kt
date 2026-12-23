package app.sherdil.firstnight.replay

import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Shelf
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.save.describe
import java.lang.ref.WeakReference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** An hour of the real night, again and again. */
class HourTest {
    /** Every number of this moment. Two things with one number could be taken, shot or remembered for each other. */
    private fun World.requireUnique(name: String) {
        val people = listOf(soldier.id) + foes.map { it.id } + civilians.map { it.id }
        val all = people + items.map { it.id } + cover.map { it.id }
        assertEquals(all.size, all.toSet().size, "$name: ${all.groupBy { it }.filter { it.value.size > 1 }.keys}")
        assertTrue(all.all { it < nextId }, "$name: a number was never given out")
    }

    /** The guns of everybody: his, those on the ground and those of the enemies. Looking through a whole world takes long. */
    private fun World.requireUniqueGuns(name: String): Int {
        val guns = describe(this).filter { ".serial = " in it }.map { it.substringAfter(" = ") }
        assertEquals(guns.size, guns.toSet().size, "$name: guns $guns")
        return guns.size
    }

    /** Somebody or something that is gone never comes back under the same number. */
    private class Gone {
        private var there = emptyMap<Long, String>()
        private val gone = mutableSetOf<Long>()

        fun look(world: World, name: String) {
            val now = world.foes.associate { it.id to "${it.kind}" } + world.items.associate { it.id to it.itemId } + world.cover.associate { it.id to "${it.kind}" }
            for ((id, what) in now) {
                assertTrue(id !in gone, "$name: $what $id is back")
                assertEquals(there[id] ?: what, what, "$name: $id became something else")
            }
            gone += there.keys - now.keys
            there = now
        }
    }

    @Test
    fun `Hour · in 108,000 ticks of nights, defeats and retries every number is unique and no old roster is kept`() {
        val rosters = mutableListOf<WeakReference<Foe>>()
        val ends = mutableListOf<String>()
        var ticks = 0
        var seed = 0L
        var late = 0
        var guns = 0

        /** One night in a function of its own, so nothing here still points at it. */
        fun night() {
            seed++
            val name = "Seed $seed"
            val shelf = Shelf(FirstNight.attempt(seed))
            val attempt = shelf.attempt
            // Every other night he throws his guns away during the defence, falls and tries again, twice.
            val careless = seed % 2 == 0L
            var gone = Gone()
            var tired = false
            val first = attempt.world.foes.map { it.id }.toSet()
            while (ticks < 108_000) {
                val world = attempt.world
                if (world.status == Status.WON) break
                if (world.status == Status.LOST) {
                    if (attempt.run == 2) break
                    rosters += world.foes.map { WeakReference(it) }
                    attempt.retry()
                    gone = Gone()
                    continue
                }
                if (careless && world.tick > 2000) tired = true
                attempt.step(if (tired) Input(holdFire = true, drop = world.tick % 100 == 0L) else shelf.input())
                ticks++
                attempt.world.requireUnique(name)
                gone.look(attempt.world, name)
                if (ticks % 300 == 0) guns = maxOf(guns, attempt.world.requireUniqueGuns(name))
                late = maxOf(late, attempt.world.foes.count { it.id !in first })
            }
            ends += "${attempt.world.status} after ${attempt.run} retries"
            rosters += attempt.world.foes.map { WeakReference(it) }
        }
        while (ticks < 108_000) night()

        assertEquals(108_000, ticks)
        println("HOUR $ends, ${rosters.size} men, $late came later, $guns guns at once")
        assertTrue(guns > 10, "Only $guns guns")
        assertTrue(ends.any { it.startsWith("WON") } && ends.any { it.startsWith("LOST after 2") }, "$ends")
        assertTrue(late > 4, "Only $late men came later")
        var tries = 0
        while (rosters.any { it.get() != null } && tries++ < 100) {
            System.gc()
            Thread.sleep(10)
        }
        assertEquals(0, rosters.count { it.get() != null }, "Men of old nights are still in memory")
    }
}
