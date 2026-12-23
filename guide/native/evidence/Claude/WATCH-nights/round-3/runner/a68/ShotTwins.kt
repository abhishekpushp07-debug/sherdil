package app.sherdil.firstnight
import app.sherdil.rules.*
import app.sherdil.ai.senses.Senses
/**
 * assertNoCheating never lets the soldier shoot. Here he shoots, and right after the tick the world is copied twice. In each copy he
 * is moved out of everybody's sight to another place and does nothing more. Every foe and event must stay the same in both.
 */
object ShotTwins {
    private fun hidden(w: World) = w.foes.none { it.hostile && (distance(it.pos, w.soldier.pos) < 25.0 || canSee(w, it, w.soldier)) }
    private fun signs(w: World) = w.foes.joinToString { "${it.id} ${it.pos} ${it.heading} ${it.stance} ${it.aiming} ${it.hp} ${app.sherdil.ai.minds.Minds.of(w)[it].state}" } + w.events.filter { it !is Event.Noise && it !is Event.Step }.joinToString()
    fun check(w: World, out: IntArray, cheats: MutableList<String>) {
        fun twin(at: Vec2) = w.copy().also { it.soldier.pos = at; it.soldier.shelter = null; it.soldier.velocity = Vec2(0.0, 0.0) }
        val a = twin(Vec2(118.0, 60.0)); val b = twin(Vec2(140.0, 40.0))
        if (!hidden(a) || !hidden(b)) { out[1]++; return }
        out[0]++
        for (t in 1..240) {
            NIGHT_RULES.step(a, Input(holdFire = true)); NIGHT_RULES.step(b, Input(holdFire = true))
            if (!hidden(a) || !hidden(b)) { out[3]++; return }
            out[2] += a.events.count { it is Event.Shot }
            if (signs(a) != signs(b)) { cheats += "tick ${a.tick} after $t\n${signs(a)}\n${signs(b)}"; return }
        }
    }
}
