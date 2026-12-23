package app.sherdil.ai.n026.tools

import app.sherdil.ai.n026.Morale
import app.sherdil.ai.n026.withMorale
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.shootAt
import kotlin.system.exitProcess

/** One world on the whole real chain. A scene adds only what the player does, in the stage where he does it, or what holds the others in place. */
internal class Scene(val world: World, afterTheirTurn: (World) -> Unit = {}) {
    private var deed = {}
    private val rules = Rules.BASE.with(Stage.FIRE) { deed() }.withMorale().with(Stage.AI, afterTheirTurn)

    fun step(input: Input = Input(holdFire = true), deed: () -> Unit = {}) {
        this.deed = deed
        rules.step(world, input)
    }

    val morale get() = Morale.of(world)[1]!!.morale

    /** One real round from the soldier that always finds this man, if the rules let it. */
    fun shoot(man: Long, weapon: Weapon = Weapon.INSAS) = shootAt(world, world.soldier, weapon, world.foe(man)!!, chance = 1.0)

    /** As many of them as it takes. */
    fun kill(man: Long) {
        repeat(100) { if (world.foe(man)!!.hp > 0.0) shoot(man) }
        check(world.foe(man)!!.hp <= 0.0) { "Man $man survived a hundred rounds" }
    }
}

fun main(args: Array<String>) {
    val arenas = mapOf(
        "izzat" to ::izzatArena, "morale" to ::moraleArena, "surrender" to ::surrenderArena, "break" to ::breakPicture,
        "tie" to ::recordTie, "replay" to ::replayTie, "measure" to ::measureFight,
    )
    val name = args.singleOrNull()
    val arena = arenas[name]
    if (arena == null) {
        println("Name one arena: ${arenas.keys.joinToString()}")
        exitProcess(2)
    }
    try {
        println("arena $name: OK ${arena()}")
    } catch (problem: IllegalStateException) {
        println("arena $name: FAILED. ${problem.message}")
        exitProcess(1)
    }
}
