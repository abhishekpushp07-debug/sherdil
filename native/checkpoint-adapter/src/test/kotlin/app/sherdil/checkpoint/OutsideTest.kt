package app.sherdil.checkpoint

import app.sherdil.rules.Digest
import app.sherdil.rules.Input
import app.sherdil.rules.Part
import app.sherdil.rules.scenarios.range
import app.sherdil.save.Envelope
import app.sherdil.save.PartCodec
import app.sherdil.save.Reading
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import app.sherdil.save.assertPartIsSaved
import app.sherdil.save.assertSameWorld
import app.sherdil.save.input
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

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

    @Test
    fun `Outside · a run saved for a test uses the owner's codec, and a stand-in only for the rest`() {
        var asked = 0
        val real = object : SquadCodec() {
            override fun write(part: Squad, to: SaveWriter) = super.write(part, to).also { asked++ }
        }
        val live = world(rounds = 9).also { for (name in listOf("squad", "other")) it.parts[name] = squad() }
        assertSameWorld(live, savedAndOpened(range(), live, listOf(real)))
        assertTrue(asked > 0, "The stand-in took its place")
    }

    @Test
    fun `Outside · another kind of file is written with the same pieces, and never taken for a save`() {
        val magic = 0x53485850
        val input = Input(mx = 0.25, take = 7, aad = true)
        val file = Envelope(format = 1, header = SaveWriter().apply { text("mine") }.done(), payload = SaveWriter().apply { input(input) }.done()).seal(magic)

        val opened = Envelope.open(magic, file)
        assertEquals(1, opened.format)
        assertEquals("mine", SaveReader(opened.header).run { text().also { finish("The header") } })
        assertEquals(input, SaveReader(opened.payload).run { input().also { finish("The input") } })
        assertIs<Reading.Damaged>(RECORDS.read(file))
        assertFailsWith<IllegalArgumentException> { Envelope.open(magic, RECORDS.write(capture(rounds = 9))) }
        assertFailsWith<IllegalArgumentException> { Envelope.open(magic, file.copyOf().also { it[30]++ }) }
    }
}
