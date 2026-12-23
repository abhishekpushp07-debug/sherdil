package app.sherdil.ai.n026

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.Setup
import app.sherdil.rules.World

/** Every level keeps these men, marked or not. */
private val ON_EVERY_LEVEL = setOf(FoeKind.RADIOWALA, FoeKind.SARDAR)

/** What an author lets a man tell once he is tied, by the ids the scenario gives them. Everyone else tells how many of his squad still fight. */
data class Knowledge(val facts: Map<Long, String>) : Setup {
    override val name get() = Morale.NAME

    override fun make(world: World) = Morale().also { it.intel += facts }

    /** A man takes what he knows with him, and a copy of him does not know it. */
    override fun withMen(gone: Set<Long>, copies: Map<Long, Long>) = copy(facts = facts - gone)

    override fun problems(scenario: Scenario): List<String> = buildList {
        val foes = scenario.foes.associateBy { it.id }
        for ((man, fact) in facts) {
            val foe = foes[man]
            if (foe == null) add("Knowledge names foe $man, who is not in the scenario")
            else if (!foe.always && foe.kind !in ON_EVERY_LEVEL) add("Foe $man knows $fact, but an easier level may take him out, so mark him always")
            if (fact.isBlank()) add("Foe $man knows an empty text, so give him an id or leave him out")
        }
    }
}
