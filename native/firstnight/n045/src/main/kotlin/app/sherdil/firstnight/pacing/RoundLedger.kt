package app.sherdil.firstnight.pacing

import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.Gun
import app.sherdil.rules.Slot
import app.sherdil.rules.World
import app.sherdil.rules.itemRow

/** The rounds of one calibre since the ledger was opened. What the men carry is theirs, until a gun of theirs lies on the ground. */
data class Rounds(
    /** With him and on the ground when the ledger was opened. */
    val start: Int = 0, val laid: Int = 0,
    val collected: Int = 0, val fired: Int = 0, val discarded: Int = 0,
    /** In the guns that men lay down, and in those that they took up again. */
    val fromMen: Int = 0, val backToMen: Int = 0,
) {
    val carried get() = start + collected - fired - discarded
    val onTheGround get() = laid + fromMen + discarded - collected - backToMen
}

/**
 * Counts every round of a mission from its events and from the guns that change hands. Open it before a tick and call afterTick() after
 * each one. A retry goes on in another world, so it needs a new ledger. On its own it never looks at the reserve or at the piles, so
 * problems() can hold them against it.
 */
class RoundLedger(private val world: World) {
    private val rows = Calibre.entries.associateWithTo(sortedMapOf()) { Rounds(start = carried(it), laid = onTheGround(it)) }
    private var his = hisGuns()
    private var lying = lyingGuns()

    operator fun get(calibre: Calibre) = rows.getValue(calibre)

    fun afterTick() {
        for (event in world.events) when (event) {
            is Event.Shot -> if (event.who == world.soldier.id) event.weapon.calibre?.let { change(it) { copy(fired = fired + 1) } }
            // Guns are counted below, because the event does not tell the rounds in them.
            is Event.Picked -> itemRow(event.itemId)?.calibre?.let { change(it) { copy(collected = collected + event.count) } }
            is Event.Dropped -> itemRow(event.itemId)?.calibre?.let { change(it) { copy(discarded = discarded + event.count) } }
        }
        val hisNow = hisGuns()
        val lyingNow = lyingGuns()
        // He can fire a gun on the tick he takes it, so it counts with the rounds it had on the ground.
        for ((serial, gun) in lying - lyingNow.keys) change(gun.calibre) {
            if (serial in hisNow) copy(collected = collected + gun.rounds) else copy(backToMen = backToMen + gun.rounds)
        }
        for ((serial, gun) in lyingNow - lying.keys) change(gun.calibre) {
            if (serial in his) copy(discarded = discarded + gun.rounds) else copy(fromMen = fromMen + gun.rounds)
        }
        his = hisNow
        lying = lyingNow
    }

    /** Every calibre for which the ledger and the world disagree, in words. */
    fun problems(): List<String> = rows.flatMap { (calibre, row) ->
        listOfNotNull(
            "He has ${carried(calibre)} rounds of ${calibre.id}, and $row leaves him ${row.carried}".takeIf { carried(calibre) != row.carried },
            "${onTheGround(calibre)} rounds of ${calibre.id} lie on the ground, and $row leaves ${row.onTheGround}".takeIf { onTheGround(calibre) != row.onTheGround },
        )
    }

    private fun change(calibre: Calibre, change: Rounds.() -> Rounds) {
        rows[calibre] = get(calibre).change()
    }

    private fun carried(calibre: Calibre) = world.soldier.ammo[calibre] + hisGuns().values.filter { it.calibre == calibre }.sumOf { it.rounds }

    private fun onTheGround(calibre: Calibre) = lyingGuns().values.filter { it.calibre == calibre }.sumOf { it.rounds } +
        world.items.filter { itemRow(it.itemId)?.calibre == calibre }.sumOf { it.count }

    private fun hisGuns() = loaded(Slot.entries.map { world.soldier[it] })

    private fun lyingGuns() = loaded(world.items.map { it.gun })

    private class Loaded(val calibre: Calibre, val rounds: Int)

    /** By serial number, with the rounds as they are now. A blade has none. */
    private fun loaded(guns: List<Gun?>) = guns.filterNotNull().mapNotNull { gun -> gun.weapon.calibre?.let { gun.serial to Loaded(it, gun.rounds) } }.toMap()
}
