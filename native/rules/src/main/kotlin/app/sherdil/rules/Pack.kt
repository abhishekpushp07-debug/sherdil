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

private val Stack.row get() = checkNotNull(itemRow(itemId)) { "Nothing in the game is called $itemId" }

/** Whole tenths of a point, so rounds of 0.3 can fill the last gap exactly. */
private val Soldier.carriedTenths
    get() = StrictMath.round(ammo.weight * 10).toInt() + bag.sumOf { it.count * it.row.tenths }

/** Room left in the pack. An overloaded man has none, rather than less than none. */
private val Soldier.freeTenths get() = maxOf(0, packCapacity(pack) * 10 - carriedTenths)

/** Points of weight in the pack. What he holds, slings and wears never counts. */
val Soldier.carriedWeight get() = carriedTenths / 10.0

/**
 * Fills the stacks in the bag, or the reserve when the item is rounds, and answers with what is left over.
 * Weight is the caller's question. A weapon never goes in, because a stack cannot hold its rounds.
 */
fun addToBag(soldier: Soldier, itemId: String, count: Int): Int {
    require(count >= 0) { "Cannot add $count of $itemId" }
    val row = itemRow(itemId)
    if (row == null || row.kind == ItemKind.WEAPON) return count
    if (row.calibre != null) return soldier.ammo.add(row.calibre, count)
    var left = count
    for (stack in soldier.bag) if (stack.itemId == itemId) {
        val added = minOf(left, row.stack - stack.count)
        stack.count += added
        left -= added
    }
    while (left > 0) {
        val added = minOf(left, row.stack)
        soldier.bag += Stack(itemId, added)
        left -= added
    }
    return 0
}

/** Why nothing went in: the pack has no room for even one, or he already has every round of that calibre he may carry. */
enum class Refusal { HEAVY, LIMIT }

/** How many more units of this could go in, by weight and by the limit of its calibre. */
internal fun Soldier.room(row: ItemRow): Int {
    val byWeight = if (row.tenths == 0) Int.MAX_VALUE else freeTenths / row.tenths
    return if (row.calibre == null) byWeight else minOf(byWeight, row.calibre.carry - ammo[row.calibre])
}

/** Moves as many units as fit from the ground into the pack. The rest stay where they are. */
internal fun takeIntoPack(world: World, item: Item) {
    val soldier = world.soldier
    val row = itemRow(item.itemId) ?: return
    val taken = minOf(item.count, soldier.room(row))
    addToBag(soldier, item.itemId, taken)
    item.count -= taken
    if (item.count == 0) world.items -= item
    if (taken > 0) {
        world.events += Event.Picked(item.itemId, taken)
        return
    }
    val limited = row.calibre != null && soldier.ammo[row.calibre] == row.calibre.carry
    world.events += Event.PackRefused(item.itemId, if (limited) Refusal.LIMIT else Refusal.HEAVY)
}
