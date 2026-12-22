package app.sherdil.save

import app.sherdil.rules.Digest
import app.sherdil.rules.Part
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Stands in for the state of a module that is not merged yet. */
class Memory(val lastSeen: MutableMap<Long, Double> = sortedMapOf()) : Part {
    override fun copy() = Memory(lastSeen.toSortedMap())
    override fun digest(into: Digest) = into.addAll(lastSeen.entries) { (foe, at) ->
        add(foe)
        add(at)
    }
}

open class MemoryCodec(override val name: String = "n021") : PartCodec<Memory> {
    override fun write(part: Memory, to: SaveWriter) = to.list(part.lastSeen.entries) { (foe, at) ->
        long(foe)
        double(at)
    }

    override fun read(from: SaveReader) = Memory(from.list { long() to double() }.toMap().toSortedMap())
}

class PartTest {
    private fun recordsWith(vararg codecs: PartCodec<*>) = Records(RULES, { Place(range()) }, codecs.toList())
    private val world = played(ticks = 3).also { it.parts["n021"] = Memory(sortedMapOf(5L to 1.5, 7L to 2.5)) }

    @Test
    fun `Part · what another module remembers comes back with the world`() {
        val opened = recordsWith(MemoryCodec()).let { it.opened(it.save(world)).world }

        assertSameWorld(world, opened)
        assertEquals(2.5, (opened.parts["n021"] as Memory).lastSeen[7])
    }

    @Test
    fun `Part · a world with a part nobody can save is refused by the part's name`() {
        assertContains(assertIs<Captured.Refused>(recordsWith(MemoryCodec("n022")).capture(world, attempt = 1, step = 1)).reason, "n021")
    }

    @Test
    fun `Part · a saved part nobody can read is never dropped in silence`() {
        val saved = recordsWith(MemoryCodec()).save(world)
        assertContains(assertIs<Reading.Unsupported>(recordsWith().read(saved)).reason, "n021")
    }

    @Test
    fun `Part · a codec that reads less than it wrote is caught by the part's name`() {
        val forgetful = object : MemoryCodec() {
            override fun read(from: SaveReader) = Memory().also { from.int() }
        }
        val reading = recordsWith(forgetful).let { it.read(it.save(world)) }
        assertContains(assertIs<Reading.Damaged>(reading).reason, "n021")
    }
}
