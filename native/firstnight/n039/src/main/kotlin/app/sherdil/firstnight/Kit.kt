package app.sherdil.firstnight

import app.sherdil.rules.Digest
import app.sherdil.rules.Part
import app.sherdil.rules.World
import java.util.TreeMap

const val DEVICE = "claymore"

/** What he carries besides guns and rounds. The bag of N011 replaces this. */
class Kit : Part {
    private val things = TreeMap<String, Int>()

    operator fun get(itemId: String) = things[itemId] ?: 0

    fun add(itemId: String, count: Int = 1) {
        things.merge(itemId, count, Int::plus)
    }

    fun use(itemId: String) {
        check(this[itemId] > 0) { "He carries no $itemId" }
        things[itemId] = this[itemId] - 1
    }

    override fun copy() = Kit().also { it.things.putAll(things) }

    override fun digest(into: Digest) = into.addAll(things.entries) { (itemId, count) ->
        add(itemId)
        add(count)
    }

    companion object {
        const val NAME = "kit"
        fun of(world: World) = world.parts.getValue(NAME) as Kit
    }
}
