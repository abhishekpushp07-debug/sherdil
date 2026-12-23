package app.sherdil.ai.n026

import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

/** Saves everything morale remembers in the middle of a run, izzat with it. */
object MoraleCodec : PartCodec<Morale> {
    override val name = Morale.NAME
    override val version = 1
    override fun write(part: Morale, to: SaveWriter) = part.write(to)
    override fun read(from: SaveReader, version: Int) = Morale().apply { read(from) }
}
