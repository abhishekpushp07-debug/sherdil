package app.sherdil.firstnight.pacing

import app.sherdil.ai.fight.InHand
import app.sherdil.ai.fight.inHand
import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.Gun
import app.sherdil.rules.Slot
import app.sherdil.rules.Weapon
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
 * problems() can hold them against it. It knows totals only: a round that slips from his gun into his reserve, or from one pile into
 * another, is not seen.
 */
class RoundLedger(private val world: World) {
    private val rows = Calibre.entries.associateWithTo(sortedMapOf()) { Rounds(start = carried(it), laid = onTheGround(it)) }
    private var his = hisGuns()
    private var lying = lyingGuns()
    private var men = men()
    private val strange = mutableListOf<String>()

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
        val menNow = men()
        // He can fire a gun on the tick he takes it, so it counts with the rounds it had on the ground.
        for (gun in lying without lyingNow) when {
            hisNow have gun -> change(gun.calibre) { copy(collected = collected + gun.rounds) }
            menNow.values.any { it is InHand.Held && it.gun.serial == gun.serial } -> change(gun.calibre) { copy(backToMen = backToMen + gun.rounds) }
            else -> strange += "$gun has vanished from the ground on tick ${world.tick}"
        }
        for (gun in lyingNow without lying) when {
            his have gun -> change(gun.calibre) { copy(discarded = discarded + gun.rounds) }
            menNow.any { (man, hand) -> hand == InHand.Nothing && laidDown(men[man], gun, lyingNow) } -> change(gun.calibre) { copy(fromMen = fromMen + gun.rounds) }
            else -> strange += "$gun lies there from nowhere on tick ${world.tick}"
        }
        for (gun in hisNow without his) if (!(lying have gun)) strange += "$gun is in his hands from nowhere on tick ${world.tick}"
        for (gun in his without hisNow) if (!(lyingNow have gun)) strange += "$gun has vanished from his hands on tick ${world.tick}"
        his = hisNow
        lying = lyingNow
        men = menNow
    }

    /** Every calibre for which the ledger and the world disagree, every gun nobody can account for, and every gun that is there twice. */
    fun problems(): List<String> = strange + rows.flatMap { (calibre, row) ->
        listOfNotNull(
            "He has ${carried(calibre)} rounds of ${calibre.id}, and $row leaves him ${row.carried}".takeIf { carried(calibre) != row.carried },
            "${onTheGround(calibre)} rounds of ${calibre.id} lie on the ground, and $row leaves ${row.onTheGround}".takeIf { onTheGround(calibre) != row.onTheGround },
        )
    } + (hisGuns() + lyingGuns() + men().values.filterIsInstance<InHand.Held>().mapNotNull { loaded(it.gun) })
        .groupBy { it.serial }.values.filter { it.size > 1 }.map { "${it.first()} is there ${it.size} times" }

    /**
     * What he held on the tick before is this gun. Nobody has counted the gun of a man who has not fought, and some guns become another
     * kind when they fall, so then his own must not lie there too.
     */
    private fun laidDown(before: InHand?, gun: Loaded, lyingNow: List<Loaded>) = when (before) {
        is InHand.Held -> before.gun.serial == gun.serial || lyingNow.none { it.serial == before.gun.serial }
        InHand.Untouched -> true
        InHand.Nothing, null -> false
    }

    private fun change(calibre: Calibre, change: Rounds.() -> Rounds) {
        rows[calibre] = get(calibre).change()
    }

    private fun carried(calibre: Calibre) = world.soldier.ammo[calibre] + hisGuns().filter { it.calibre == calibre }.sumOf { it.rounds }

    private fun onTheGround(calibre: Calibre) = lyingGuns().filter { it.calibre == calibre }.sumOf { it.rounds } +
        world.items.filter { itemRow(it.itemId)?.calibre == calibre }.sumOf { it.count }

    private fun hisGuns() = Slot.entries.mapNotNull { loaded(world.soldier[it]) }

    private fun lyingGuns() = world.items.mapNotNull { loaded(it.gun) }

    private fun men() = world.foes.associate { it.id to inHand(world, it) }

    /** A gun with the rounds as they are now. */
    private class Loaded(val serial: Long, val weapon: Weapon, val calibre: Calibre, val rounds: Int) {
        override fun toString() = "The ${weapon.id} $serial with $rounds rounds"
    }

    /** Null for a blade. */
    private fun loaded(gun: Gun?) = gun?.weapon?.calibre?.let { Loaded(gun.serial, gun.weapon, it, gun.rounds) }

    private infix fun List<Loaded>.have(gun: Loaded) = any { it.serial == gun.serial }

    private infix fun List<Loaded>.without(others: List<Loaded>) = filterNot { others have it }
}
