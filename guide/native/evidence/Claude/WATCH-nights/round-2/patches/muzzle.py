import re
R='rules/src/main/kotlin/app/sherdil/rules/';H='ai/n021/src/main/kotlin/app/sherdil/ai/senses/Hearing.kt'
def sub(f,*p):
    s=open(f).read()
    for a,b in p:
        assert s.count(a)==1,(f,a,s.count(a)); s=s.replace(a,b)
    open(f,'w').write(s)
sub(R+'Types.kt',('data class Noise(val who: Long, val at: Vec2, val radius: Double, val raised: Double = 0.0) : Event','data class Noise(val who: Long, val at: Vec2, val radius: Double, val raised: Double = 0.0, val height: Double = 0.3) : Event'))
sub(R+'Fire.kt',('Event.Noise(shooter.id, from, weapon.noise, shooter.raised)','Event.Noise(shooter.id, from, weapon.noise, shooter.raised, height = if (TRIAL_MUZZLE) shooter.eyes - shooter.raised else 0.3)'),
('/** Sends one round.','/** TRIAL: SPY_MUZZLE lets a shot sound from the height of the gun. */\nprivate val TRIAL_MUZZLE = System.getenv("SPY_MUZZLE") != null\n\n/** Sends one round.'))
sub(H,('val radius: Double, val friendly: Boolean)','val radius: Double, val friendly: Boolean, val height: Double)'),
('event.at, event.raised, event.radius)\n    is Event.Noise','event.at, event.raised, event.radius, Hearing.NOISE_HEIGHT)\n    is Event.Noise'),
('event.raised, event.radius)\n    else','event.raised, event.radius, event.height)\n    else'),
('raised: Double, radius: Double) =','raised: Double, radius: Double, height: Double) ='),
('friendly = world.foe(who) != null)','friendly = world.foe(who) != null, height)'),
('best.raised + Hearing.NOISE_HEIGHT','best.raised + best.height'))
