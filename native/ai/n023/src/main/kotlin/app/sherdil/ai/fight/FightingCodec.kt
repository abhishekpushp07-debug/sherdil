package app.sherdil.ai.fight

import app.sherdil.rules.FireMode
import app.sherdil.rules.Gun
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Weapon
import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

/**
 * Saves every man's fight, his gun and his way, and how far the search has come that is under way. The grid is worked out
 * again from its pieces, which can be older than the cover of the world.
 */
object FightingCodec : PartCodec<Fighting> {
    override val name = PART
    override val version = 1

    override fun write(part: Fighting, to: SaveWriter) = with(to) {
        optional(part.grid) { grid(it) }
        list(part.fighters.entries) { (id, fighter) ->
            long(id)
            fighter(fighter)
        }
        list(part.guns.entries) { (id, gun) ->
            long(id)
            gun(gun)
        }
        list(part.reloads.entries) { (id, left) ->
            long(id)
            int(left)
        }
        list(part.unarmed) { long(it) }
        list(part.requests) { request(it) }
        int(part.owed)
        int(part.spentLastTick)
        long(part.changed)
        optional(part.running) { search ->
            // It keeps the grid it began on when a piece goes.
            optional(search.grid.takeIf { it !== part.grid }) { grid(it) }
            progress(search.progress())
        }
    }

    override fun read(from: SaveReader, version: Int) = with(from) {
        Fighting().also { part ->
            part.grid = optional { grid() }
            list { part.fighters[long()] = fighter() }
            list { part.guns[long()] = gun() }
            list { part.reloads[long()] = int() }
            part.unarmed += list { long() }
            part.requests += list { request() }
            part.owed = int()
            part.spentLastTick = int()
            part.changed = long()
            optional {
                val on = optional { grid() } ?: checkNotNull(part.grid)
                part.resume(progress(), on)
            }
        }
    }
}

private fun SaveWriter.grid(grid: Grid) {
    double(grid.size.w)
    double(grid.size.h)
    list(grid.pieces) { piece(it) }
}

private fun SaveReader.grid(): Grid {
    val size = Size(double(), double())
    return Grid(list { piece() }, size)
}

private fun SaveWriter.progress(progress: PathSearch.Progress) {
    choice(progress.stage)
    int(progress.longest)
    int(progress.looked)
    int(progress.inView)
    int(progress.spent)
    optional(progress.path) { path(it) }
    list(progress.reached) {
        int(it.cell)
        int(it.cost)
        int(it.length)
        int(it.way)
        flag(it.waits)
    }
}

private fun SaveReader.progress() = PathSearch.Progress(
    stage = choice(PathSearch.Stage.entries), longest = int(), looked = int(), inView = int(), spent = int(), path = optional { path() },
    reached = list { PathSearch.Reached(cell = int(), cost = int(), length = int(), way = int(), waits = flag()) },
)

private fun SaveWriter.path(path: Path) = list(path.points) { point(it) }

private fun SaveReader.path() = Path(list { point() })

private fun SaveWriter.piece(piece: Piece) {
    long(piece.id)
    when (val shape = piece.shape) {
        is Shape.Box -> {
            flag(true)
            for (value in listOf(shape.x, shape.y, shape.w, shape.h)) double(value)
        }
        is Shape.Circle -> {
            flag(false)
            for (value in listOf(shape.x, shape.y, shape.r)) double(value)
        }
    }
}

private fun SaveReader.piece() =
    Piece(long(), if (flag()) Shape.Box(double(), double(), double(), double()) else Shape.Circle(double(), double(), double()))

private fun SaveWriter.fighter(fighter: Fighter) {
    optional(fighter.spot) { spot(it) }
    flag(fighter.holds)
    flag(fighter.busy)
    optional(fighter.avoid) { avoid(it) }
    flag(fighter.blind)
    route(fighter.route)
    optional(fighter.plan) { plan(it) }
    optional(fighter.tried) {
        long(it.tick)
        point(it.threat)
    }
    optional(fighter.shotAt) { long(it) }
    optional(fighter.dash) { dash ->
        flag(dash.runs)
        int(dash.ticks)
        optional(dash.to) { point(it) }
        flag(dash.back)
    }
}

private fun SaveReader.fighter() = Fighter().also {
    it.spot = optional { spot() }
    it.holds = flag()
    it.busy = flag()
    it.avoid = optional { avoid() }
    it.blind = flag()
    it.route = route()
    it.plan = optional { plan() }
    it.tried = optional { Tried(long(), point()) }
    it.shotAt = optional { long() }
    it.dash = optional { Dash(runs = flag(), ticks = int(), to = optional { point() }, back = flag()) }
}

private fun SaveWriter.spot(spot: Spot) {
    long(spot.cover)
    point(spot.at)
    point(spot.peek)
}

private fun SaveReader.spot() = Spot(long(), point(), point())

private fun SaveWriter.avoid(avoid: Avoid) {
    point(avoid.at)
    double(avoid.heading)
}

private fun SaveReader.avoid() = Avoid(point(), double())

private fun SaveWriter.route(route: Route) {
    optional(route.goal) { point(it) }
    optional(route.avoid) { avoid(it) }
    optional(route.path) { path(it) }
    int(route.next)
    flag(route.stuck)
    optional(route.left) { point(it) }
}

private fun SaveReader.route() = Route().also {
    it.goal = optional { point() }
    it.avoid = optional { avoid() }
    it.path = optional { path() }
    it.next = int()
    it.stuck = flag()
    it.left = optional { point() }
}

private fun SaveWriter.plan(plan: Plan) {
    choice(plan.step)
    optional(plan.spot) { spot(it) }
    int(plan.ticks)
    int(plan.fired)
    flag(plan.blind)
    int(plan.sprayed)
    int(plan.unseen)
    int(plan.seen)
    flag(plan.kept)
    long(plan.ready)
}

private fun SaveReader.plan() = Plan(
    step = choice(Step.entries), spot = optional { spot() }, ticks = int(), fired = int(), blind = flag(),
    sprayed = int(), unseen = int(), seen = int(), kept = flag(), ready = long(),
)

private fun SaveWriter.request(request: Request) {
    long(request.foe)
    wish(request.wish)
    optional(request.from) { point(it) }
    wish(request.newest)
    int(request.spent)
}

private fun SaveReader.request() = Request(long(), wish()).also {
    it.from = optional { point() }
    it.newest = wish()
    it.spent = int()
}

private fun SaveWriter.wish(wish: Wish) {
    point(wish.to)
    optional(wish.threat) { point(it) }
    optional(wish.avoid) { avoid(it) }
}

private fun SaveReader.wish() = Wish(point(), optional { point() }, optional { avoid() })

/** The save module writes the soldier's guns in the same way, but keeps that to itself. */
private fun SaveWriter.gun(gun: Gun) {
    long(gun.serial)
    choice(gun.weapon)
    int(gun.rounds)
    choice(gun.mode)
    flag(gun.warned)
    double(gun.bloom)
    int(gun.bloomIdleTicks)
    double(gun.cooldown)
    int(gun.burstShots)
    optional(gun.ammoType) { text(it) }
    list(gun.attachments) { text(it) }
}

private fun SaveReader.gun() = Gun(serial = long(), weapon = choice(Weapon.entries), rounds = int()).also {
    it.mode = choice(FireMode.entries)
    it.warned = flag()
    it.bloom = double()
    it.bloomIdleTicks = int()
    it.cooldown = double()
    it.burstShots = int()
    it.ammoType = optional { text() }
    it.attachments = list { text() }
}
