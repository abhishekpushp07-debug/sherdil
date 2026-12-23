# The accuracy rule

hit chance = clamp(acc x range x stance x move x (1 - bloom) x target, 0.02, 0.95). range = 1 up to r_opt, then falls in a straight line to 0.35 at r_max, and is 0 beyond 1.15 x r_max. stance = 1.00 standing, 1.15 crouched, 1.30 prone. move = 1.00 still, the weapon's move number walking, half of it running; no fire while sprinting, rolling, healing or climbing. bloom grows by the weapon's bloom per shot and shrinks by its recover per second. target = 1.00 exposed, 0.80 moving across, 0.70 prone, 0.50 peeking from cover, 0 behind hard cover or a raised shield from the front. The soldier fires by himself when the chance reaches the weapon's fire_at number, unless "goli roko" is on. For a target who peeks, that comparison uses the chance before the 0.50, and the round itself keeps it. A direct shot needs a clear line both ways: whoever is hidden from his target has no chance to hit it.

## Target rule

Automatic fire considers visible, living foes who have not surrendered. Each candidate must be within the gun's sight limit and have a positive hit chance. The sight limit never changes the hit chance, but he never picks a man beyond it by himself and never shoots at one. Iron sights and red dots reach 80 m, 2× sights reach 140 m, 4× sights reach 220 m and 8× sights reach 320 m. The DMR and rocket launcher carry 2× sights. The sniper rifle carries a 4× sight. Dark and weather shorten these limits as they shorten his eyes: dusk to 0.8, night to 0.5, fog to 0.6, a storm or blizzard to 0.4. The light where the man stands decides, so beside a lamp or under a flare the full limit holds at dusk and at night. When only the dark or the weather keeps him from firing at a man he sees, the game says so.

A foe the player taps while he is in view stays the target until he is dead, surrendered or hidden for 2 seconds, also through a reload or a sprint. While he is hidden the soldier faces the place where he last saw him. Beyond the sight limit he is watched and not shot.

A man he would shoot comes before every man he would not. He would shoot a man when nobody he must spare is in the line and the chance from where he stands, with his feet still and the gun steady, reaches the fire_at number. Among those men, or among all when there is none, he keeps the current target while eligible. A magazine reload, healing or a sprint drops it, and the choice then starts again. Switch if another foe aims at the soldier while the current target is not aiming. While his gun still settles on a man he would shoot, a man who only comes first in this order does not take that man's place, unless he is less than 5 m away and may be shot. Once the gun has settled the order counts again. Somebody he must spare who has been in the line to his target for less than half a second does not make him leave that target. He holds his fire at once all the same. A tap, and a target who dies, surrenders, hides or can no longer be shot, change the target at once. When choosing a new target, prefer aiming foes, then the nearest 5 m distance band. Within a band, prefer the larger target factor, then the lower foe ID. A foe at exactly 20 m starts the 20–25 m band. While a magazine or belt goes in, or while he heals, he keeps facing the man who was his target when it began, or the place where he last saw him, until it ends or that man dies, surrenders or is gone. A man tapped during the reload is the one he watches from then on. A gun loaded round by round stays ready, so this does not apply to it. A tap on a foe in view who has not surrendered breaks healing off, even if he cannot shoot him yet. Blind fire from behind cover also takes a man he would shoot first, judged from where he holds the gun out. Among those men, or among all when there is none, it takes the last man he aimed at, then the nearest.

## Bloom

Each shot adds the weapon's bloom up to 0.6 and restarts the recovery delay, even at the cap. Recovery begins on the first idle tick at or after 1.5 shot intervals. One interval lasts `60 / rpm` seconds. Each recovery tick removes `recover × DT2`, stopping at zero. Weapons with zero rpm skip this calculation.

## Fire modes

Single fires one round, then pauses for `burst[1]` seconds. Burst fires `burst[0]` rounds before that pause. Auto fires continuously at the weapon's rate while firing conditions hold. A burst cut short, or cut by a change of mode, still owes its whole pause from its last round.

The default is burst when `burst[0]` is greater than one, and single otherwise. The Khukri has no fire mode. Playable modes include the authored selectors and the default cadence. The SMG, AK, and LMG all have a multi-round cadence, so burst is available even though their authored selector lists omit it.

## Head hits
Each hit is a head hit with the weapon's head chance, doubled when the shooter is still and scoped. Head damage is x2.2 before the helmet.

## Enemies
Enemies use the same rule with their skill number as an extra factor, wait their reaction time before the first shot, and their damage to the soldier is multiplied by the difficulty table.
