package app.sherdil.ai.minds

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

internal val RULES = Rules.BASE.withMinds()

/** An open field with the soldier far off in a corner and one foe at each place. */
internal fun field(vararg foes: Vec2, seed: Long = 7, soldier: Vec2 = Vec2(59.0, 59.0)) =
    World(seed, Size(60.0, 60.0), Soldier(0, soldier, Player.HP), nextId = 1)
        .also { world -> foes.forEach { world.addFoe(FoeKind.BANDOOKCHI, it) } }

internal fun World.mind(foe: Foe = foes[0]) = Minds.own(this).own(foe)

internal fun World.sense(foe: Foe = foes[0]) = Senses.of(this)[foe]

/** Answers with everything that happened on the way. */
internal fun World.play(ticks: Int = 1, rules: Rules = RULES): List<Event> = List(ticks) {
    rules.step(this, Input())
    events.toList()
}.flatten()
