package app.sherdil.ai.n027

import app.sherdil.rules.Digest
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Part
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** Stands in for the phases below. It keeps its state in the world, as they do. */
class FakeSquads(val due: MutableList<DueSquad> = mutableListOf()) : Part {
    override fun copy() = FakeSquads(due.toMutableList())
    override fun digest(into: Digest) = into.addAll(due) { add(it.id) }

    companion object {
        fun of(world: World) = world.parts.getOrPut("fake") { FakeSquads() } as FakeSquads
    }
}

object FakeBelow : Below {
    override fun due(world: World): List<DueSquad> = FakeSquads.of(world).due

    override fun arrive(world: World, squad: DueSquad, spots: List<Vec2>) {
        FakeSquads.of(world).due -= squad
        for (spot in spots) world.addFoe(FoeKind.BANDOOKCHI, spot)
    }
}
