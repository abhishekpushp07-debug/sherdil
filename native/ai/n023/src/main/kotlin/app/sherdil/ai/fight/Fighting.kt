package app.sherdil.ai.fight

import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** How a foe stands towards the soldier: unaware, fighting him, or looking for the man he lost. */
enum class Fight { CALM, COMBAT, LOST }

/**
 * All that a foe knows about the soldier. He plans with the last place he knew, never with the real one.
 * A far foe is too distant to matter, so he is left out until he comes near.
 */
class Known(val stance: Fight, val seesNow: Boolean, val lastKnown: Vec2?, val far: Boolean = false)

fun interface Knows {
    fun of(world: World, foe: Foe): Known
}

private const val PART = "n023"

/** The fighting state of every foe. */
class Fighting private constructor() : Part {
    private var grid: Grid? = null

    internal fun grid(world: World): Grid = grid?.takeIf { it.matches(world) } ?: Grid(world.size, world.cover).also { grid = it }

    /** The grid follows from the cover, so copies share it and the digest leaves it out. */
    override fun copy() = Fighting().also { it.grid = grid }

    override fun digest(into: Digest) {}

    companion object {
        /** For looking only. Before the first tick there is nothing to see, and looking must not change the world. */
        fun of(world: World) = world.parts[PART] as Fighting? ?: Fighting()

        internal fun attach(world: World) = world.parts.getOrPut(PART) { Fighting() } as Fighting
    }
}

/** Adds the fight. The caller says what each foe knows. */
fun Rules.withFighting(knows: Knows): Rules = with(Stage.AI) { world -> Fighting.attach(world) }
