package app.sherdil.save

import app.sherdil.rules.Digest
import app.sherdil.rules.Part
import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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
    override val version = 1
    override fun write(part: Memory, to: SaveWriter) = to.list(part.lastSeen.entries) { (foe, at) ->
        long(foe)
        double(at)
    }

    override fun read(from: SaveReader, version: Int) = Memory(from.list { long() to double() }.toMap().toSortedMap())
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

    private fun reader(read: (SaveReader) -> Memory) = object : MemoryCodec() {
        override fun read(from: SaveReader, version: Int) = read(from)
    }

    private fun deep(level: Int): Int = 1 + deep(level + 1)

    @Test
    fun `Part · whatever a codec does wrong while it reads, the answer names its part and nothing escapes`() {
        val saved = recordsWith(MemoryCodec()).save(world)
        val wrong = mapOf(
            "reads too little" to reader { from -> Memory().also { from.int() } },
            "reads too much" to reader { from -> Memory().also { repeat(9) { from.long() } } },
            "throws" to reader { error("boom") },
            "is unfinished" to reader { TODO() },
            "never ends" to reader { Memory().also { deep(0) } },
        )
        for ((what, codec) in wrong) {
            assertContains(assertIs<Reading.Unsupported>(recordsWith(codec).read(saved), "A codec that $what").reason, "n021")
        }
    }

    @Test
    fun `Part · a codec that fails while it writes is named`() {
        val broken = object : MemoryCodec() {
            override fun write(part: Memory, to: SaveWriter) = TODO()
        }
        assertContains(assertFailsWith<IllegalStateException> { recordsWith(broken).save(world) }.message.orEmpty(), "n021")
    }

    @Test
    fun `Part · two codecs with one name are refused at once`() {
        assertFailsWith<IllegalArgumentException> { recordsWith(MemoryCodec(), MemoryCodec()) }
    }

    /** The second version of the part keeps whole seconds. */
    private class SecondMemoryCodec : MemoryCodec() {
        override val version = 2
        override fun write(part: Memory, to: SaveWriter) = to.list(part.lastSeen.entries) { (foe, at) ->
            long(foe)
            int(at.toInt())
        }

        override fun read(from: SaveReader, version: Int) =
            Memory(from.list { long() to if (version == 1) double() else int().toDouble() }.toMap().toSortedMap())
    }

    @Test
    fun `Part · a new layout of one part still reads the old one, and an older game leaves it alone`() {
        val (first, second) = recordsWith(MemoryCodec()) to recordsWith(SecondMemoryCodec())
        assertSameWorld(world, second.opened(first.save(world)).world)

        val newer = second.save(world)
        assertEquals(2.0, (second.opened(newer).world.parts["n021"] as Memory).lastSeen[7])
        assertContains(assertIs<Reading.TooNew>(first.read(newer)).reason, "n021")
    }
}
