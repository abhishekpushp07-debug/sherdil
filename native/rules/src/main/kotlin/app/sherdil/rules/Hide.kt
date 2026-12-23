package app.sherdil.rules

/** He stops this far from cover, where even low cover still shelters him, and passes no nearer than the clearance. */
private const val BESIDE = 1.0
private const val CLEARANCE = 0.5

/** A little less than half his width, so a man who already leans on cover can walk away from it. */
private const val LEANING = 0.3
private const val ARRIVED = 0.05
private val STEPS = listOf(-ARRIVED, ARRIVED).flatMap { x -> listOf(-ARRIVED, ARRIVED).map { y -> Vec2(x, y) } }

/** Walks round cover to the nearest place where no living foe could see him crouch, then stays low and holds his fire. */
val hider: Pilot = { world ->
    val me = world.soldier.pos
    val solid = world.cover.map { it.shape.grown(if (me in it.shape.grown(CLEARANCE)) LEANING else CLEARANCE) }
    val open = world.cover.flatMap { it.shape.grown(BESIDE).rim }
        .filterTo(mutableListOf(me)) { place -> place in world.size && solid.none { place in it } }
    val metres = hashMapOf(me to 0.0)
    val firstStep = hashMapOf(me to me)
    var goal: Vec2? = null
    // The nearest place comes up first, so the first that hides him is the one to walk to.
    while (goal == null) {
        val here = open.filter { it in metres }.minByOrNull(metres::getValue) ?: break
        open -= here
        // He may stop a little short, so a small step to any side must hide him too.
        if (STEPS.all { world.hides(here + it) }) goal = here
        else for (next in open) {
            val length = metres.getValue(here) + distance(here, next)
            if (length >= (metres[next] ?: Double.MAX_VALUE) || solid.any { crossing(here, next, it) != null }) continue
            metres[next] = length
            firstStep[next] = if (here == me) next else firstStep.getValue(here)
        }
    }
    val way = goal?.let { firstStep.getValue(it) - me }
    when {
        way == null -> Input(holdFire = true)
        way.length <= ARRIVED -> Input(holdFire = true, stance = Stance.CROUCH)
        else -> (way * (Stick.WALK * 2 / way.length)).let { Input(mx = it.x, my = it.y, holdFire = true) }
    }
}

private fun World.hides(at: Vec2): Boolean {
    val man = Soldier(soldier.id, at, soldier.hp).also {
        it.stance = Stance.CROUCH
        it.raised = soldier.raised
    }
    return foes.none { it.hp > 0.0 && lineOfSight(this, it, man) }
}

private fun Shape.grown(by: Double): Shape = when (this) {
    is Shape.Circle -> Shape.Circle(x, y, r + by)
    is Shape.Box -> Shape.Box(x - by, y - by, w + 2 * by, h + 2 * by)
}

/** The corners and the middles of the sides of the square around it. */
private val Shape.rim get() = bounds.let { (left, top, right, bottom) ->
    val across = listOf(left, (left + right) / 2, right)
    val down = listOf(top, (top + bottom) / 2, bottom)
    across.flatMap { x -> down.map { y -> Vec2(x, y) } }
}
