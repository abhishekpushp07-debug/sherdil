package app.sherdil.ai.minds
import app.sherdil.rules.*
/** Puts a man into the fight, for load only. */
object Force { fun combat(w: World, f: Foe, at: Vec2) { Mind::class.java.methods.first { it.name.startsWith("setState") }.invoke(mindOf(w, f), State.Combat(at)) } }
