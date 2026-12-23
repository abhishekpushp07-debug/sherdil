D='ai/n021/src/main/kotlin/app/sherdil/ai/senses/';M='ai/n022/src/main/kotlin/app/sherdil/ai/minds/States.kt'
def sub(f,*p):
    s=open(f).read()
    for a,b in p:
        assert s.count(a)==1,(f,a,s.count(a)); s=s.replace(a,b)
    open(f,'w').write(s)
sub(D+'Senses.kt',('    internal fun copy() = Sense().also {\n','''    /** TRIAL: the tick in which a shot told him its exact place. The place is in heard, with blur 0. */
    var placeTick = -1L
        internal set

    internal fun copy() = Sense().also {
        it.placeTick = placeTick
'''),('    internal fun digest(into: Digest) = with(into) {\n        add(aware)','    internal fun digest(into: Digest) = with(into) {\n        if (placeTick >= 0) add(placeTick)\n        add(aware)'),
('.with(Stage.END, ::feel)','.with(Stage.END, ::feel).with(Stage.END, ::learnPlace)'),
('private fun warn(','''/**
 * TRIAL. SPY_RULE=H: a shot heard with blur 0, within his full day sight, is a place he may fight against.
 * SPY_RULE=F (decision 56): the flash of a shot he looks at, on a free line, within his full day sight, tells him the exact place.
 * Neither touches lastSeen or seesNow.
 */
private val RULE = System.getenv("SPY_RULE") ?: ""

private fun learnPlace(world: World) {
    if (RULE == "" || world.status != app.sherdil.rules.Status.PLAYING) return
    val shot = world.events.filterIsInstance<Event.Shot>().lastOrNull { it.who == world.soldier.id } ?: return
    val noise = world.events.filterIsInstance<Event.Noise>().last { it.who == world.soldier.id && it.at == shot.from }.radius
    val night = world.weather == app.sherdil.rules.Weather.NIGHT
    for (foe in world.foes) {
        val sense = Senses.of(world)[foe]
        if (!foe.hostile || sense.far || sense.seesNow) continue
        val daySight = foe.kind.sight * (if (night) 1.0 else world.weather.sight)
        if (app.sherdil.rules.distance(foe.pos, shot.from) > daySight) continue
        if (RULE == "H") {
            val heard = sense.heard ?: continue
            if (heard.tick == world.tick && heard.blur == 0.0 && heard.radius >= Hearing.ALARM_METRES) sense.placeTick = world.tick
        } else if (!sense.asleep && looksAt(foe, shot.from) && app.sherdil.rules.lineOfSight(world, foe, world.soldier)) {
            sense.heard = Heard(shot.from, world.tick, noise, blur = 0.0)
            sense.placeTick = world.tick
            raise(world, foe, Notice.ALERT, shot.from)
        }
    }
}

/** The same cone as canSee. */
fun looksAt(foe: Foe, at: Vec2) = foe.pos == at ||
    kotlin.math.abs(app.sherdil.rules.turn(foe.heading, app.sherdil.rules.headingOf(Vec2(at.x - foe.pos.x, at.y - foe.pos.y)))) <= foe.kind.cone * Math.PI / 360

private fun warn('''))
sub(M,('internal fun reconsider(world: World, foe: Foe, mind: Mind, sense: Sense, news: Boolean, missed: Heard?): Changed? =\n    rise(','''internal fun reconsider(world: World, foe: Foe, mind: Mind, sense: Sense, news: Boolean, missed: Heard?): Changed? =
    placed(world, foe, mind, sense) ?: rise('''),
('/** The highest level counts, so he skips the lower ones. */','''/** TRIAL: a shot told him its exact place. He goes into the fight against that place, and in a fight he only corrects it. */
private fun placed(world: World, foe: Foe, mind: Mind, sense: Sense): Changed? {
    if (sense.placeTick < 0 || sense.placeTick != world.tick - 1 || sense.seesNow) return null
    val at = sense.heard?.at ?: return null
    when (val state = mind.state) {
        // His second without seeing anybody runs on, or a man under steady fire would never answer.
        is State.Combat -> mind.state = State.Combat(at)
        is State.Lost -> {
            mind.state = State.Lost(at)
            mind.ticksLeft = null
        }
        else -> return Changed(foe.id, state, State.Combat(at), Why.HEARD)
    }
    return null
}

/** The highest level counts, so he skips the lower ones. */'''))
