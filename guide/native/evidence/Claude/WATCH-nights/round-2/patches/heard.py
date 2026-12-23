# TRIAL B on 50f46b419: SPY_RULE=B = decision 58 (a shot sounds from the gun) + blind fire at a place heard with blur 0
R='rules/src/main/kotlin/app/sherdil/rules/';H='ai/n021/src/main/kotlin/app/sherdil/ai/senses/Hearing.kt';C='ai/n023/src/main/kotlin/app/sherdil/ai/fight/Combat.kt'
def sub(f,*p):
    s=open(f).read()
    for a,b in p:
        assert s.count(a)==1,(f,a,s.count(a)); s=s.replace(a,b)
    open(f,'w').write(s)
sub(R+'Types.kt',('data class Noise(val who: Long, val at: Vec2, val radius: Double, val raised: Double = 0.0)','data class Noise(val who: Long, val at: Vec2, val radius: Double, val raised: Double = 0.0, val height: Double = 0.3)'))
sub(R+'Fire.kt',('gun?.noise ?: weapon.noise, shooter.raised)','gun?.noise ?: weapon.noise, shooter.raised, height = if (TRIAL_MUZZLE) shooter.eyes - shooter.raised else 0.3)'),
('/** Sends one round.','/** TRIAL. */\nprivate val TRIAL_MUZZLE = System.getenv("SPY_RULE") == "B"\n\n/** Sends one round.'))
sub(H,('val radius: Double, val friendly: Boolean)','val radius: Double, val friendly: Boolean, val height: Double)'),
('event.at, event.raised, event.radius)\n    is Event.Noise','event.at, event.raised, event.radius, Hearing.NOISE_HEIGHT)\n    is Event.Noise'),
('event.raised, event.radius)\n    else','event.raised, event.radius, event.height)\n    else'),
('raised: Double, radius: Double) =','raised: Double, radius: Double, height: Double) ='),
('friendly = world.foe(who) != null)','friendly = world.foe(who) != null, height)'),
('best.raised + Hearing.NOISE_HEIGHT','best.raised + best.height'))
sub(C,('    val ducks = mind.state is State.Alert\n','    val ducks = mind.state is State.Alert && !knowsPlace(world, foe)\n'),
('    val flat = ducks && now?.step','    val flat = mind.state is State.Alert && now?.step'),
('fighter.holds || lost && plan','fighter.holds || (lost || mindOf(world, foe).state is State.Alert && knowsPlace(world, foe)) && plan'),
('/** What his eyes change in his plan','''/** TRIAL: he heard a shot with blur 0, no farther away than he sees by day. */
private fun knowsPlace(world: World, foe: Foe): Boolean {
    if (!TRIAL_HEARD) return false
    val heard = Senses.of(world)[foe].heard ?: return false
    val sight = foe.kind.sight * (if (world.weather == app.sherdil.rules.Weather.NIGHT) 1.0 else world.weather.sight)
    return heard.blur == 0.0 && heard.radius >= app.sherdil.ai.senses.Hearing.ALARM_METRES && distance(foe.pos, heard.at) <= sight
}
private val TRIAL_HEARD = System.getenv("SPY_RULE") == "B"

/** What his eyes change in his plan'''))
