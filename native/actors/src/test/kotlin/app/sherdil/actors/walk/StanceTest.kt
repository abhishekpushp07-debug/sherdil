package app.sherdil.actors.walk

import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stance
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** N006.21: the drawn man is as low as the rules have him. How he gets there is measured in CrouchTest and ProneTest. */
class StanceTest {
    private val per = 4

    /** The orders of N006.22: crouch at 0.5 s, prone at 1.5 s and up again at 3.0 s. */
    private fun order(tick: Int) = when (tick) { 15 -> Stance.CROUCH; 45 -> Stance.PRONE; 90 -> Stance.STAND; else -> null }

    @Test
    fun `Stance · the model lowers for crouch and prone`() {
        val world = field()
        val walker = Walker(world.soldier.id, seed = 7).also { it.observe(world) }
        val moments = mutableListOf(walker.sample(1.0))
        val stances = mutableListOf(world.soldier.stance)
        for (tick in 1..125) {
            Rules.BASE.step(world, Input(stance = order(tick)))
            walker.observe(world)
            stances += world.soldier.stance
            for (part in 1..per) moments += walker.sample(part / per.toDouble())
        }
        val heads = moments.map { figure(it)[Joint.HEAD].y }
        fun at(seconds: Double) = heads[Math.round(seconds * 30).toInt() * per]
        assertEquals(listOf(Stance.STAND, Stance.CROUCH, Stance.PRONE, Stance.STAND), listOf(0.4, 0.8, 2.2, 3.7).map { stances[Math.round(it * 30).toInt()] }, "The rules")
        assertTrue(at(0.4) in 1.35..1.6, "Standing his head is at ${at(0.4)} m")
        assertTrue(at(0.8) in 0.9..1.15, "Crouched his head is at ${at(0.8)} m")
        assertTrue(at(2.2) in 0.2..0.5, "Lying his head is at ${at(2.2)} m")
        assertTrue(abs(at(3.7) - at(0.4)) < 0.02, "Up again his head is at ${at(3.7)} m, before at ${at(0.4)} m")

        // Down he only sinks and up he only rises, but for the little that his chest gives when he comes to rest on it.
        for (f in 1..at(90)) assertTrue(heads[f] - heads.subList(0, f).min() < 0.05, "Going down his head rises to ${heads[f]} m at ${f / 30.0 / per} s")
        for (f in at(90) + 1..heads.lastIndex) assertTrue(heads.subList(at(90), f).max() - heads[f] < 0.05, "Getting up his head sinks to ${heads[f]} m at ${f / 30.0 / per} s")
        for ((f, pair) in heads.zipWithNext().withIndex()) assertTrue(abs(pair.second - pair.first) < 0.07, "His head jumps from ${pair.first} to ${pair.second} m at ${f / 30.0 / per} s")

        val measure = StillMeasure(moments, 1 / 30.0 / per, moments.indices.map { (it + per - 1L) / per })
        val legs = measure.into({ part -> listOf("TOE", "FOOT", "SHIN", "THIGH").any { it in part } }) { -it.y }
        assertTrue(legs.value < 15, "A boot or a knee is under the ground: $legs")
        // The finger on which he pushes himself up is the deepest of the rest.
        assertTrue(measure.sunk().value < 25, "Skin under the ground: ${measure.sunk()}")
        println("    heads ${listOf(0.4, 0.8, 2.2, 3.7).map { "%.2f".format(at(it)) }}, legs $legs, all ${measure.sunk()}")
    }

    private fun at(tick: Int) = tick * per
}
