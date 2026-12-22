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
private val CAPACITY = intArrayOf(BARE_CAPACITY.toInt(), 150, 200, 270)

fun packCapacity(level: Int) = CAPACITY[level]

private val Stack.row get() = checkNotNull(itemRow(itemId)) { "Nothing in the game is called $itemId" }

/** Whole tenths of a point, so rounds of 0.3 can fill the last gap exactly. */
private val Soldier.carriedTenths
    get() = StrictMath.round(ammo.weight * 10).toInt() + bag.sumOf { it.count * it.row.tenths }

/** Points of weight in the pack. What he holds, slings and wears never counts. */
val Soldier.carriedWeight get() = carriedTenths / 10.0

/** Fills the stacks in the bag, or the reserve when the item is rounds, and answers with what is left over. */
fun addToBag(soldier: Soldier, itemId: String, count: Int): Int = TODO("N011.05")
