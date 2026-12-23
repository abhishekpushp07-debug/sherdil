package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Event
import app.sherdil.rules.Surface

/** Oldest first, like the draw order. Readers only borrow a slot until the next simulation tick.
 * All slots live as long as the mission. The mesh has room for four quads per slot. */
internal class BurstPool : AbstractList<NightBurst>() {
    private val slots = Array(ShotMesh.LIMIT) { NightBurst(BurstKind.MISS, 0L, 0, Vec3.ZERO) }
    private var head = 0
    private var used = 0
    override val size get() = used

    override fun get(index: Int): NightBurst {
        if (index < 0 || index >= used) throw IndexOutOfBoundsException()
        return slots[(head + index) % slots.size]
    }

    fun reset() {
        head = 0
        used = 0
    }

    // Birth ticks are ordered. Removal is always a prefix, even on catch-up or after a loss.
    fun trim() {
        while (used > 0 && slots[head].age >= 6) {
            head = (head + 1) % slots.size
            used--
        }
    }

    fun emit(kind: BurstKind, tick: Long, ordinal: Int, from: Vec3, to: Vec3 = from,
             source: Event.Shot? = null, incoming: Vec3? = null, material: CoverMaterial? = null,
             surface: Surface? = null, blood: Boolean = false) {
        val slot = slots[(head + used) % slots.size]
        if (used == slots.size) head = (head + 1) % slots.size else used++
        slot.kind = kind
        slot.tick = tick
        slot.ordinal = ordinal
        slot.age = 0
        slot.from = from
        slot.to = to
        slot.displayOrigin = from
        slot.source = source
        slot.incoming = incoming
        slot.material = material
        slot.surface = surface
        slot.blood = blood
    }
}
