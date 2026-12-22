package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.Moment
import app.sherdil.rules.Options
import app.sherdil.rules.World
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt

internal fun SaveWriter.world(world: World) {
    flag(world.options.autoReload)
    int(world.moment.random)
}

internal fun SaveReader.world(header: Header, place: Place): World {
    val options = Options(header.difficulty, autoReload = flag())
    val world = place.scenario.world(header.seed, options)
    world.resumeAt(Moment(header.tick, int(), Input()))
    return world
}
