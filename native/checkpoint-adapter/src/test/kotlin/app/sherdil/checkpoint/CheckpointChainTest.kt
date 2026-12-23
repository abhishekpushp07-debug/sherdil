package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.Header
import app.sherdil.save.Place
import app.sherdil.save.Reading
import app.sherdil.save.Records
import java.io.IOException
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

private val PLACES = listOf("checkpoint.save", "checkpoint.previous", "checkpoint.earlier")

private class RoughDisk(val chance: Random) : Files {
    val files = sortedMapOf<String, ByteArray>()
    val mute = HashSet<ByteArray>()
    var luck = Int.MAX_VALUE; var dead = false; var trouble = ""
    fun start(l: Int) { luck = l; dead = false; trouble = "" }
    private fun <T> op(what: String, act: () -> T): T {
        if (dead) throw IOException("dead")
        if (luck-- != 0) return act()
        val way = chance.nextInt(4); trouble = " !$what way$way"
        if (way % 2 == 1) dead = true
        if (way / 2 == 1) act()
        throw IOException(what)
    }
    override fun size(name: String) = op("size $name") { files[name]?.size?.toLong() }
    override fun read(name: String) = op("read $name") { files[name]?.also { if (it in mute) throw IOException("bad sector in $name") } ?: throw IOException("No $name") }
    override fun syncFolder() = op("sync the folder") {}
    override fun rename(from: String, to: String) = op("rename $from>$to") { files[to] = files.remove(from) ?: throw IOException("No $from") }
    override fun create(name: String): Output = op("create") {
        files[name] = ByteArray(0)
        object : Output {
            override fun write(bytes: ByteArray) = op("write") { files[name] = bytes }
            override fun sync() = op("sync") {}
            override fun close() = op("close") {}
        }
    }
}

/**
 * Many attempts, two maps and three levels, with faults in the disk and damaged, newer and unreadable files in every place.
 * The steps only grow, so the highest step in the folder is the newest save.
 */
class CheckpointChainTest {
    private val maps = listOf(range(), range().copy(id = "second"))
    private fun records(rules: Int) = Records(rules, { id -> maps.find { it.id == id }?.let(::Place) })
    private val records = records(1)
    private val newer = records(2)
    private val worlds = maps.map { m -> Difficulty.entries.filter { it != Difficulty.SHERDIL }.map { d -> m.world(7, Options(d)).also { Rules.BASE.step(it, Input()) } } }
    private data class Run(val attempt: Long, val map: Int) { val level get() = (attempt % 3).toInt() }
    private fun Records.cap(run: Run, seq: Int) = capture(worlds[run.map][run.level], run.attempt, seq) as Capture
    private fun Header.run() = Run(attempt, maps.indexOfFirst { it.id == scenario })

    @Test
    fun `Chain · the newest whole save is never lost, hidden or taken for one of another run`() {
        var saves = 0
        for (seed in 1L..1_000) {
            val chance = Random(seed); val disk = RoughDisk(chance)
            val quietReads = seed % 2 == 0L // half of the chains know neither newer nor unreadable files
            var run = Run(1, 0); var most = 1L; var seq = 0
            val story = ArrayList<String>()
            fun wholes() = PLACES.mapNotNull { n -> disk.files[n]?.takeIf { it !in disk.mute }?.let { b -> (records.read(b) as? Reading.Opened)?.header?.let { n to it } } }
            fun hit(kind: String): Nothing = fail("Chain $seed: $kind\n" + story.joinToString("\n"))
            val savedRuns = HashSet<Run>()
            repeat(25) {
                disk.start(Int.MAX_VALUE)
                // The third place holds only the last save of an earlier run, so going back to that run may replace it.
                val before = wholes().filter { it.second.run() == run && it.first != "checkpoint.earlier" }.maxOfOrNull { it.second.step }
                when (chance.nextInt(20)) {
                    in 0..10 -> {
                        saves++; seq++
                        val fault = chance.nextInt(3) == 0
                        disk.start(if (fault) chance.nextInt(26) else Int.MAX_VALUE)
                        val out = CheckpointStore(disk, records).save(records.cap(run, seq))
                        val hurt = disk.trouble
                        story += "save $run#$seq$hurt -> ${out.javaClass.simpleName}"
                        disk.start(Int.MAX_VALUE)
                        val after = wholes().filter { it.second.run() == run }.maxOfOrNull { it.second.step }
                        if (before != null && (after == null || after < before)) hit("LOST newest of the run")
                        if (out == Saved.Done) savedRuns += run
                        if (out == Saved.Done && after != seq) hit("DONE but not there")
                    }
                    11 -> { run = Run(++most, 0); savedRuns.clear(); story += "new $run" }
                    12 -> { run = Run(run.attempt, 1 - run.map); savedRuns.clear(); story += "next map $run" }
                    in 13..16 -> {
                        val name = PLACES.random(chance); val old = disk.files[name]?.takeIf { it.isNotEmpty() } ?: return@repeat
                        when (chance.nextInt(if (quietReads) 3 else 5)) {
                            0 -> { disk.files[name] = old.copyOf(chance.nextInt(old.size)); story += "cut $name" }
                            1 -> { disk.files[name] = old.copyOf().also { b -> val at = chance.nextInt(b.size); b[at] = (b[at] + 1).toByte() }; story += "spoil $name" }
                            2 -> { disk.files.remove(name); story += "delete $name" }
                            3 -> { disk.files[name] = newer.write(newer.cap(run, 999)); story += "newer $name" }
                            else -> { disk.mute += old; story += "mute $name" }
                        }
                    }
                    else -> {
                        val open = CheckpointStore(disk, records).open()
                        story += "start again: ${if (open is Found.Game) "${open.header.run()}#${open.header.step} ${open.from}" else open.javaClass.simpleName}"
                        val was = run
                        run = if (open is Found.Game && (open.from != Generation.ANOTHER_RUN || chance.nextBoolean())) open.header.run() else Run(++most, 0)
                        if (run != was) savedRuns.clear()
                        story += "plays $run"
                    }
                }
                val good = wholes(); val best = good.maxByOrNull { it.second.step } ?: return@repeat
                val open = CheckpointStore(disk, records).open()
                val clear = PLACES.none { n -> disk.files[n]?.let { b -> b in disk.mute || records.read(b) is Reading.TooNew } == true }
                if (open !is Found.Game) {
                    if (clear) hit("a whole save is hidden behind $open")
                    return@repeat
                }
                if (open.header.step != best.second.step) hit("the newest is in ${best.first}, and ${open.from} was opened")
                // Once this run has a save of its own, one of another run is never offered as its own.
                if (run in savedRuns && open.header.run() != run && open.from == Generation.PREVIOUS) hit("a save of another run is called PREVIOUS")
            }
        }
        assertTrue(saves > 10_000)
    }
}
