package app.sherdil.save

import app.sherdil.rules.World

/**
 * Changes every mutable field in the world, one at a time, saves and loads it, and compares everything reachable.
 * A field that is not saved fails by its name. A module calls this once with a world that holds its own part.
 */
fun assertEveryFieldIsSaved(records: Records, world: () -> World): Unit = TODO("N034.11")
