# The accuracy rule

hit chance = clamp(acc x range x stance x move x (1 - bloom) x target, 0.02, 0.95). range = 1 up to r_opt, then falls in a straight line to 0.35 at r_max, and is 0 beyond 1.15 x r_max. stance = 1.00 standing, 1.15 crouched, 1.30 prone. move = 1.00 still, the weapon's move number walking, half of it running; no fire while sprinting, rolling, healing or climbing. bloom grows by the weapon's bloom per shot and shrinks by its recover per second. target = 1.00 exposed, 0.80 moving across, 0.70 prone, 0.50 peeking from cover, 0 behind hard cover or a raised shield from the front. The soldier fires by himself when the chance reaches the weapon's fire_at number, unless "goli roko" is on.

## Bloom

Each shot adds the weapon's bloom up to 0.6 and restarts the recovery delay, even at the cap. Recovery begins on the first idle tick at or after 1.5 shot intervals. One interval lasts `60 / rpm` seconds. Each recovery tick removes `recover × DT2`, stopping at zero. Weapons with zero rpm skip this calculation.

## Fire modes

Single fires one round, then pauses for `burst[1]` seconds. Burst fires `burst[0]` rounds before that pause. Auto fires continuously at the weapon's rate while firing conditions hold.

The default is burst when `burst[0]` is greater than one, and single otherwise. The Khukri has no fire mode. Playable modes include the authored selectors and the default cadence. The SMG, AK, and LMG all have a multi-round cadence, so burst is available even though their authored selector lists omit it.

## Head hits
Each hit is a head hit with the weapon's head chance, doubled when the shooter is still and scoped. Head damage is x2.2 before the helmet.

## Enemies
Enemies use the same rule with their skill number as an extra factor, wait their reaction time before the first shot, and their damage to the soldier is multiplied by the difficulty table.
