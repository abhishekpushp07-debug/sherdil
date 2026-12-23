package app.sherdil.ai.senses.tools

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance

/** One thing the soldier does, and the metres it carries by the design page and the S011 cards. */
private class Deed(val name: String, val carries: Double, val input: Input, val stance: Stance = Stance.STAND, val rounds: Int? = null)

private val DEEDS = listOf(
    Deed("crawl", 1.0, Input(mx = 0.4), Stance.PRONE),
    Deed("crouch-walk", 2.5, Input(mx = 0.4), Stance.CROUCH),
    Deed("reload", 5.0, Input(reload = true, holdFire = true), rounds = 5),
    Deed("walk", 6.0, Input(mx = 0.4)),
    Deed("run", 14.0, Input(mx = 0.8)),
    Deed("sprint", 20.0, Input(mx = 1.0, sprint = true)),
    Deed("rifle shot", 80.0, Input(), rounds = 20),
)
private val DISTANCES = listOf(1.0, 5.0, 10.0, 18.0, 40.0, 75.0, 100.0)
private const val A_HAIR = 0.01
private val START = Vec2(100.0, 150.0)

/** Lets the soldier do each thing once among foes who look away, and names those who heard it. */
fun Report.noise() {
    for (deed in DEEDS) {
        val metres = DISTANCES + (deed.carries - A_HAIR) + (deed.carries + A_HAIR)
        // A step sounds where the foot lands. The first try finds that place, and the second measures from it.
        val at = play(deed, listeners(START, metres))?.second
        val again = at?.let { play(deed, listeners(it, metres)) }
        if (again == null || again.second != at) {
            require(false) { "${deed.name}: made no sound, or made it elsewhere on the second try" }
            continue
        }
        val world = again.first
        val heard = world.foes.filter { Senses.of(world)[it].heard != null }
        val near = world.foes.filter { distance(it.pos, at) <= deed.carries }
        println("%-11s %5.1f m, heard at %s".format(deed.name, deed.carries, heard.joinToString { "%.2f".format(distance(it.pos, at)) }))
        require(heard == near) { "${deed.name}: heard by ${heard.map { it.id }}, but ${near.map { it.id }} are near enough" }

        world.soldier.pos = Vec2(START.x + 30, START.y)
        GAME.play(world, TICKS_PER_SECOND, Input(holdFire = true))
        for (foe in heard) require(Senses.of(world)[foe].heard?.at == at) { "${deed.name}: foe ${foe.id} followed him to another place" }
        checked++
    }
}

private fun listeners(at: Vec2, metres: List<Double>) = metres.mapIndexed { index, away ->
    Foe(10L + index, FoeKind.BANDOOKCHI, at.copy(y = at.y - away), FoeKind.BANDOOKCHI.hp, Routine.Stand)
}

/** Plays until the first sound and answers with its place. */
private fun play(deed: Deed, foes: List<Foe>): Pair<World, Vec2>? {
    val world = field(START, foes)
    world.soldier.stance = deed.stance
    if (deed.rounds != null) world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS, deed.rounds)
    world.soldier.ammo.add(Calibre.MM556, 60)
    repeat(5 * TICKS_PER_SECOND) {
        GAME.step(world, deed.input)
        for (event in world.events) when (event) {
            is Event.Step -> return world to event.at
            is Event.Noise -> return world to event.at
        }
    }
    return null
}
