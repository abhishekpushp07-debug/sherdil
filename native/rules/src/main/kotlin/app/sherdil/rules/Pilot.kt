package app.sherdil.rules

/** A test player. It reads the world and answers with one tick of controls. */
typealias Pilot = (World) -> Input

/** Asks for nothing. */
val idle: Pilot = { Input() }

/** Holds each input from its tick until the next entry. */
fun script(vararg entries: Pair<Long, Input>): Pilot {
    // The sort is stable, so the later of two entries at one tick stays last and wins.
    val timeline = entries.sortedBy { it.first }
    return { world -> timeline.lastOrNull { it.first <= world.tick }?.second ?: Input() }
}

/** New random controls every second, from the pilot's own seed. */
fun randomPilot(seed: Long): Pilot {
    val rng = Rng(seed)
    var second = -1L
    var input = Input()
    return { world ->
        if (world.tick / TICKS_PER_SECOND != second) {
            second = world.tick / TICKS_PER_SECOND
            input = Input(
                mx = rng.between(-1.0, 1.0),
                my = rng.between(-1.0, 1.0),
                sprint = rng.next() < 0.5,
                stance = rng.pick(listOf(null) + Stance.entries),
                holdFire = rng.next() < 0.5,
                tap = rng.pick(listOf(null) + world.foes.map { it.id }),
                mode = rng.pick(listOf(null) + FireMode.entries),
                swap = rng.pick(listOf(null) + Slot.entries),
                reload = rng.next() < 0.5,
                drop = rng.next() < 0.1,
                take = rng.pick(listOf(null) + world.items.map { it.id }),
                aad = rng.next() < 0.5,
                blind = rng.next() < 0.5,
                roll = rng.next() < 0.1,
                climb = rng.next() < 0.1,
                tie = rng.next() < 0.1,
                dropPack = rng.pick(listOf(null) + world.soldier.bag.map { it.itemId } + Calibre.entries.map { "ammo_${it.id}_ball" })
                    ?.let { DropPack(it, 1 + (rng.next() * 30).toInt()) },
            )
        }
        input
    }
}
