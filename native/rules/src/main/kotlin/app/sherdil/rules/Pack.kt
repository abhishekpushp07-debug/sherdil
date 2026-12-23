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

/** Takes up to this many units out of the bag or the reserve and answers with how many came out. The last stack empties first. */
internal fun takeOut(soldier: Soldier, row: ItemRow, count: Int): Int {
    if (row.calibre != null) return soldier.ammo.take(row.calibre, count)
    var left = count
    for (index in soldier.bag.indices.reversed()) {
        val stack = soldier.bag[index]
        if (stack.itemId != row.id) continue
        val out = minOf(left, stack.count)
        stack.count -= out
        left -= out
        if (stack.count == 0) soldier.bag.removeAt(index)
    }
    return count - left
}

/** Loose rounds of one calibre are one pile, so they leave the reserve as plain ones. */
private val PLAIN_ROUNDS = Calibre.entries.map { checkNotNull(itemRow("ammo_${it.id}_ball")) }

internal fun plainRounds(calibre: Calibre) = PLAIN_ROUNDS[calibre.ordinal]

internal fun Soldier.isLoading(calibre: Calibre) = action is Action.Reload && gun?.weapon?.calibre == calibre

/** After a change to a smaller pack, the heaviest units fall until the rest fits. In a tie the bag goes before the reserve. */
internal fun dropOverflow(world: World) {
    val soldier = world.soldier
    while (true) {
        val excess = soldier.carriedTenths - packCapacity(soldier.pack) * 10
        if (excess <= 0) return
        val packed = soldier.bag.map { it.row } + PLAIN_ROUNDS.filter { soldier.ammo[checkNotNull(it.calibre)] > 0 }
        val heaviest = packed.maxBy { it.tenths }
        val enough = (excess + heaviest.tenths - 1) / heaviest.tenths
        val out = takeOut(soldier, heaviest, enough)
        // A reload must not go on with nothing to load. A belt past its middle would refuse, but its last rounds never fall:
        // only 5.56 and 9mm are lighter, a full reserve of both weighs 111 points, and the smallest pack holds 150.
        if (heaviest.calibre != null && soldier.isLoading(heaviest.calibre) && soldier.ammo[heaviest.calibre] == 0) cancelReload(world)
        putDown(world, heaviest.id, out)
    }
}

/** Units he must keep because a mission needs them: papers, keys and the radio, and one pair of claymores. */
private fun needed(row: ItemRow) = when {
    row.kind == ItemKind.INTEL || row.kind == ItemKind.KEY -> Int.MAX_VALUE
    row.id == "claymore" -> 2
    else -> 0
}

/**
 * Lists what to put down so that this many of a wanted item fit, an empty list when they fit already, or null when nothing helps.
 * One kind of thing is enough when it can be, with the least weight given up. No mission item is ever in the list.
 * Send the last drop and the take in one Input. Rounds he stands on fill any room he leaves free for even one tick.
 * With more than one drop in the list, send the first, let go, and ask again, because such rounds may have changed the answer.
 * A belt past its middle keeps one round of its own calibre out of the list, because he cannot put the last ones down before that reload ends.
 * At the exact middle it still names them, and the drop is refused because the belt is late one tick on. Nothing is lost, and he can ask again.
 */
fun roomFor(soldier: Soldier, itemId: String, count: Int = 1): List<DropPack>? {
    val wanted = itemRow(itemId)?.takeIf { it.kind != ItemKind.WEAPON && it.wear == null } ?: return null
    require(count > 0) { "Room for $count of $itemId is no question" }
    if (wanted.calibre != null && count > wanted.calibre.carry - soldier.ammo[wanted.calibre]) return null
    // Weightless things fit even when he carries too much.
    var missing = if (wanted.tenths == 0) 0L else soldier.carriedTenths + count.toLong() * wanted.tenths - packCapacity(soldier.pack) * 10
    val spare = soldier.bag.groupBy { it.row }.mapValuesTo(mutableMapOf()) { (row, stacks) -> stacks.sumOf { it.count } - needed(row) }
    for (calibre in Calibre.entries) spare[plainRounds(calibre)] = soldier.ammo[calibre] - if (soldier.beltIsLate && soldier.isLoading(calibre)) 1 else 0
    spare.keys.removeAll { it.tenths == 0 || spare.getValue(it) <= 0 || it.id == itemId || it.calibre != null && it.calibre == wanted.calibre }
    val drops = mutableListOf<DropPack>()
    while (missing > 0) {
        fun units(row: ItemRow) = (missing + row.tenths - 1) / row.tenths
        val row = spare.keys.filter { spare.getValue(it) >= units(it) }.minByOrNull { units(it) * it.tenths }
            ?: spare.keys.maxByOrNull { spare.getValue(it) * it.tenths } ?: return null
        val out = minOf(units(row), spare.getValue(row).toLong()).toInt()
        drops += DropPack(row.id, out)
        missing -= out * row.tenths
        spare -= row
    }
    return drops
}
