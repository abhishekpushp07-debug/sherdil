package app.sherdil.rules

/** Some units of one item in the bag, never more than its row allows. Rounds are never here, because the reserve counts them. */
class Stack(val itemId: String, var count: Int) {
    fun copy() = Stack(itemId, count)

    internal fun digest(into: Digest) = with(into) {
        add(itemId)
        add(count)
    }
}

/** Points of weight that fit with each level of pack, from no pack to the biggest. */
private val CAPACITY = intArrayOf(75, 150, 200, 270)

fun packCapacity(level: Int) = CAPACITY[level]
