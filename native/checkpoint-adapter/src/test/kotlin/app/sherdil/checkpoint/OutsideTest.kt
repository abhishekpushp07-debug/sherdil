package app.sherdil.checkpoint

import app.sherdil.rules.Digest
import app.sherdil.rules.Part
import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import app.sherdil.save.assertPartIsSaved
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

/** This build sees the save module only from outside, as the modules of the enemies do. */
class OutsideTest {
    private class Squad(val members: MutableList<Long>, var alarm: Double) : Part {
        override fun copy() = Squad(members.toMutableList(), alarm)
        override fun digest(into: Digest) {
            into.addAll(members) { add(it) }
            into.add(alarm)
        }
    }

    private open class SquadCodec : PartCodec<Squad> {
        override val name = "squad"
        override val version = 1
        override fun write(part: Squad, to: SaveWriter) {
            to.list(part.members) { long(it) }
            to.double(part.alarm)
        }

        override fun read(from: SaveReader, version: Int) = Squad(from.list { long() }.toMutableList(), from.double())
    }

    private fun squad() = Squad(mutableListOf(5, 6), alarm = 1.5)

    @Test
    fun `Outside · one call proves the part of another module`() = assertPartIsSaved(SquadCodec(), squad())

    @Test
    fun `Outside · a lost value is named together with the place to mend it`() {
        val forgetful = object : SquadCodec() {
            override fun read(from: SaveReader, version: Int) = super.read(from, version).also { it.alarm = 1.5 }
        }
        val message = assertFailsWith<AssertionError> { assertPartIsSaved(forgetful, squad()) }.message.orEmpty()
        assertContains(message, "Squad.alarm is not saved, so write and read it in the part's codec")
    }
}
