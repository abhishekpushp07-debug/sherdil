package app.sherdil.rules

import java.math.BigDecimal
import java.math.RoundingMode

/** The soldier in the open with one foe ten metres ahead, who has the health to outlast any gun. */
fun duel(options: Options = Options()): World = Scenario(
    id = "duel", size = Size(60.0, 60.0), soldier = Vec2(30.0, 40.0),
    foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0))),
).world(seed = 7, options).also { it.foes[0].hp = 1e6 }

/** The same duel with only this gun, these rounds in it and this reserve. Nothing reloads by itself unless the options say so. */
fun armed(weapon: Weapon, rounds: Int, reserve: Int, options: Options = Options(autoReload = false)): World = duel(options).also { world ->
    val soldier = world.soldier
    for (slot in listOf(Slot.LONG0, Slot.SIDE)) soldier[slot] = null
    for (calibre in Calibre.entries) soldier.ammo.take(calibre, calibre.carry)
    check(putGun(soldier, world.newGun(weapon, rounds)))
    soldier.hand = Slot.entries.first { soldier[it] != null }
    soldier.ammo.add(weapon.calibre!!, reserve)
}

/** Plays one tick and answers with what happened in it. */
fun World.play(input: Input = Input()): List<Event> {
    Rules.BASE.step(this, input)
    return events.toList()
}

/** Every round of this calibre, wherever it is. Only a shot may lower it. */
fun World.allRounds(calibre: Calibre) =
    soldier.ammo[calibre] + (Slot.entries.map { soldier[it] } + items.map { it.gun }).sumOf { if (it?.weapon?.calibre == calibre) it.rounds else 0 }

/** Seconds as whole ticks, rounded up in exact decimals, so a rounding error in the rules cannot hide here. */
fun exactTicks(seconds: BigDecimal): Int = (seconds * TICKS_PER_SECOND.toBigDecimal()).setScale(0, RoundingMode.CEILING).toInt()
