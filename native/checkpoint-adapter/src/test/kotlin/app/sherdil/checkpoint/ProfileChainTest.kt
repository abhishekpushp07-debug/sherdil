package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.save.Best
import app.sherdil.save.Claim
import app.sherdil.save.Language
import app.sherdil.save.LevelBook
import app.sherdil.save.MOST_IZZAT
import app.sherdil.save.Profile
import java.io.IOException
import java.nio.ByteBuffer
import java.util.zip.CRC32
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The game is killed here. */
private class Killed : Error()

/** A disk in memory. One operation of a call may fail, stop the game or tear the file, and a tear may be at any byte. */
private class ShakyDisk(private val chance: Random, private val hides: Boolean = false) : Files {
    val files = HashMap<String, ByteArray>()

    /** Counts down to the operation that goes wrong. */
    var luck = Int.MAX_VALUE
    private var dead = false

    /** What happened to the last call, in words. */
    var trouble = ""

    fun start(luck: Int) {
        this.luck = luck
        dead = false
        trouble = ""
    }

    /** Answers with what is left undone: the caller does its work before this, or not at all. */
    private fun <T> op(what: String, tear: (() -> Unit)? = null, act: () -> T): T {
        if (dead) throw Killed()
        if (luck-- != 0) return act()
        val way = chance.nextInt(if (tear == null) 4 else 6)
        trouble = "$what way $way"
        if (way % 2 == 1) dead = true
        if (way / 2 == 1) act()
        if (way / 2 == 2) tear!!()
        throw if (dead) Killed() else IOException(what)
    }

    /** When it hides, a file that is there sometimes seems to be missing. */
    override fun size(name: String) = if (hides && luck == 0) { luck--; trouble = "hidden $name"; null } else op("size $name") { files[name]?.size?.toLong() }
    override fun read(name: String) = op("read $name") { files[name] ?: throw IOException("No $name") }
    override fun rename(from: String, to: String) = op("rename $from") { files[to] = files.remove(from) ?: throw IOException("No $from") }
    override fun syncFolder() = op("sync the folder") {}
    override fun create(name: String): Output = op("create $name") {
        files[name] = ByteArray(0)
        object : Output {
            override fun write(bytes: ByteArray) = op("write $name", { files[name] = bytes.copyOf(chance.nextInt(bytes.size)) }) { files[name] = bytes }
            override fun sync() = op("sync $name") {}
            override fun close() = op("close $name") {}
        }
    }
}

class ProfileChainTest {
    /** A whole profile, but of a format that this game does not know. */
    private val newer = Profile().write().let { bytes ->
        val body = ByteBuffer.wrap(bytes).putInt(4, 9)
        body.putInt(bytes.size - 4, CRC32().apply { update(bytes, 0, bytes.size - 4) }.value.toInt()).array()
    }
    private val names = listOf("profile.save", "profile.copy")

    /** There are two missions, so most attempts play one that was won before. */
    private fun mission(attempt: Long) = if (attempt % 2 == 0L) "camp" else "ridge"

    /** Every call is made on a new store, as after a restart. Numbers of attempts are never used twice. */
    private fun chain(seed: Long, hides: Boolean = false): Pair<Int, Int> {
        val chance = Random(seed)
        val disk = ShakyDisk(chance, hides)
        val paid = HashSet<Claim>()
        val story = ArrayList<String>()
        val open = ArrayList<Long>()
        var next = 1L
        var faults = 0

        // What the disk must still have. A file that is spoilt from outside may take it away.
        val choices = HashMap<Class<*>, Enum<*>>()
        var levels = LevelBook()

        /** An attempt whose begin failed is asked for again, because no tick of it has been played. */
        var retry: Long? = null
        repeat(80) {
            disk.start(if (chance.nextInt(3) == 0) chance.nextInt(45) else Int.MAX_VALUE)
            var told: Enum<*>? = null
            var won: Pair<String, Best>? = null
            val call: Pair<String, ProfileStore.() -> Set<Claim>> = when (chance.nextInt(10)) {
                0 -> (retry ?: next++.also { open += it }).let { "begin $it" to { begin(it) } }
                1 -> if (chance.nextBoolean()) Language.entries.random(chance).let { "choose $it" to { chooseLanguage(it.also { told = it }) } }
                    else Difficulty.entries.random(chance).let { "choose $it" to { chooseLevel(it.also { told = it }) } }
                2 -> names.random(chance).let { name ->
                    val old = disk.files[name]?.takeIf { it.isNotEmpty() }
                    when (chance.nextInt(4)) {
                        0 -> disk.files.remove(name)
                        // One byte wrong, cut at any byte, or whole and from a newer game.
                        1 -> old?.let { disk.files[name] = it.copyOf().also { b -> val at = chance.nextInt(b.size); b[at] = (b[at] + 1).toByte() } }
                        2 -> old?.let { disk.files[name] = it.copyOf(chance.nextInt(it.size)) }
                        else -> disk.files[name] = newer
                    }
                    "spoilt $name" to { emptySet() }
                }
                3, 4 -> if (retry != null || open.isEmpty()) "nothing" to { emptySet() } else open.random(chance).let { attempt ->
                    val best = Best(chance.nextLong(1, 99))
                    "win $attempt $best" to { win(attempt, mission(attempt), best.also { won = mission(attempt) to it }) { izzat -> izzat - 1 }.pay }
                }
                else -> if (retry != null || open.isEmpty()) "nothing" to { emptySet() } else Claim(open.random(chance), "abc".random(chance).toString()).let { "$it" to { claim(it) } }
            }
            val pays = try { ProfileStore(disk).(call.second)() } catch (_: IOException) { null } catch (_: Killed) { null }
            if (call.first.startsWith("begin")) retry = if (pays == null) open.last() else null
            if (disk.trouble != "") faults++
            story += "${call.first} ${disk.trouble} -> $pays"
            disk.start(Int.MAX_VALUE)
            val profile = ProfileStore(disk).open()
            assertEquals(MOST_IZZAT - profile.claimed.count { "_won" in it.result }, profile.izzat, "Seed $seed: izzat and the missions won do not fit\n${story.takeLast(25).joinToString("\n")}")
            // One that the profile does not know can never be paid.
            for (attempt in profile.counted intersect profile.attempts) assertTrue(profile.claimed.any { it.result == mission(attempt) + "_won" }, "Seed $seed: attempt $attempt is over and was never paid")
            if (call.first.startsWith("spoilt")) levels = LevelBook()
            if (pays == null || call.first.startsWith("spoilt")) choices.clear()
            if (pays != null) {
                told?.let { choices[it.javaClass] = it }
                won?.let { (mission, best) -> levels = levels.record(mission, best) }
            }
            for (kept in choices.values) assertContains(listOf<Any>(profile.language, profile.levels.chosen), kept, "Seed $seed: a choice is lost")
            for ((mission, best) in levels.best) assertEquals(profile.levels, profile.levels.record(mission, best), "Seed $seed: a win is lost")
            for (claim in pays.orEmpty()) assertTrue(paid.add(claim), "Seed $seed paid twice: $claim\n${story.takeLast(25).joinToString("\n")}")
        }
        return paid.size to faults
    }

    @Test
    fun `Profile · long chains of restarts, torn writes and spoilt files never pay a result twice`() {
        val runs = (1L..6_000).map { chain(it) + chain(-it, hides = true) }
        assertTrue(runs.sumOf { it.first } > 50_000 && runs.sumOf { it.second } > 50_000, "Too little was paid or went wrong to prove anything")
    }

    private operator fun Pair<Int, Int>.plus(other: Pair<Int, Int>) = first + other.first to second + other.second
}
