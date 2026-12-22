package app.sherdil.actors.hold

import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import app.sherdil.rules.shootAt

/** The range with one foe 15 metres ahead who outlasts any test. */
fun duel(options: Options = Options()): World {
    val scenario = range()
    return scenario.copy(foes = scenario.foes.take(1)).world(seed = 7, options).also { it.foes[0].hp = 1e6 }
}

/** The range with nobody on it. */
fun alone() = range().copy(foes = emptyList()).world(seed = 7)

fun World.arm(weapon: Weapon, rounds: Int = weapon.magazine) {
    soldier.hand = Slot.entries.first { it.fits(weapon) }
    soldier[soldier.hand] = newGun(weapon, rounds)
    soldier.ammo.add(requireNotNull(weapon.calibre), weapon.magazine)
}

/** Steps the real rules until something holds, and answers with the number of ticks that took. */
fun World.stepUntil(input: Input = Input(), rules: Rules = Rules.BASE, most: Int = 400, done: World.() -> Boolean): Int {
    repeat(most) {
        rules.step(this, input)
        if (done()) return it + 1
    }
    error("Still waiting after $most ticks")
}

/** The real rules, with one certain hit on the soldier during the given tick. */
fun hitOnTick(tick: Long) = Rules.BASE.with(Stage.AI) {
    if (it.tick == tick) shootAt(it, it.foes[0], Weapon.PISTOL, it.soldier, chance = 1.0)
}
