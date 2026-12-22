package app.sherdil.ai.n027

import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import java.util.Locale

/** How a run felt at the end of one second. */
data class Sample(val second: Long, val intensity: Double, val fighting: Int, val health: Double)

/** Call it after every step. It answers once a second. */
fun sample(world: World, below: Below): Sample? {
    if (world.tick % TICKS_PER_SECOND != 0L) return null
    return Sample(world.tick / TICKS_PER_SECOND, Director.of(world).intensity, fighting(world, below), world.soldier.hp)
}

fun intensityCsv(samples: List<Sample>) = "second,intensity,fighting,health\n" + samples.joinToString("") {
    String.format(Locale.ROOT, "%d,%.2f,%d,%.2f\n", it.second, it.intensity, it.fighting, it.health)
}
