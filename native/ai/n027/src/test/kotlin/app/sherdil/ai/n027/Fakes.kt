package app.sherdil.ai.n027

import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Part
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** Stands in for the phases below. It keeps its state in the world, as they do. */
class Fake : Part {
    val due = mutableListOf<DueSquad>()

    /** Everyone else is calm. */
    val threats = sortedMapOf<Long, Threat>()
    var hold = false
    val far = sortedSetOf<Long>()

    override fun copy() = Fake().also {
        it.due += due
        it.threats += threats
        it.hold = hold
        it.far += far
    }

    override fun digest(into: Digest) = with(into) {
        addAll(due) { add(it.id) }
        addAll(threats.entries) { (id, threat) ->
            add(id)
            add(threat)
        }
        add(hold)
        addAll(far) { add(it) }
    }

    companion object {
        fun of(world: World) = world.parts.getOrPut("fake") { Fake() } as Fake
    }
}

object FakeBelow : Below {
    override fun due(world: World): List<DueSquad> = Fake.of(world).due

    override fun threat(world: World, foe: Foe) = Fake.of(world).threats[foe.id] ?: Threat.CALM

    override fun isFar(world: World, foe: Foe) = foe.id in Fake.of(world).far

    override fun setFar(world: World, foe: Foe, far: Boolean) {
        if (far) Fake.of(world).far += foe.id else Fake.of(world).far -= foe.id
    }

    override fun holdPushes(world: World, hold: Boolean) {
        Fake.of(world).hold = hold
    }

    override fun arrive(world: World, squad: DueSquad, spots: List<Vec2>) {
        Fake.of(world).due -= squad
        for (spot in spots) world.addFoe(FoeKind.BANDOOKCHI, spot)
    }
}
