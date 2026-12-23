package app.sherdil.game.night

import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.Rule
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import app.sherdil.rules.heal

private enum class Drug(val item: String, seconds: Int, val cap: Double) {
    BANDAGE("bandage", 4, 75.0), FIRST_AID("firstaid", 6, 75.0), MEDKIT("medkit", 8, 100.0);
    val ticks = seconds * TICKS_PER_SECOND
}

private const val TREATMENT = "pehli_raat.treatment"
private val World.treatment get() = parts[TREATMENT] as? Treatment
internal val World.treatmentFraction: Double
    get() = treatment?.let { it.elapsed.toDouble() / it.drug.ticks } ?: 0.0

private class Treatment(val drug: Drug, var elapsed: Int = 0) : Part {
    override fun copy() = Treatment(drug, elapsed)
    override fun digest(into: Digest) {
        into.add(drug)
        into.add(elapsed)
    }
}

/** The native mission can use its carried items before the shared medicine module arrives.
 * Only the tap belongs to the session. An opened dressing travels with the checkpoint. */
internal class FieldMedicine : Rule {
    private var request: Drug? = null

    val pending get() = request != null
    fun clearTap() { request = null }
    fun available(world: World) = world.treatment != null || choice(world) != null
    fun treating(world: World) = world.treatment != null
    fun progress(world: World) = world.treatmentFraction.toFloat()

    fun press(world: World) {
        if (world.treatment == null) request = choice(world)
    }

    private fun choice(world: World): Drug? {
        val man = world.soldier
        val hp = man.hp
        if (hp <= 0.0 || hp >= 100.0 || man.action != null) return null
        fun has(drug: Drug) = man.bag.any { it.itemId == drug.item && it.count > 0 }
        if (hp < 75.0) {
            if (hp < 60.0 && has(Drug.FIRST_AID)) return Drug.FIRST_AID
            if (has(Drug.BANDAGE)) return Drug.BANDAGE
            if (has(Drug.FIRST_AID)) return Drug.FIRST_AID
        }
        return Drug.MEDKIT.takeIf { has(it) }
    }

    override fun run(world: World) {
        val start = request
        request = null
        var active = world.treatment
        if (start == null && active == null) return
        val man = world.soldier
        val input = world.controls
        if (man.hp <= 0.0 || man.action != null || input.roll || input.sprint || input.blind ||
            input.reload || input.swap != null || input.take != null || world.events.any {
                it is Event.Hit && it.target == man.id || it is Event.Shot && it.who == man.id
            }) {
            world.parts.remove(TREATMENT)
            return
        }
        if (active == null) {
            if (start == null || man.hp >= start.cap) return
            val stack = man.bag.lastOrNull { it.itemId == start.item && it.count > 0 } ?: return
            if (--stack.count == 0) man.bag.remove(stack)
            active = Treatment(start)
            world.parts[TREATMENT] = active
        }
        val item = active.drug
        active.elapsed++
        if (item == Drug.BANDAGE) heal(man, 15.0 / item.ticks, item.cap)
        else if (active.elapsed == item.ticks) heal(man, item.cap, item.cap)
        if (active.elapsed == item.ticks || man.hp >= item.cap) world.parts.remove(TREATMENT)
    }
}
